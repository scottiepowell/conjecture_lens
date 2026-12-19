package org.conjecturelens;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.UUID;
import static org.conjecturelens.Fixtures.object;

public final class Main {
    private Main() {}
    public static void main(String[] args) { System.exit(run(args, System.out, System.err)); }

    static int run(String[] args, PrintStream out, PrintStream err) {
        try {
            if (args.length == 1 && args[0].equals("--help")) {
                out.println("Offline only. Usage: java -jar conjecture-lens-0.1.0.jar plan CONFIG.properties");
                out.println("Validates five bundled candidate fixtures and writes runs/<id>.json. No keys or network.");
                return 0;
            }
            if (args.length != 2 || !args[0].equals("plan")) throw new Failure(Failure.Code.USAGE);
            Config config = Config.read(Path.of(args[1]));
            var fixtures = Fixtures.load();
            String id = UUID.randomUUID().toString();
            String manifest = Json.encode(Planner.plan(config, fixtures, id, Instant.now().toString())) + "\n";
            Path runs = Path.of("runs");
            if (Files.isSymbolicLink(runs)) throw new Failure(Failure.Code.IO_ERROR);
            Files.createDirectories(runs);
            Files.writeString(runs.resolve(id + ".json"), manifest, StandardOpenOption.CREATE_NEW);
            out.println(Json.encode(object("schemaVersion", 1, "status", "planned-offline",
                "manifest", "runs/" + id + ".json", "requestCount", 10, "actualCalls", 0)));
            return 0;
        } catch (Failure e) { return error(err, e.code); }
        catch (IOException e) { return error(err, Failure.Code.IO_ERROR); }
        catch (RuntimeException e) { return error(err, Failure.Code.INTERNAL_ERROR); }
    }
    private static int error(PrintStream err, Failure.Code code) {
        err.println(Json.encode(object("schemaVersion", 1, "status", "failed", "code", code.name())));
        return 2;
    }
}
