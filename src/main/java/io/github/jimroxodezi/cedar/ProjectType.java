// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar;

/**
 * Enumerates the kinds of Maven projects Cedar can scaffold.
 *
 * <p>{@link #APP} produces a standalone application with an executable entry
 * point, while {@link #LIBRARY} produces a reusable library. The value selects
 * the template set used during generation.</p>
 */
public enum ProjectType { APP, LIBRARY }