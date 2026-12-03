// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar.versions;

import java.util.Collection;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Selects and compares stable Maven version strings.
 *
 * <p>Only purely numeric, dot-separated versions are considered stable;
 * qualifiers such as {@code -alpha}, {@code -rc1}, and {@code -SNAPSHOT} are
 * excluded. Comparisons are numeric per segment, so {@code 3.10.0} sorts above
 * {@code 3.9.0}.</p>
 */
public final class VersionSelector {

    /**
     * Pattern for a stable version: one to four numeric, dot-separated
     * segments.
     *
     * <p>Qualifiers such as {@code -alpha}, {@code -beta}, {@code -M1},
     * {@code -rc1}, and {@code -SNAPSHOT} do not match.</p>
     */
    private static final Pattern STABLE = Pattern.compile("\\d{1,9}(\\.\\d{1,9}){0,3}");

    /**
     * Prevents instantiation of this utility class.
     */
    private VersionSelector() { }

    /**
     * Tests whether a version string is a stable numeric version.
     *
     * @param version the version to test
     * @return {@code true} if the version contains only numeric segments
     */
    public static boolean isStable(String version) {
        return STABLE.matcher(version).matches();
    }

    /**
     * Returns the major component of a version.
     *
     * @param version a dot-separated version string
     * @return the first numeric segment
     * @throws NumberFormatException if the first segment is not numeric
     */
    public static int major(String version) {
        return Integer.parseInt(version.split("\\.")[0]);
    }

    /**
     * Finds the highest stable version with the given major number.
     *
     * @param versions the candidate versions
     * @param major    the major version to match
     * @return the highest matching stable version, or empty if none matches
     */
    public static Optional<String> latestStable(Collection<String> versions, int major) {
        return versions.stream()
                .filter(VersionSelector::isStable)
                .filter(v -> major(v) == major)
                .max(VersionSelector::compare);
    }

    /**
     * Compares two versions numerically, segment by segment.
     *
     * <p>Missing segments are treated as zero, so {@code 3.10.0} compares
     * greater than {@code 3.9.0}.</p>
     *
     * @param a the first version
     * @param b the second version
     * @return a negative value, zero, or a positive value as {@code a} is less
     *         than, equal to, or greater than {@code b}
     */
    public static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int xi = i < x.length ? Integer.parseInt(x[i]) : 0;
            int yi = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (xi != yi) {
                return Integer.compare(xi, yi);
            }
        }
        return 0;
    }
}