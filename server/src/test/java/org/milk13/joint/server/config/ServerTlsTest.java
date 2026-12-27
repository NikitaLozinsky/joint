package org.milk13.joint.server.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.util.List;
import java.security.KeyStore;
import java.security.interfaces.ECPublicKey;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ServerTlsTest {
    @TempDir Path data;

    @Test void requiresExplicitOwnerReadAndNoOtherGrants() {
        UserPrincipal owner = () -> "owner";
        UserPrincipal other = () -> "other";
        var grant = AclEntry.newBuilder().setType(AclEntryType.ALLOW)
                .setPermissions(AclEntryPermission.READ_DATA).setPrincipal(owner).build();
        var extra = AclEntry.newBuilder(grant).setPrincipal(other).build();
        assertThat(ServerTls.ownerOnly(List.of(), owner)).isFalse();
        assertThat(ServerTls.ownerOnly(List.of(grant), owner)).isTrue();
        assertThat(ServerTls.ownerOnly(List.of(grant, extra), owner)).isFalse();
    }

    @Test void issuesOnlyOnceAndNeverRepairsMissingFilesByReplacingTheKey() throws Exception {
        assertThatThrownBy(() -> ServerTls.settings(data, false)).isInstanceOf(IOException.class);
        assertThat(data.resolve("tls")).doesNotExist();
        var ssl = ServerTls.settings(data, true);
        var store = data.resolve("tls/joint.p12");
        var secret = data.resolve("tls/joint.pass");
        var original = Files.readAllBytes(store);
        var keys = KeyStore.getInstance(store.toFile(), ssl.getKeyStorePassword().toCharArray());
        var cert = (X509Certificate) keys.getCertificate("joint");
        cert.verify(cert.getPublicKey());
        assertThat(((ECPublicKey) cert.getPublicKey()).getParams().getCurve().getField().getFieldSize()).isEqualTo(256);
        assertThat(cert.getNotBefore().toInstant()).isBefore(Instant.now().minus(23, ChronoUnit.HOURS));
        assertThat(cert.getNotAfter().toInstant()).isAfter(Instant.now().plus(3650, ChronoUnit.DAYS));
        assertThat(ServerTls.settings(data, true).getKeyStorePassword()).isEqualTo(ssl.getKeyStorePassword());
        if (data.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            var mode = PosixFilePermissions.fromString("rw-------");
            assertThat(Files.getPosixFilePermissions(store)).isEqualTo(mode);
            assertThat(Files.getPosixFilePermissions(secret)).isEqualTo(mode);
            Files.setPosixFilePermissions(store, PosixFilePermissions.fromString("rw-r--r--"));
            assertThatThrownBy(() -> ServerTls.settings(data, true)).isInstanceOf(IOException.class);
            Files.setPosixFilePermissions(store, mode);
        }
        Files.delete(secret);
        assertThatThrownBy(() -> ServerTls.settings(data, true)).isInstanceOf(IOException.class);
        assertThat(Files.readAllBytes(store)).isEqualTo(original);
    }
}
