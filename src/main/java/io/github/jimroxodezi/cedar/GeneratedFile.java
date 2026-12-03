// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar;

import java.nio.file.Path;

/**
 * A single file produced by the generator, held in memory before it is written.
 *
 * @param path    the destination path relative to the project root
 * @param content the fully rendered file content
 */
public record GeneratedFile(Path path, String content) { }