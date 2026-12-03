package io.github.jimroxodezi.cedar.versions;


/**
 * Versions of the build tools referenced by the generated POM.
 *
 * @param compilerPlugin the {@code maven-compiler-plugin} version
 * @param surefirePlugin the {@code maven-surefire-plugin} version
 * @param junit          the JUnit Jupiter version
 */
public record Versions(String compilerPlugin, String surefirePlugin, String junit) {

    /**
     * Returns the versions bundled with this Cedar release.
     *
     * <p>These values provide an offline fallback and are used when no remote
     * version lookup is available.</p>
     *
     * @return the bundled compiler plugin, Surefire, and JUnit versions
     */
    public static Versions bundled() {
        return new Versions("3.14.0", "3.5.2", "5.11.4");
    }
}