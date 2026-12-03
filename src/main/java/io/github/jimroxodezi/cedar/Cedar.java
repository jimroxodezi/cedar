package io.github.jimroxodezi.cedar;

import io.github.jimroxodezi.cedar.versions.Versions;
import io.github.jimroxodezi.cedar.versions.MavenCentralClient;
import io.github.jimroxodezi.cedar.versions.VersionResolver;
import io.github.jimroxodezi.cedar.versions.VersionCache;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

/**
 * Command-line entry point for Cedar, a small Maven project generator modelled
 * on {@code gradle init}.
 *
 * <p>Cedar is a Picocli command. It resolves project metadata from command-line
 * options or interactive prompts, validates it, renders the bundled templates,
 * and writes the resulting files to disk. The exit code is {@code 0} on
 * success, {@code 1} for invalid input or a non-empty target directory, and
 * {@code 2} for an I/O or generation failure.</p>
 *
 * @see ProjectSpec
 * @see Generator
 * @see ProjectWriter
 */
@Command(name = "cedar", mixinStandardHelpOptions = true, version = "cedar 0.1.0",
         description = "Generate a ready-to-build Maven project, like `gradle init`.")
public class Cedar implements Callable<Integer> {

    /**
     * Artifact ID supplied as the first positional argument. When omitted, the
     * value is requested interactively and is also used as the default target
     * directory name.
     */
    @Parameters(index = "0", arity = "0..1", description = "Artifact ID (also the default folder name)")
    String artifact;

    /**
     * Kind of project to generate. Defaults to {@link ProjectType#APP}.
     */
    @Option(names = {"-t", "--type"},
            description = "Project type: ${COMPLETION-CANDIDATES} (default: ${DEFAULT-VALUE})")
    ProjectType type = ProjectType.APP;

    /**
     * Maven group ID, for example {@code com.example}. Prompted for when absent.
     */
    @Option(names = {"-g", "--group"}, description = "Group ID, e.g. com.example")
    String group;

    /**
     * Root Java package for the generated sources. Defaults to the group ID.
     */
    @Option(names = {"-p", "--package"}, description = "Java package (default: the group ID)")
    String pkg;

    /**
     * Target Java feature release, for example {@code 25}. Prompted for when
     * absent.
     */
    @Option(names = {"-j", "--java"}, description = "Java release, e.g. 25")
    String java;

    /**
     * Destination directory. Defaults to {@code ./<artifact>} when not given.
     */
    @Option(names = "--into", description = "Directory to generate into (default: ./<artifact>)")
    Path into;

    /**
     * Whether generation may proceed into an existing non-empty directory.
     */
    @Option(names = "--overwrite", description = "Allow generating into a non-empty directory")
    boolean overwrite;

    /**
     * Whether to only print the files that would be created without writing
     * anything to disk.
     */
    @Option(names = "--dry-run", description = "Print the files that would be created, write nothing")
    boolean dryRun;

    /**
     * Whether to accept defaults instead of asking interactive questions.
     */
    @Option(names = {"-y", "--yes"}, description = "Accept defaults instead of asking questions")
    boolean yes;

    @Option(names = "--offline", description = "Don't contact Maven Central; use cached or bundled versions")
    boolean offline;

    /**
     * Launches the Cedar command-line application.
     *
     * @param args command-line arguments parsed by Picocli
     */
    public static void main(String[] args) {
        int exit = new CommandLine(new Cedar())
                .setCaseInsensitiveEnumValuesAllowed(true)
                .execute(args);
        System.exit(exit);
    }

    /**
     * Runs the generator using the parsed command-line options.
     *
     * <p>Any missing values are collected through {@link Prompter}; all values
     * are validated before a single file is written. A dry run prints the
     * target paths without touching the filesystem.</p>
     *
     * @return the process exit code: {@code 0} on success, {@code 1} for a
     *         validation or destination error, or {@code 2} for an I/O or
     *         generation failure
     */
    @Override
    public Integer call() {
        try {
            Prompter prompter = new Prompter(yes);
            String artifactId = artifact != null ? artifact : prompter.ask("Artifact ID", "myapp");
            String groupId = group != null ? group : prompter.ask("Group ID", "com.example");
            String release = java != null ? java : prompter.ask("Java release", defaultJavaRelease());
            String packageName = pkg != null ? pkg : groupId;

            List<String> errors = Validator.validate(artifactId, groupId, packageName, release);
            if (!errors.isEmpty()) {
                errors.forEach(e -> System.err.println("error: " + e));
                return 1;
            }

            Path root = into != null ? into : Path.of(artifactId);
            if (!overwrite && isNonEmptyDirectory(root)) {
                System.err.println("error: " + root + " is not empty (use --overwrite to continue)");
                return 1;
            }

            ProjectSpec spec = new ProjectSpec(type, artifactId, groupId, packageName, release);
            Versions versions = new VersionResolver(
                    new MavenCentralClient(), VersionCache.defaultCache(), offline,
                    msg -> System.err.println("warning: " + msg)).resolve();
            List<GeneratedFile> files = new Generator().generate(spec, versions);
            // List<GeneratedFile> files = new Generator().generate(spec, Versions.bundled());

            if (dryRun) {
                files.forEach(f -> System.out.println(root.resolve(f.path())));
                return 0;
            }

            new ProjectWriter().write(root, files);
            System.out.println("Created " + root.toAbsolutePath());
            System.out.println("Next: cd " + root + " && mvn verify");
            if (type == ProjectType.APP) {
                System.out.println("Run:  java -cp target/classes " + packageName + ".App");
            }
            return 0;
        } catch (IllegalStateException e) {
            System.err.println("error: " + e.getMessage());
            return 2;
        } catch (IOException e) {
            System.err.println("error: " + e.getMessage());
            return 2;
        }
    }

    /**
     * Returns the Java feature release of the JVM currently running Cedar.
     *
     * <p>This is only a fallback default: the JVM running Cedar is not
     * necessarily the JDK that Maven will use to build the generated
     * project.</p>
     *
     * @return the current JVM feature release, for example {@code "25"}
     */
    static String defaultJavaRelease() {
        return String.valueOf(Runtime.version().feature());
    }

    /**
     * Determines whether a path exists and would prevent generation.
     *
     * <p>A path counts as non-empty when it is an existing regular file or a
     * directory containing at least one entry.</p>
     *
     * @param p the destination path to inspect
     * @return {@code true} if {@code p} is a file or a non-empty directory,
     *         {@code false} if it is absent or an empty directory
     * @throws IOException if the directory cannot be listed
     */
    private static boolean isNonEmptyDirectory(Path p) throws IOException {
        if (!Files.exists(p)) return false;
        if (!Files.isDirectory(p)) return true;
        try (Stream<Path> entries = Files.list(p)) {
            return entries.findAny().isPresent();
        }
    }
}