package org.milk13.joint.protocol;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Which build of Joint is running: version {@code 0.<stage>.<card>} of the plan, build number
 * (commits on that branch), commit and its date. Written by the build into
 * {@code org/milk13/joint/build-info.properties}; every program shows it, so the owner sees which
 * code was installed. Values the build could not find are {@code "unknown"}.
 */
public final class BuildInfo {

    private static final BuildInfo CURRENT = load();

    private final String version;
    private final String build;
    private final String commit;
    private final String date;
    private final boolean modified;

    private BuildInfo(String version, String build, String commit, String date, boolean modified) {
        this.version = version;
        this.build = build;
        this.commit = commit;
        this.date = date;
        this.modified = modified;
    }

    /** The build of the running program. */
    public static BuildInfo current() {
        return CURRENT;
    }

    /** {@code 0.7.1}. */
    public String version() {
        return version;
    }

    /** Build number: the number of commits, grows with every commit. */
    public String build() {
        return build;
    }

    /** Short commit hash, with {@code +} when built from sources with uncommitted changes. */
    public String commit() {
        return modified ? commit + "+" : commit;
    }

    /** Date of the commit, {@code 2026-11-19}. */
    public String date() {
        return date;
    }

    /** Whether the build found git: build number and commit are known. */
    public boolean known() {
        return !"unknown".equals(build) && !"unknown".equals(commit);
    }

    /**
     * {@code 0.7.1+61.47357e5}: version with build and commit as semantic-versioning build
     * metadata; {@code .dirty} is added for uncommitted changes, nothing without git.
     */
    public String full() {
        if (!known()) {
            return version;
        }
        return version + "+" + build + "." + commit + (modified ? ".dirty" : "");
    }

    @Override
    public String toString() {
        return "Joint " + full() + (known() ? " (" + date + ")" : "");
    }

    private static BuildInfo load() {
        Properties p = new Properties();
        try (InputStream in = BuildInfo.class.getResourceAsStream("/org/milk13/joint/build-info.properties")) {
            if (in != null) {
                p.load(in);
            }
        } catch (IOException e) {
            // The values stay "unknown".
        }
        return new BuildInfo(
                p.getProperty("version", "unknown"),
                p.getProperty("build", "unknown"),
                p.getProperty("commit", "unknown"),
                p.getProperty("date", "unknown"),
                Boolean.parseBoolean(p.getProperty("modified", "false")));
    }
}
