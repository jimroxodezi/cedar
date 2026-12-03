package io.github.jimroxodezi.cedar;

import java.util.Scanner;

/**
 * Reads project values interactively from standard input.
 *
 * <p>When constructed in "accept defaults" mode (for example from
 * {@code --yes}), questions are skipped and defaults are returned immediately.
 * Otherwise each question is printed once and the user's answer is trimmed,
 * with an empty answer selecting the default.</p>
 */
public final class Prompter {

    /** Scanner over standard input, created once per prompter instance. */
    private final Scanner in = new Scanner(System.in);

    /** Whether questions are skipped and defaults returned without reading input. */
    private final boolean acceptDefaults;

    /**
     * Creates a prompter.
     *
     * @param acceptDefaults {@code true} to return defaults without prompting,
     *                       {@code false} to read answers from standard input
     */
    public Prompter(boolean acceptDefaults) {
        this.acceptDefaults = acceptDefaults;
    }

    /**
     * Prompts for a value, offering a default.
     *
     * @param label        the human-readable question label
     * @param defaultValue the value returned when the user enters nothing or
     *                     when defaults are accepted automatically
     * @return the trimmed user input, or {@code defaultValue} when the answer
     *         is empty
     * @throws IllegalStateException if no input is available and prompting is
     *                               still required
     */
    public String ask(String label, String defaultValue) {
        if (acceptDefaults) {
            return defaultValue;
        }
        System.out.print(label + " [" + defaultValue + "]: ");
        System.out.flush();
        if (!in.hasNextLine()) {
            System.out.println();
            throw new IllegalStateException(
                    "No input available for '" + label + "'. Pass it as a flag, or use --yes for defaults.");
        }
        String line = in.nextLine().trim();
        return line.isEmpty() ? defaultValue : line;
    }
}