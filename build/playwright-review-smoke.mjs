import { chromium } from 'playwright';
import { mkdtemp, readFile, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { spawn } from 'node:child_process';

const root = resolve(new URL('..', import.meta.url).pathname);
const jar = join(root, 'target', 'conjecture-lens-0.1.0.jar');
const source = join(root, 'fixtures', 'task0049', 'sources', '01-noaa-outlook', 'labeled.json');
const answer = join(root, 'fixtures', 'task0069', 'demo-answers', 'noaa-manual.txt');
const reviewRoot = await mkdtemp(join(tmpdir(), 'conjecture-lens-playwright-'));

function startApp(store) {
  const child = spawn('java', ['-jar', jar, 'review-screen', source, answer, store, '0'], {
    cwd: root,
    stdio: ['ignore', 'pipe', 'pipe']
  });
  let stdout = '';
  let stderr = '';
  child.stdout.setEncoding('utf8');
  child.stderr.setEncoding('utf8');
  child.stdout.on('data', chunk => { stdout += chunk; });
  child.stderr.on('data', chunk => { stderr += chunk; });
  const url = new Promise((resolveUrl, reject) => {
    const deadline = setTimeout(() => reject(new Error(`app readiness timeout: ${stderr}`)), 10000);
    const check = () => {
      const match = stdout.match(/http:\/\/127\.0\.0\.1:\d+\//);
      if (match) {
        clearTimeout(deadline);
        resolveUrl(match[0]);
      }
    };
    child.stdout.on('data', check);
    check();
    child.once('exit', code => {
      if (!stdout.match(/http:\/\/127\.0\.0\.1:\d+\//)) {
        clearTimeout(deadline);
        reject(new Error(`app exited before readiness (${code}): ${stderr}`));
      }
    });
  });
  return { child, url };
}

async function stopApp(child) {
  if (child.exitCode !== null) return;
  child.kill('SIGTERM');
  await new Promise(resolveStop => {
    const timer = setTimeout(() => {
      if (child.exitCode === null) child.kill('SIGKILL');
      resolveStop();
    }, 3000);
    child.once('exit', () => {
      clearTimeout(timer);
      resolveStop();
    });
  });
}

let first;
let second;
let browser;
try {
  const store = join(reviewRoot, 'noaa.tsv');
  first = startApp(store);
  const firstUrl = await first.url;
  browser = await chromium.launch({ headless: true });
  const page = await browser.newPage();
  page.setDefaultTimeout(5000);
  await page.goto(firstUrl, { waitUntil: 'domcontentloaded' });

  const claim1 = page.getByRole('heading', { name: 'Claim 1' }).locator('..');
  await claim1.waitFor();
  const details = claim1.locator('details');
  const reviewId = claim1.locator('details code');
  await reviewId.waitFor({ state: 'attached' });
  if (await reviewId.isVisible()) throw new Error('Review ID must be hidden until Details is opened');
  const idText = (await reviewId.textContent()).trim();
  if (!/^[0-9a-f]{64}:claim-0$/.test(idText)) throw new Error(`unexpected full Review ID: ${idText}`);
  await claim1.getByText('Review ID', { exact: true }).click({ force: true });
  await reviewId.waitFor({ state: 'visible' });

  await claim1.locator('select[name="judgment"]').selectOption('fully-supported');
  await claim1.locator('input[name="note"]').fill('Playwright distinctive NOAA note');
  await claim1.getByRole('button', { name: 'Save' }).click();
  await claim1.getByText('Review saved', { exact: true }).waitFor({ state: 'visible' });

  await stopApp(first.child);
  first = undefined;
  second = startApp(store);
  const secondUrl = await second.url;
  await page.goto(secondUrl, { waitUntil: 'domcontentloaded' });
  const reloadedClaim1 = page.getByRole('heading', { name: 'Claim 1' }).locator('..');
  const reloadedClaim2 = page.getByRole('heading', { name: 'Claim 2' }).locator('..');
  await reloadedClaim1.locator('select[name="judgment"]').waitFor();
  if (await reloadedClaim1.locator('select[name="judgment"]').inputValue() !== 'fully-supported') {
    throw new Error('Claim 1 rating did not persist');
  }
  if (await reloadedClaim1.locator('input[name="note"]').inputValue() !== 'Playwright distinctive NOAA note') {
    throw new Error('Claim 1 note did not persist');
  }
  const claim2Html = await reloadedClaim2.innerHTML();
  if (!claim2Html.includes('<strong>Judgment:</strong> unreviewed')) {
    throw new Error('Claim 2 was unexpectedly reviewed');
  }
  console.log('Playwright review smoke passed: Review ID disclosure, save status, persistence, and untouched Claim 2 verified.');
} finally {
  if (browser) await browser.close();
  if (first) await stopApp(first.child);
  if (second) await stopApp(second.child);
  await rm(reviewRoot, { recursive: true, force: true });
}
