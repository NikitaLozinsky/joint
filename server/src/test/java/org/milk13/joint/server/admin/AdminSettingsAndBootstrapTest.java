package org.milk13.joint.server.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.AuthClient;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.TransportTestSupport;
import org.milk13.joint.protocol.ErrorCodes;
import org.milk13.joint.protocol.ProtocolConstants;
import org.milk13.joint.protocol.ProtocolConstants.Features;
import org.milk13.joint.protocol.ProtocolConstants.RegistrationModes;
import org.milk13.joint.protocol.ProtocolConstants.SettingKeys;
import org.milk13.joint.protocol.Roles;
import org.milk13.joint.protocol.api.AuditEntry;
import org.milk13.joint.protocol.api.AuthResponse;
import org.milk13.joint.protocol.api.CreateInviteRequest;
import org.milk13.joint.protocol.api.InviteResponse;
import org.milk13.joint.protocol.api.ServerInfo;
import org.milk13.joint.protocol.api.ServerSettings;
import org.milk13.joint.protocol.api.UpdateServerSettingsRequest;
import org.milk13.joint.protocol.api.UserSummary;
import org.milk13.joint.server.JointServerApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Integration tests for card 14.1 (C5, C9.2, D14): owner bootstrap before network access,
 * startup abort on invalid bootstrap config, concurrent registration and invite races,
 * settings persistence and config locks, RBAC, ownership transfer, and secret-free audit log.
 */
@Tag("integration")
class AdminSettingsAndBootstrapTest extends TransportTestSupport {

    private static final String OWNER_PASSWORD = "founder-secret-password-14-1";
    private static final String USER_PASSWORD = "member-secret-password-14-1";

    @TempDir
    Path tempDir;

    private final Transport transport = newTransport();

    private ConfigurableApplicationContext startServer(Path dataDir, String... extra) {
        List<String> args = new ArrayList<>();
        args.add("--server.port=0");
        args.add("--server.address=127.0.0.1");
        args.add("--joint.mdns-enabled=false");
        args.add("--joint.beacon.enabled=false");
        args.add("--joint.data-dir=" + dataDir);
        args.addAll(List.of(extra));
        return new SpringApplicationBuilder(JointServerApplication.class).run(args.toArray(String[]::new));
    }

    private static ServerAddress addressOf(ConfigurableApplicationContext context) {
        int port = ((WebServerApplicationContext) context).getWebServer().getPort();
        return new ServerAddress("test", "127.0.0.1", port);
    }

    @Test
    void bootstrapOwnerBeforeNetworkAccessSurvivesRestartAndBlocksRegistrationRace() throws Exception {
        Path dataDir = Files.createDirectory(tempDir.resolve("boot-db"));
        Path pwFile = tempDir.resolve("owner.secret");
        Files.writeString(pwFile, OWNER_PASSWORD + "\n");

        // 1. First boot creates owner from password file before Tomcat accepts any traffic.
        try (var server = startServer(dataDir,
                "--joint.owner.username=founder",
                "--joint.owner.password-file=" + pwFile,
                "--joint.registration=open")) {
            ServerAddress addr = addressOf(server);
            ServerInfo info = new JointApi(transport, addr, null).serverInfo();
            assertThat(info.features()).contains(Features.ADMIN);
            assertThat(info.registration()).isEqualTo(RegistrationModes.OPEN);

            // Race: 8 concurrent external registrations cannot claim ownership.
            ExecutorService pool = Executors.newFixedThreadPool(8);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String name = "racer_" + i;
                futures.add(pool.submit(() -> {
                    go.await(10, TimeUnit.SECONDS);
                    AuthResponse res = new AuthClient(transport, addr).register(name, USER_PASSWORD);
                    return new JointApi(transport, addr, res.token()).me().role();
                }));
            }
            go.countDown();
            for (Future<String> f : futures) {
                assertThat(f.get(20, TimeUnit.SECONDS)).isEqualTo(Roles.MEMBER);
            }
            pool.shutdownNow();

            // Bootstrapped founder is the sole owner.
            AuthResponse founderAuth = new AuthClient(transport, addr).login("founder", OWNER_PASSWORD);
            JointApi founderApi = new JointApi(transport, addr, founderAuth.token());
            assertThat(founderApi.me()).isEqualTo(new UserSummary("founder", Roles.OWNER));
            List<AuditEntry> audit = founderApi.auditLog(null, 20);
            assertThat(audit).anySatisfy(entry -> {
                assertThat(entry.actor()).isNull();
                assertThat(entry.action()).isEqualTo("owner.bootstrapped");
                assertThat(entry.target()).isEqualTo("founder");
            });
            assertNoSecretsInAudit(audit, OWNER_PASSWORD, USER_PASSWORD, founderAuth.token());
        }

        // 2. Restart idempotency: deleting one-time password file or passing a different owner env
        // on an existing database keeps the original owner intact.
        Files.delete(pwFile);
        try (var restarted = startServer(dataDir,
                "--joint.owner.username=impostor",
                "--joint.owner.password=different-password-123")) {
            ServerAddress addr = addressOf(restarted);
            AuthResponse founderAuth = new AuthClient(transport, addr).login("founder", OWNER_PASSWORD);
            assertThat(new JointApi(transport, addr, founderAuth.token()).me().role()).isEqualTo(Roles.OWNER);
            assertThatThrownBy(() -> new AuthClient(transport, addr).login("impostor", "different-password-123"))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(ErrorCodes.UNAUTHORIZED));
        }
    }

    @Test
    void invalidBootstrapConfigAbortsStartupWithoutOpeningNetwork() throws Exception {
        Path missingFile = tempDir.resolve("does-not-exist.secret");
        Path emptyFile = tempDir.resolve("empty.secret");
        Files.writeString(emptyFile, "\n");

        List<String[]> badConfigs = List.of(
                new String[] {"--joint.owner.username=founder"},
                new String[] {"--joint.owner.password=" + OWNER_PASSWORD},
                new String[] {"--joint.owner.username=founder", "--joint.owner.password=" + OWNER_PASSWORD,
                        "--joint.owner.password-file=" + emptyFile},
                new String[] {"--joint.owner.username=founder", "--joint.owner.password-file=" + missingFile},
                new String[] {"--joint.owner.username=founder", "--joint.owner.password-file=" + emptyFile},
                new String[] {"--joint.owner.username=founder", "--joint.owner.password=short"},
                new String[] {"--joint.owner.username=x", "--joint.owner.password=" + OWNER_PASSWORD},
                new String[] {"--joint.registration=invalid_mode"}
        );
        int index = 0;
        for (String[] args : badConfigs) {
            Path dir = Files.createDirectory(tempDir.resolve("bad-boot-" + index++));
            assertThatThrownBy(() -> startServer(dir, args).close())
                    .as("startup must abort for %s", List.of(args))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    @Test
    void settingsLocksRegistrationModesInvitesRbacOwnershipTransferAndSecretFreeAudit() throws Exception {
        Path dataDir = Files.createDirectory(tempDir.resolve("admin-db"));
        String inviteCode;
        String founderToken;

        // Start with default-role explicitly overridden via CLI (locked per D14).
        try (var server = startServer(dataDir,
                "--joint.owner.username=alice",
                "--joint.owner.password=" + OWNER_PASSWORD,
                "--joint.default-role=guest")) {
            ServerAddress addr = addressOf(server);
            AuthResponse aliceAuth = new AuthClient(transport, addr).login("alice", OWNER_PASSWORD);
            founderToken = aliceAuth.token();
            JointApi alice = new JointApi(transport, addr, founderToken);

            // Unauthenticated callers cannot access admin endpoints (S6).
            JointApi anon = new JointApi(transport, addr, null);
            assertApiError(ErrorCodes.UNAUTHORIZED, anon::serverSettings);
            assertApiError(ErrorCodes.UNAUTHORIZED, () -> anon.auditLog(null, 10));
            assertApiError(ErrorCodes.UNAUTHORIZED, () -> anon.createInvite(new CreateInviteRequest(Roles.MEMBER, 1, 24)));
            assertApiError(ErrorCodes.UNAUTHORIZED, () -> anon.transferServerOwnership("alice", OWNER_PASSWORD));

            // Initial settings show default-role locked by CLI config.
            ServerSettings initial = alice.serverSettings();
            assertThat(initial.defaultRole()).isEqualTo(Roles.GUEST);
            assertThat(initial.registration()).isEqualTo(RegistrationModes.OPEN);
            assertThat(initial.locked()).containsExactly(SettingKeys.DEFAULT_ROLE);

            // Owner cannot override a locked setting.
            assertApiError(ErrorCodes.FORBIDDEN, () -> alice.updateServerSettings(
                    new UpdateServerSettingsRequest(null, null, Roles.MEMBER, null)));

            // Register bob (becomes guest via locked default-role), promote bob to admin; register dave as member.
            AuthResponse bobAuth = new AuthClient(transport, addr).register("bob", USER_PASSWORD);
            JointApi bob = new JointApi(transport, addr, bobAuth.token());
            assertThat(bob.me().role()).isEqualTo(Roles.GUEST);
            alice.setRole("bob", Roles.ADMIN);

            AuthResponse daveAuth = new AuthClient(transport, addr).register("dave", USER_PASSWORD);
            JointApi dave = new JointApi(transport, addr, daveAuth.token());
            alice.setRole("dave", Roles.MEMBER);

            // Owner updates unlocked settings -> reflected immediately in /api/server.
            long twentyMib = 20L * 1024L * 1024L;
            ServerSettings updated = alice.updateServerSettings(
                    new UpdateServerSettingsRequest("Lab Team", RegistrationModes.INVITE, null, twentyMib));
            assertThat(updated.serverName()).isEqualTo("Lab Team");
            assertThat(updated.registration()).isEqualTo(RegistrationModes.INVITE);
            assertThat(updated.maxUploadBytes()).isEqualTo(twentyMib);

            ServerInfo liveInfo = anon.serverInfo();
            assertThat(liveInfo.name()).isEqualTo("Lab Team");
            assertThat(liveInfo.registration()).isEqualTo(RegistrationModes.INVITE);

            // RBAC checks:
            // - member (dave) forbidden on everything admin
            assertApiError(ErrorCodes.FORBIDDEN, dave::serverSettings);
            assertApiError(ErrorCodes.FORBIDDEN, () -> dave.updateServerSettings(
                    new UpdateServerSettingsRequest("Hacked", null, null, null)));
            assertApiError(ErrorCodes.FORBIDDEN, () -> dave.createInvite(new CreateInviteRequest(Roles.MEMBER, 1, 24)));
            assertApiError(ErrorCodes.FORBIDDEN, () -> dave.auditLog(null, 10));
            assertApiError(ErrorCodes.FORBIDDEN, () -> dave.transferServerOwnership("dave", USER_PASSWORD));

            // - admin (bob) can view settings and create invites, but cannot change settings, read audit, or transfer owner
            assertThat(bob.serverSettings().serverName()).isEqualTo("Lab Team");
            assertApiError(ErrorCodes.FORBIDDEN, () -> bob.updateServerSettings(
                    new UpdateServerSettingsRequest("Bob Space", null, null, null)));
            assertApiError(ErrorCodes.FORBIDDEN, () -> bob.auditLog(null, 10));
            assertApiError(ErrorCodes.FORBIDDEN, () -> bob.transferServerOwnership("bob", USER_PASSWORD));

            // Invite mode blocks registration without a code and with an unknown code.
            assertApiError(ErrorCodes.REGISTRATION_CLOSED, () -> new AuthClient(transport, addr).register("noinv", USER_PASSWORD));
            assertApiError(ErrorCodes.REGISTRATION_CLOSED,
                    () -> new AuthClient(transport, addr).register("badinv", USER_PASSWORD, "AAAA-BBBB-CCCC-DDDD"));

            // Admin creates a single-use invite (role=member); 6 concurrent threads race to use it -> exactly 1 succeeds!
            InviteResponse singleUse = bob.createInvite(new CreateInviteRequest(Roles.MEMBER, 1, 24));
            inviteCode = singleUse.code();
            assertThat(inviteCode).matches("[0-9A-HJKMNP-TV-Z]{4}(-[0-9A-HJKMNP-TV-Z]{4}){3}");

            ExecutorService pool = Executors.newFixedThreadPool(6);
            CountDownLatch go = new CountDownLatch(1);
            AtomicInteger succeeded = new AtomicInteger();
            AtomicInteger rejected = new AtomicInteger();
            List<Future<?>> tasks = new ArrayList<>();
            for (int i = 0; i < 6; i++) {
                String candidate = "invuser_" + i;
                tasks.add(pool.submit(() -> {
                    try {
                        go.await(10, TimeUnit.SECONDS);
                        AuthResponse r = new AuthClient(transport, addr).register(candidate, USER_PASSWORD, inviteCode);
                        assertThat(new JointApi(transport, addr, r.token()).me().role()).isEqualTo(Roles.MEMBER);
                        succeeded.incrementAndGet();
                    } catch (ApiException e) {
                        assertThat(e.code()).isEqualTo(ErrorCodes.REGISTRATION_CLOSED);
                        rejected.incrementAndGet();
                    } catch (Exception e) {
                        throw new RuntimeException(e);
                    }
                }));
            }
            go.countDown();
            for (Future<?> task : tasks) {
                task.get(20, TimeUnit.SECONDS);
            }
            pool.shutdownNow();
            assertThat(succeeded.get()).isEqualTo(1);
            assertThat(rejected.get()).isEqualTo(5);

            // Closed mode rejects registration EVEN with a fresh valid invite (C9.2).
            InviteResponse unusedInvite = alice.createInvite(new CreateInviteRequest(Roles.MEMBER, 5, 24));
            alice.updateServerSettings(new UpdateServerSettingsRequest(null, RegistrationModes.CLOSED, null, null));
            assertApiError(ErrorCodes.REGISTRATION_CLOSED,
                    () -> new AuthClient(transport, addr).register("closed1", USER_PASSWORD));
            assertApiError(ErrorCodes.REGISTRATION_CLOSED,
                    () -> new AuthClient(transport, addr).register("closed2", USER_PASSWORD, unusedInvite.code()));

            // Ownership transfer: wrong password fails, unknown user fails, valid transfer demotes alice and promotes bob.
            assertApiError(ErrorCodes.UNAUTHORIZED, () -> alice.transferServerOwnership("bob", "wrong-password"));
            assertApiError(ErrorCodes.NOT_FOUND, () -> alice.transferServerOwnership("nobody", OWNER_PASSWORD));
            UserSummary promoted = alice.transferServerOwnership("bob", OWNER_PASSWORD);
            assertThat(promoted).isEqualTo(new UserSummary("bob", Roles.OWNER));
            assertThat(alice.me().role()).isEqualTo(Roles.ADMIN);
            assertThat(bob.me().role()).isEqualTo(Roles.OWNER);
            assertApiError(ErrorCodes.FORBIDDEN, () -> alice.auditLog(null, 10));

            // New owner reads full audit log and verifies zero secrets leaked (T7).
            List<AuditEntry> audit = bob.auditLog(null, 50);
            assertThat(audit).extracting(AuditEntry::action).contains(
                    "owner.bootstrapped", "role.changed", "settings.changed",
                    "invite.created", "invite.used", "owner.transferred");
            assertNoSecretsInAudit(audit, OWNER_PASSWORD, USER_PASSWORD, founderToken, inviteCode, unusedInvite.code());

            // Audit pagination via before=.
            List<AuditEntry> page1 = bob.auditLog(null, 2);
            assertThat(page1).hasSize(2);
            List<AuditEntry> page2 = bob.auditLog(page1.get(1).id(), 2);
            assertThat(page2).hasSize(2);
            assertThat(page2.get(0).id()).isLessThan(page1.get(1).id());
        }

        // Settings stored in DB persist across restart (and default-role is now unlocked without CLI override).
        try (var restarted = startServer(dataDir)) {
            ServerAddress addr = addressOf(restarted);
            AuthResponse bobAuth = new AuthClient(transport, addr).login("bob", USER_PASSWORD);
            ServerSettings persisted = new JointApi(transport, addr, bobAuth.token()).serverSettings();
            assertThat(persisted.serverName()).isEqualTo("Lab Team");
            assertThat(persisted.registration()).isEqualTo(RegistrationModes.CLOSED);
            assertThat(persisted.defaultRole()).isEqualTo(Roles.MEMBER);
            assertThat(persisted.maxUploadBytes()).isEqualTo(20L * 1024L * 1024L);
            assertThat(persisted.locked()).isEmpty();
        }
    }

    @Test
    void devModeConcurrentRegistrationOnEmptyDbElectsExactlyOneOwner() throws Exception {
        Path dataDir = Files.createDirectory(tempDir.resolve("dev-race-db"));
        try (var server = startServer(dataDir)) {
            ServerAddress addr = addressOf(server);
            ExecutorService pool = Executors.newFixedThreadPool(8);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                String name = "dev_" + i;
                futures.add(pool.submit(() -> {
                    go.await(10, TimeUnit.SECONDS);
                    AuthResponse res = new AuthClient(transport, addr).register(name, USER_PASSWORD);
                    return new JointApi(transport, addr, res.token()).me().role();
                }));
            }
            go.countDown();
            List<String> roles = new ArrayList<>();
            for (Future<String> f : futures) {
                roles.add(f.get(20, TimeUnit.SECONDS));
            }
            pool.shutdownNow();
            assertThat(roles.stream().filter(Roles.OWNER::equals).count()).isEqualTo(1);
            assertThat(roles.stream().filter(Roles.MEMBER::equals).count()).isEqualTo(7);
        }
    }

    private static void assertApiError(String expectedCode, Callable<?> call) {
        assertThatThrownBy(call::call)
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.code()).isEqualTo(expectedCode));
    }

    private static void assertNoSecretsInAudit(List<AuditEntry> entries, String... secrets) {
        for (AuditEntry entry : entries) {
            String combined = String.valueOf(entry.actor()) + "|" + entry.action() + "|"
                    + entry.target() + "|" + entry.detail();
            for (String secret : secrets) {
                assertThat(combined).as("audit entry must not leak secret").doesNotContain(secret);
                String compact = InviteRepository.normalize(secret);
                if (compact.length() >= 8) {
                    assertThat(combined).as("audit entry must not leak normalized secret").doesNotContain(compact);
                }
            }
        }
    }
}
