// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar.versions;

import java.io.IOException;
import java.util.List;


/**
 * Supplies the published versions of a Maven artifact.
 *
 * <p>Implementations may fetch versions from a remote repository, read them
 * from a local source, or return fixtures in tests. Implementations are
 * expected to fail with {@link IOException} when the versions cannot be
 * obtained, allowing callers to fall back to cached or bundled values.</p>
 */
@FunctionalInterface
public interface VersionSource {
    /**
     * Returns the published versions of an artifact.
     *
     * @param groupId    the Maven group ID, for example
     *                   {@code org.apache.maven.plugins}
     * @param artifactId the Maven artifact ID, for example
     *                   {@code maven-compiler-plugin}
     * @return the available versions, possibly empty but never {@code null}
     * @throws IOException if the versions cannot be retrieved
     */
    List<String> versions(String groupId, String artifactId) throws IOException;
}