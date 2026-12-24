package org.conjecturelens;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Set;

/** Not a record: neither toString nor diagnostics may expose a credential. */
final class LiveKeys {
    private final String nano;
    private final String jev;
    private LiveKeys(String nano, String jev) { this.nano = nano; this.jev = jev; }
    static LiveKeys read(LiveConfig c) {
        String nano = readKey(c.keyPath("nanoKeyFile"), "sk-");
        String jev = readKey(c.keyPath("jevKeyFile"), "sk-jev-");
        if (nano.startsWith("sk-jev-") || nano.equals(jev)) throw new Failure(Failure.Code.CREDENTIALS);
        return new LiveKeys(nano, jev);
    }
    static LiveKeys readNanoOnly(LiveConfig c) { return new LiveKeys(readKey(c.keyPath("nanoKeyFile"), "sk-"), ""); }
    static String readJev(Path path) { return readKey(path, "sk-jev-"); }
    String forEndpoint(ProviderTransport.Endpoint endpoint) { return endpoint == ProviderTransport.Endpoint.JEV ? jev : nano; }
    boolean appearsIn(String content) { return content.contains(nano) || (!jev.isEmpty() && content.contains(jev)); }
    @Override public String toString() { return "LiveKeys[REDACTED]"; }
    static void noSymlinks(Path path) throws IOException {
        for (Path p = path.toAbsolutePath(); p != null; p = p.getParent())
            if (Files.isSymbolicLink(p)) throw new IOException("UNSAFE_PATH");
    }
    private static String readKey(Path path, String prefix) {
        try {
            noSymlinks(path);
            Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(path, LinkOption.NOFOLLOW_LINKS);
            if (!Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE).containsAll(permissions)
                || !Files.getOwner(path, LinkOption.NOFOLLOW_LINKS).getName().equals(System.getProperty("user.name")))
                throw new IOException("UNSAFE_CREDENTIAL");
            try (var file = FileChannel.open(path, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
                if (file.size() > 4096 || file.size() < 20) throw new IOException("INVALID_CREDENTIAL");
                ByteBuffer bytes = ByteBuffer.allocate(4097);
                while (bytes.hasRemaining() && file.read(bytes) != -1) { }
                if (!bytes.hasRemaining()) throw new IOException("INVALID_CREDENTIAL");
                bytes.flip();
                String key = java.nio.charset.StandardCharsets.UTF_8.decode(bytes).toString().strip();
                if (!key.startsWith(prefix) || !key.matches("[A-Za-z0-9_-]{20,4096}")) throw new IOException("INVALID_CREDENTIAL");
                return key;
            }
        } catch (IOException | RuntimeException e) { throw new Failure(Failure.Code.CREDENTIALS); }
    }
}
