package org.milk13.joint.server.discovery;

import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.server.config.JointProperties;
import org.springframework.stereotype.Component;

/** Independent of the database and stable across restarts and database migrations. */
@Component
public final class ServerIdentity {
    private final String id;

    public ServerIdentity(JointProperties properties) throws IOException {
        this.id = load(properties.dataDir());
    }

    static String load(Path directory) throws IOException {
        Files.createDirectories(directory);
        Path path = directory.resolve("server-id");
        try { Files.writeString(path, UUID.randomUUID() + "\n", java.nio.file.StandardOpenOption.CREATE_NEW); }
        catch (FileAlreadyExistsException e) { /* Keep the identity of the existing server. */ }
        String id = Files.readString(path).trim();
        if (!BeaconCodec.id(id)) throw new IOException("Invalid server identity in " + path);
        return id;
    }

    public String id() { return id; }
}
