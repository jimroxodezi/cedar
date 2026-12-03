// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar;

/**
 * Immutable specification of the Maven project to generate.
 *
 * @param type        the kind of project to produce, either an application or
 *                    a library
 * @param artifact    the artifact ID written to the POM and, for a library,
 *                    published to Maven Central
 * @param groupId     the Maven group ID, for example {@code com.example}
 * @param pkg         the root Java package for the generated sources
 * @param javaRelease the Java feature release targeted by the generated build
 */
public record ProjectSpec(ProjectType type, String artifact, String groupId,
    String pkg, String javaRelease) { }