package io.github.jimroxodezi.cedar;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.github.jimroxodezi.cedar.versions.Versions;

/**
 * Builds the set of files that make up a generated Maven project.
 *
 * <p>The generator renders the templates bundled on the classpath for the
 * requested {@link ProjectType} and returns them as in-memory
 * {@link GeneratedFile} instances. It performs no file I/O; writing is
 * delegated to {@link ProjectWriter}.</p>
 */
public final class Generator {
    /** Engine used to substitute project values into the bundled templates. */
    private final TemplateEngine templateEngine = new TemplateEngine();

    /**
     * Renders every file required by the supplied project specification.
     *
     * @param spec     the project specification; see {@link ProjectSpec}
     * @param versions the Maven compiler plugin, Surefire plugin, and JUnit
     *                 versions to reference; see {@link Versions}
     * @return the generated files, each with a project-relative path and its
     *         rendered content
     */
    public List<GeneratedFile> generate(ProjectSpec spec, Versions versions) {
        Map<String,String> values = Map.of(
            "group", spec.groupId(),
            "artifact", spec.artifact(),
            "package", spec.pkg(),
            "javaRelease", spec.javaRelease(),
            "compilerPluginVersion", versions.compilerPlugin(),
            "surefirePluginVersion", versions.surefirePlugin(),
            "junitVersion", versions.junit()
        );

        String pkgPath = spec.pkg().replace('.', '/');
        boolean app = spec.type() == ProjectType.APP;
        String folder = app ? "app" : "library";
        String main = app ? "App" : "Library";

        List<GeneratedFile> files = new ArrayList<>();
        files.add(file("pom.xml", "/templates/common/pom.xml.tpl", values));
        files.add(file(".gitignore", "/templates/common/gitignore.tpl", values));
        files.add(file("src/main/java/" + pkgPath + "/" + main + ".java",
                        "/templates/" + folder + "/" + main + ".java.tpl", values));
        files.add(file("src/test/java/" + pkgPath + "/" + main + "Test.java",
                        "/templates/" + folder + "/" + main + "Test.java.tpl", values));
        return files;    
    }

    /**
     * Creates a single generated file by rendering one classpath template.
     *
     * @param path     the project-relative destination path
     * @param template the classpath location of the template resource
     * @param values   the placeholder values to substitute
     * @return a generated file containing the rendered content
     */
    private GeneratedFile file(String path, String template, Map<String, String> values) {
        return new GeneratedFile(Path.of(path), templateEngine.render(TemplateEngine.load(template), values));
    }
}