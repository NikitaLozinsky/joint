package org.milk13.joint.client.jvm;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.milk13.joint.client.core.ApiException;
import org.milk13.joint.client.core.DiscoveredServer;
import org.milk13.joint.client.core.JointApi;
import org.milk13.joint.client.core.Messenger;
import org.milk13.joint.client.core.ServerAddress;
import org.milk13.joint.client.core.ServerDiscovery;
import org.milk13.joint.client.core.transport.Transport;
import org.milk13.joint.client.jvm.ClientStore.Profile;
import org.milk13.joint.client.jvm.ClientStore.SavedServer;
import org.milk13.joint.client.okhttp.OkHttpTransport;
import org.milk13.joint.protocol.BeaconCodec;
import org.milk13.joint.protocol.Fingerprints;

/** A saved session must keep its original pin even if another client moves the profile. */
public final class ServerFollower implements Messenger.Relocation {
    @FunctionalInterface
    interface Search {
        List<DiscoveredServer> find(String id, String fingerprint, boolean sweep) throws IOException, InterruptedException;
    }

    private final ClientStore store;
    private final Search search;
    private final OkHttpTransport transport;
    private volatile SavedServer saved;

    public static Messenger messenger(ClientStore store, Transport shared, Profile profile, Messenger.Listener listener) {
        return messenger(store, shared, profile, listener, new ServerDiscovery()::find);
    }

    static Messenger messenger(ClientStore store, Transport shared, Profile profile, Messenger.Listener listener, Search search) {
        if (profile.server().certSha256() == null || profile.server().route() != null) {
            return new Messenger(shared, profile.address(), profile.username(), profile.token(), listener);
        }
        var follower = new ServerFollower(store, profile.server(), search);
        var messenger = new Messenger(follower.transport, profile.address(), profile.username(), profile.token(), listener);
        messenger.setRelocation(follower);
        return messenger;
    }

    private ServerFollower(ClientStore store, SavedServer server, Search search) {
        this.store = store;
        this.saved = server;
        this.search = search;
        this.transport = OkHttpTransport.withPins(uri -> {
            if (!server.certSha256().equals(store.fingerprintFor(uri))) {
                throw new UncheckedIOException(new IOException("Saved server trust changed"));
            }
            return server.certSha256();
        });
    }

    @Override public void connected(String id) {
        if (BeaconCodec.id(id) && !id.equals(saved.serverId())) update(id, saved.address());
    }

    @Override public ServerAddress find() throws IOException, InterruptedException {
        SavedServer current = saved;
        String id = current.serverId();
        if (!BeaconCodec.id(id)) return null;
        String fp = Fingerprints.compact(current.certSha256());
        var candidates = search.find(id, fp, store.settings().subnetScan());
        try (var probe = OkHttpTransport.withPins(uri -> current.certSha256())) {
            for (var candidate : candidates) {
                if (Thread.interrupted()) throw new InterruptedException();
                var address = candidate.address();
                if (!id.equals(candidate.serverId()) || !candidate.tls() || !address.secure()
                        || !fp.equals(candidate.shortFingerprint()) || current.sameServer(address)) continue;
                try {
                    var info = new JointApi(probe, address, null).serverInfo();
                    if (id.equals(info.serverId())) return address;
                } catch (IOException | ApiException ignored) {
                    // A forged or stale advertisement must not hide the next candidate.
                }
            }
        }
        return null;
    }

    @Override public ServerAddress accept(ServerAddress verified) {
        return update(saved.serverId(), verified);
    }

    private ServerAddress update(String id, ServerAddress address) {
        try {
            var updated = store.updateIdentity(saved, id, address);
            if (updated == null) return null;
            saved = updated;
            return updated.address();
        } catch (UncheckedIOException failure) {
            System.getLogger(ServerFollower.class.getName()).log(System.Logger.Level.WARNING,
                    "Cannot update saved server", failure);
            return null;
        }
    }

    @Override public void close() {
        transport.close();
    }
}
