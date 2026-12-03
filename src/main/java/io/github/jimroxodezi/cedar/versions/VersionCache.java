// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar.versions;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Properties;

/**
 * Best-effort on-disk cache of resolved versions.
 *
 * <p>Entries are stored as {@code version@epochSeconds} in a properties file.
 * Every cache operation is optional: missing, unreadable, or corrupt data is
 * treated as a cache miss and write failures are ignored, so caching never
 * prevents project generation.</p>
 */
public final class VersionCache {

    /** Properties file backing the cache. */
    private final Path file;

    /** Maximum age of an entry returned by {@link #fresh(String)}. */
    private final Duration ttl;

    /** In-memory copy of the cached entries. */
    private final Properties props = new Properties();

    /**
     * Creates a cache backed by the given file.
     *
     * <p>Existing entries are loaded eagerly; unreadable or malformed files are
     * ignored and the cache starts empty.</p>
     *
     * @param file the properties file used to persist entries
     * @param ttl  the time-to-live applied to fresh lookups
     */
    public VersionCache(Path file, Duration ttl) {
        this.file = file;
        this.ttl = ttl;
        if (Files.exists(file)) {
            try (Reader in = Files.newBufferedReader(file)) {
                props.load(in);
            } catch (IOException ignored) {
                // start empty
            }
        }
    }

    /**
     * Creates the default per-user cache.
     *
     * <p>The cache is stored under {@code $XDG_CACHE_HOME/cedar} or, when that
     * variable is unset, under {@code ~/.cache/cedar}. Entries remain fresh for
     * 24 hours.</p>
     *
     * @return a cache backed by the default user cache directory
     */
    public static VersionCache defaultCache() {
        String xdg = System.getenv("XDG_CACHE_HOME");
        Path base = (xdg != null && !xdg.isBlank())
                ? Path.of(xdg)
                : Path.of(System.getProperty("user.home"), ".cache");
        return new VersionCache(base.resolve("cedar").resolve("versions.properties"), Duration.ofHours(24));
    }

    /**
     * Returns a cached value that is still within the TTL.
     *
     * @param key the cache key
     * @return the fresh value, or empty if it is absent or expired
     */
    public Optional<String> fresh(String key) {
        return entry(key, true);
    }

    /**
     * Returns a cached value of any age.
     *
     * @param key the cache key
     * @return the cached value, or empty if it is absent or malformed
     */
    public Optional<String> any(String key) {
        return entry(key, false);
    }

    /**
     * Stores a value and persists the cache.
     *
     * <p>The entry is timestamped with the current time. Persistence is
     * best-effort; failures are ignored.</p>
     *
     * @param key     the cache key
     * @param version the resolved version to store
     */
    public void put(String key, String version) {
        props.setProperty(key, version + "@" + Instant.now().getEpochSecond());
        try {
            Files.createDirectories(file.getParent());
            try (Writer out = Files.newBufferedWriter(file)) {
                props.store(out, "cedar version cache");
            }
        } catch (IOException ignored) {
            // cache is optional
        }
    }

    /**
     * Decodes one cache entry and optionally enforces the TTL.
     *
     * @param key          the cache key
     * @param requireFresh whether an expired entry should be treated as a miss
     * @return the cached version, or empty if it is absent, malformed, or
     *         expired and freshness is required
     */
    private Optional<String> entry(String key, boolean requireFresh) {
        String raw = props.getProperty(key);
        if (raw == null) {
            return Optional.empty();
        }
        int at = raw.lastIndexOf('@');
        if (at < 0) {
            return Optional.empty();
        }
        try {
            Instant fetched = Instant.ofEpochSecond(Long.parseLong(raw.substring(at + 1)));
            if (requireFresh && fetched.plus(ttl).isBefore(Instant.now())) {
                return Optional.empty();
            }
            return Optional.of(raw.substring(0, at));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
}