import { chromium } from 'playwright';
import { mkdtemp, readFile, readdir, rm } from 'node:fs/promises';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { spawn } from 'node:child_process';

const root = resolve(new URL('..', import.meta.url).pathname);
const jar = join(root, 'target', 'conjecture-lens-0.1.0.jar');
const reviewRoot = await mkdtemp(join(tmpdir(), 'conjecture-lens-pilot-mobile-'));

function startApp() {
  const child = spawn('java', ['-jar', jar, 'review-pilot', reviewRoot, '0', '0'], { cwd: root, stdio: ['ignore', 'pipe', 'pipe'] });
  let stdout = '';
  let stderr = '';
  child.stdout.setEncoding('utf8');
  child.stderr.setEncoding('utf8');
  child.stdout.on('data', chunk => { stdout += chunk; });
  child.stderr.on('data', chunk => { stderr += chunk; });
  const url = new Promise((resolveUrl, reject) => {
    const deadline = setTimeout(() => reject(new Error(`pilot readiness timeout: ${stderr}`)), 10000);
    const check = () => {
      const match = stdout.match(/http:\/\/127\.0\.0\.1:\d+\/\?case=noaa/);
      if (match) { clearTimeout(deadline); resolveUrl(match[0]); }
    };
    child.stdout.on('data', check);
    child.once('exit', code => { if (!stdout.match(/http:\/\/127\.0\.0\.1:\d+\/\?case=noaa/)) { clearTimeout(deadline); reject(new Error(`pilot exited before readiness (${code}): ${stderr}`)); } });
  });
  return { child, url };
}

async function stopApp(child) {
  if (child.exitCode !== null) return;
  child.kill('SIGTERM');
  await new Promise(resolveStop => {
    const timer = setTimeout(() => { if (child.exitCode === null) child.kill('SIGKILL'); resolveStop(); }, 3000);
    child.once('exit', () => { clearTimeout(timer); resolveStop(); });
  });
}

let app;
let browser;
try {
  app = startApp();
  const url = await app.url;
  browser = await chromium.launch({ headless: true });
  const page = await browser.newPage({ viewport: { width: 390, height: 844 } });
  page.setDefaultTimeout(5000);
  await page.goto(url, { waitUntil: 'domcontentloaded' });
  if ((await page.locator('body').innerText()).includes('answer-key')) throw new Error('answer key was served');

  await page.getByRole('link', { name: 'Select USGS' }).click();
  await page.getByRole('heading', { name: 'Claim 1' }).waitFor();
  if (!(await page.locator('body').innerText()).includes('Case: USGS')) throw new Error('USGS case was not selected');
  const claim1 = page.getByRole('heading', { name: 'Claim 1' }).locator('..');
  await claim1.locator('select[name="judgment"]').selectOption('partly-supported');
  await claim1.locator('input[name="note"]').fill('mobile second-case note');
  await claim1.getByRole('button', { name: 'Save' }).click();
  await claim1.getByText('Review saved', { exact: true }).waitFor();
  await page.reload({ waitUntil: 'domcontentloaded' });
  if (await claim1.locator('input[name="note"]').inputValue() !== 'mobile second-case note') throw new Error('USGS note did not persist after reload');

  await page.getByRole('link', { name: 'Select NOAA' }).click();
  await page.getByRole('heading', { name: 'Claim 1' }).waitFor();
  if ((await page.locator('body').innerText()).includes('mobile second-case note')) throw new Error('USGS note leaked into NOAA case');
  const files = await readdir(reviewRoot);
  if (!files.includes('usgs.tsv') || files.includes('noaa.tsv')) throw new Error(`unexpected pilot stores: ${files.join(',')}`);
  console.log('Mobile pilot passed: fixed case selection, save/reload, and per-case note isolation verified.');
} finally {
  if (browser) await browser.close();
  if (app) await stopApp(app.child);
  await rm(reviewRoot, { recursive: true, force: true });
}
