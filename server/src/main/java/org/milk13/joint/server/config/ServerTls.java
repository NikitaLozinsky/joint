package org.milk13.joint.server.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryFlag;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Base64;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import javax.security.auth.x500.X500Principal;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.ExtendedKeyUsage;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyPurposeId;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.server.Ssl;
import org.springframework.boot.web.server.autoconfigure.ServerProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/** Configure the same Spring SSL settings for Tomcat, discovery and the offline fingerprint command. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ServerProperties.class)
public class ServerTls {
    @Bean
    static BeanPostProcessor jointTls(Environment environment, ApplicationArguments arguments) {
        boolean print = List.of(arguments.getSourceArgs()).contains("--print-fingerprint");
        return new BeanPostProcessor() {
            @Override public Object postProcessBeforeInitialization(Object bean, String name) {
                if (bean instanceof ServerProperties server) {
                    boolean enabled = environment.getProperty("joint.tls.enabled", Boolean.class, false);
                    if (server.getSsl() != null) {
                        if (enabled && !Ssl.isEnabled(server.getSsl())) {
                            throw new IllegalStateException("joint.tls.enabled conflicts with server.ssl.enabled=false");
                        }
                    } else if (enabled || print) {
                        Path data = Path.of(environment.getProperty("joint.data-dir", "data"));
                        try {
                            server.setSsl(settings(data, !print));
                        } catch (IOException | GeneralSecurityException | OperatorCreationException e) {
                            throw new IllegalStateException("Cannot open Joint TLS identity in " + data, e);
                        }
                    }
                }
                return bean;
            }
        };
    }

    static Ssl settings(Path data, boolean create) throws IOException, GeneralSecurityException, OperatorCreationException {
        Path dir = data.resolve("tls");
        if (create && Files.notExists(dir, LinkOption.NOFOLLOW_LINKS)) issue(data, dir);
        if (!Files.isDirectory(dir, LinkOption.NOFOLLOW_LINKS)) throw new IOException("Missing TLS directory");
        Path store = dir.resolve("joint.p12");
        Path password = dir.resolve("joint.pass");
        if (!Files.isRegularFile(store, LinkOption.NOFOLLOW_LINKS)
                || !Files.isRegularFile(password, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Incomplete TLS identity. Restore both joint.p12 and joint.pass from backup");
        }
        verifyAccess(dir);
        Ssl ssl = new Ssl();
        ssl.setKeyStore(store.toUri().toString());
        ssl.setKeyStoreType("PKCS12");
        ssl.setKeyStorePassword(Files.readString(password));
        ssl.setKeyAlias("joint");
        return ssl;
    }

    private static void verifyAccess(Path dir) throws IOException {
        var owner = Files.getOwner(dir);
        for (Path file : List.of(dir, dir.resolve("joint.p12"), dir.resolve("joint.pass"))) {
            if (!owner.equals(Files.getOwner(file))) throw new IOException("Inconsistent TLS file owner: " + file);
            if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                String mode = file.equals(dir) ? "rwx------" : "rw-------";
                if (!Files.getPosixFilePermissions(file).equals(PosixFilePermissions.fromString(mode))) {
                    throw new IOException("Expected owner-only permissions (" + mode + ") on " + file);
                }
            } else {
                var acl = Files.getFileAttributeView(file, AclFileAttributeView.class);
                if (acl == null || !ownerOnly(acl.getAcl(), owner)) {
                    throw new IOException("Expected an owner-only ACL on " + file);
                }
            }
        }
    }

    static boolean ownerOnly(List<AclEntry> entries, UserPrincipal owner) {
        // The Windows provider can also return an empty list for a null (unrestricted) DACL.
        boolean readable = false;
        for (var entry : entries) {
            if (entry.type() != AclEntryType.ALLOW) continue;
            if (!owner.equals(entry.principal())) return false;
            if (!entry.flags().contains(AclEntryFlag.INHERIT_ONLY)
                    && entry.permissions().contains(AclEntryPermission.READ_DATA)) readable = true;
        }
        return readable;
    }

    private static void issue(Path data, Path dir) throws IOException, GeneralSecurityException, OperatorCreationException {
        Files.createDirectories(data);
        Path temp = Files.createTempDirectory(data, ".joint-tls-");
        Path store = temp.resolve("joint.p12");
        Path password = temp.resolve("joint.pass");
        try {
            if (temp.getFileSystem().supportedFileAttributeViews().contains("posix")) {
                var privateMode = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------"));
                Files.createFile(store, privateMode);
                Files.createFile(password, privateMode);
            } else {
                var acl = Files.getFileAttributeView(temp, AclFileAttributeView.class);
                if (acl == null) throw new IOException("Owner-only permissions unavailable for TLS");
                acl.setAcl(List.of(AclEntry.newBuilder().setType(AclEntryType.ALLOW).setPrincipal(acl.getOwner())
                        .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                        .setFlags(AclEntryFlag.DIRECTORY_INHERIT, AclEntryFlag.FILE_INHERIT).build()));
                Files.createFile(store);
                Files.createFile(password);
            }
            verifyAccess(temp);
            var random = new SecureRandom();
            byte[] secret = new byte[32];
            random.nextBytes(secret);
            String pass = Base64.getEncoder().encodeToString(secret);
            Files.writeString(password, pass);
            var generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"), random);
            var keys = generator.generateKeyPair();
            var name = new X500Principal("CN=Joint");
            var now = ZonedDateTime.now(ZoneOffset.UTC);
            var builder = new JcaX509v3CertificateBuilder(name, new java.math.BigInteger(159, random).setBit(158),
                    Date.from(now.minusDays(1).toInstant()), Date.from(now.plusYears(10).toInstant()), name, keys.getPublic());
            builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(false));
            builder.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.digitalSignature));
            builder.addExtension(Extension.extendedKeyUsage, false, new ExtendedKeyUsage(KeyPurposeId.id_kp_serverAuth));
            var signer = new JcaContentSignerBuilder("SHA256withECDSA").build(keys.getPrivate());
            var certificate = new JcaX509CertificateConverter().getCertificate(builder.build(signer));
            var pkcs12 = KeyStore.getInstance("PKCS12");
            pkcs12.load(null, null);
            pkcs12.setKeyEntry("joint", keys.getPrivate(), pass.toCharArray(), new java.security.cert.Certificate[]{certificate});
            try (var output = Files.newOutputStream(store)) { pkcs12.store(output, pass.toCharArray()); }
            // Publish a complete pair in one directory rename. Never replace another starter's identity.
            Files.move(temp, dir);
        } finally {
            Files.deleteIfExists(store);
            Files.deleteIfExists(password);
            Files.deleteIfExists(temp);
        }
    }
}
