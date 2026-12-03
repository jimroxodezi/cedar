// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar.versions;

import java.io.IOException;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Resolves the plugin versions used by a generated project.
 *
 * <p>Resolution prefers a fresh cache entry, then a remote lookup through the
 * configured {@link VersionSource}, and finally any cached value or the bundled
 * fallback. Resolved plugin versions are never allowed to fall below the
 * versions Cedar was tested with. JUnit is always taken from the bundled
 * {@link Versions}, since its version is not resolved remotely.</p>
 */
public final class VersionResolver {

    /** Group ID shared by the Maven plugins Cedar resolves. */
    private static final String PLUGINS_GROUP = "org.apache.maven.plugins";

    /** Source consulted for published versions. */
    private final VersionSource source;

    /** Cache of previously resolved versions. */
    private final VersionCache cache;

    /** Whether remote lookups are disabled. */
    private final boolean offline;

    /** Sink for one-time user-facing warnings. */
    private final Consumer<String> warn;

    /** Whether the unreachable-repository warning has already been emitted. */
    private boolean warned;

    /**
     * Creates a resolver.
     *
     * @param source  the source consulted for published versions
     * @param cache   the cache of previously resolved versions
     * @param offline whether remote lookups are disabled
     * @param warn    the sink for one-time user-facing warnings
     */
    public VersionResolver(VersionSource source, VersionCache cache, boolean offline, Consumer<String> warn) {
        this.source = source;
        this.cache = cache;
        this.offline = offline;
        this.warn = warn;
    }

    /**
     * Resolves the versions to use in a generated POM.
     *
     * @return the resolved compiler plugin, Surefire plugin, and bundled JUnit
     *         versions
     */
    public Versions resolve() {
        Versions bundled = Versions.bundled();
        return new Versions(
                plugin("maven-compiler-plugin", bundled.compilerPlugin()),
                plugin("maven-surefire-plugin", bundled.surefirePlugin()),
                bundled.junit());
    }

    /**
     * Resolves one plugin, refusing to go below the bundled version.
     *
     * @param artifactId the plugin artifact ID
     * @param bundled    the version bundled with Cedar
     * @return the higher of the resolved and bundled versions
     */
    private String plugin(String artifactId, String bundled) {
        String found = lookup(artifactId, bundled);
        // never go below the version Cedar itself was tested with
        return VersionSelector.compare(found, bundled) >= 0 ? found : bundled;
    }

    /**
     * Looks up the latest stable version with the same major version as the
     * bundled version.
     *
     * @param artifactId the plugin artifact ID
     * @param bundled    the bundled version, whose major version anchors the
     *                   search
     * @return a fresh cached, newly resolved, stale cached, or bundled version
     */
    private String lookup(String artifactId, String bundled) {
        int major = VersionSelector.major(bundled);
        String key = PLUGINS_GROUP + "/" + artifactId + "/" + major;

        Optional<String> fresh = cache.fresh(key);
        if (fresh.isPresent()) {
            return fresh.get();
        }
        if (!offline) {
            try {
                Optional<String> latest =
                        VersionSelector.latestStable(source.versions(PLUGINS_GROUP, artifactId), major);
                if (latest.isPresent()) {
                    cache.put(key, latest.get());
                    return latest.get();
                }
            } catch (IOException e) {
                if (!warned) {
                    warned = true;
                    warn.accept("could not reach Maven Central (" + e.getMessage()
                            + "); using cached or bundled plugin versions");
                }
            }
        }
        return cache.any(key).orElse(bundled);
    }
}