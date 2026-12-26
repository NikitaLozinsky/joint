package org.milk13.joint.client.core;

import java.io.IOException;
import java.time.Duration;
import java.util.function.Consumer;

/** Discovery can publish partial results before every network method has finished. */
@FunctionalInterface
public interface DiscoverySearch {
    ServerDiscovery.Result search(Duration timeout, boolean subnetScan, boolean thorough,
                                  Consumer<ServerDiscovery.Result> progress) throws IOException, InterruptedException;
}
