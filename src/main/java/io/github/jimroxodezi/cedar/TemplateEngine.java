// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Jimrox Odezi

package io.github.jimroxodezi.cedar;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Renders classpath templates by replacing {@code {{name}}} placeholders.
 *
 * <p>Placeholders are resolved from a caller-supplied map. Rendering fails fast
 * when a placeholder has no corresponding value, so template and model
 * mismatches surface during generation rather than producing incomplete
 * files.</p>
 */
public final class TemplateEngine {
    /**
     * Pattern matching template placeholders of the form {@code {{name}}},
     * where {@code name} consists of word characters.
     */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)\\}\\}");

    /**
     * Replaces every placeholder in a template with its corresponding value.
     *
     * @param template the template text containing {@code {{name}}} placeholders
     * @param values   the placeholder values keyed by name
     * @return the template with all placeholders substituted
     * @throws IllegalArgumentException if a placeholder has no matching value
     */
    public String render(String template, Map<String,String> values) {
        Matcher matcher = PLACEHOLDER.matcher(template);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String value = values.get(matcher.group(1));
            if (value == null) {
                throw new IllegalArgumentException("Missing template value: " + matcher.group(1));
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return out.toString();
    }

    /**
     * Reads a UTF-8 template from the application classpath.
     *
     * <p>The supplied path is a classpath resource, not a filesystem path, so it
     * continues to work when Cedar runs from a packaged JAR.</p>
     *
     * @param resourcePath the absolute classpath location of the resource
     * @return the resource content decoded as UTF-8
     * @throws IllegalStateException if the resource does not exist
     * @throws UncheckedIOException  if the resource cannot be read
     */
    public static String load(String resourcePath) {
        // Path or File will fail here. this is a resource package inside the jar.
        try (InputStream in = TemplateEngine.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Missing resource: " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}