package org.karthu.fx.services;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Hands a local file or folder to the system's own programs: <i>Open</i> starts the program the system assigns to the
 * file's type, or shows a folder in the system's file manager, <i>Show in folder</i> shows the file selected in the
 * file manager. An application's buttons of these names, such as a chat's for a saved file or one that opens a folder
 * of the application's, call it rather than the host services, which hand a path on as a web address and so may open
 * it in the browser.
 * <pre>{@code
 * SystemFiles files = new SystemFiles(getHostServices()::showDocument);
 * files.showInFolder(path).whenComplete((done, failure) -> {
 *     if (failure != null) {
 *         Platform.runLater(() -> showError("The folder could not be shown.", failure));
 *     }
 * });
 * }</pre>
 *
 * <p>The command depends on the system:
 * <ul>
 *   <li><b>Windows:</b> <i>Show in folder</i> runs Explorer with {@code /select} and the file, <i>Open</i> hands the
 *       file to Explorer, which starts it through its association, as a double click does, or shows the folder.
 *       Explorer starts by its full path, {@code explorer.exe} in the Windows folder that the variable
 *       {@code SystemRoot} names, or in {@code C:\Windows} when it names no absolute path, never through the
 *       program search, which looks into the current folder before the Windows folder, so that an
 *       {@code explorer.exe} lying in the current folder never runs. Explorer ends with a non-zero exit code also
 *       when it worked, so its exit code is no failure; only Explorer that cannot be started is.</li>
 *   <li><b>Linux:</b> <i>Show in folder</i> asks the file manager over the session's D-Bus, the interface
 *       {@code org.freedesktop.FileManager1} and its method {@code ShowItems}, which the file managers of GNOME, KDE,
 *       Xfce and others offer, through {@code dbus-send}, a part of D-Bus itself; when the call fails or
 *       {@code dbus-send} is missing, it opens the file's folder with {@code xdg-open}. <i>Open</i> runs
 *       {@code xdg-open} on the file or the folder. A non-zero exit code of {@code xdg-open} is a failure; one still
 *       running after {@value #WAIT_SECONDS} seconds counts as started, as {@code xdg-open} may wait for the program
 *       it started. {@code xdg-open} hands the file or folder to the opener of the desktop it recognises, by
 *       {@code XDG_CURRENT_DESKTOP} and the like, such as GNOME's, KDE's or Xfce's. On a desktop it does not
 *       recognise, such as a bare window manager, it tries the programs the MIME database and mailcap name, and
 *       hands a file or folder that none of them opens to a web browser, {@code x-www-browser}, Firefox, Chromium or
 *       another it finds. There <i>Open</i> on a type no program is assigned to, and <i>Show in folder</i> where no
 *       file manager answers over D-Bus and none is the folders' program, may open the browser.</li>
 *   <li><b>Any other system:</b> the file's URI, or its folder's for <i>Show in folder</i>, goes to the host services,
 *       on the calling thread, as the application handed it on before.</li>
 * </ul>
 *
 * <p>Each argument goes to the program as one argument, never through a shell, and every path is made absolute
 * first, so a file's name never becomes an option or a second argument: a space, a comma, a quote or an umlaut stays
 * part of the name. On Windows and Linux a file or folder that is not there fails at once with a
 * {@link NoSuchFileException}.
 *
 * <p>Both methods return at once and start the programs on a background thread, never on the JavaFX Application
 * Thread; the stage they return completes on that thread, so hand a failure back to the JavaFX Application Thread to
 * show it. A test or an application of its own replaces the {@link Starter}, which starts the commands, and the
 * executor, which runs them.
 *
 * @since 1.1.0-RC3
 */
public final class SystemFiles {

    /**
     * How long a command may run before it counts as started, in seconds.
     *
     * @since 1.1.0-RC3
     */
    public static final int WAIT_SECONDS = 10;

    /** How long {@code dbus-send} waits for the file manager's answer, in milliseconds. */
    private static final int REPLY_TIMEOUT_MILLIS = 5000;
    /** The Windows folder of a standard installation, for an environment that names none. */
    private static final String WINDOWS_FOLDER = "C:\\Windows";
    /** An absolute Windows path: a drive letter, a colon and a backslash or a slash. */
    private static final Pattern ABSOLUTE_WINDOWS_PATH = Pattern.compile("[A-Za-z]:[\\\\/].*");

    private final OperatingSystem system;
    private final Starter starter;
    private final Executor executor;
    private final Consumer<String> showDocument;
    private final String explorer;

    /**
     * Makes the helper for the system the program runs on, starting real processes on background threads.
     *
     * @param showDocument what hands a URI to the system on any system but Windows and Linux, as a rule
     *                     {@code getHostServices()::showDocument} of the application
     * @throws NullPointerException if {@code showDocument} is null
     * @since 1.1.0-RC3
     */
    public SystemFiles(Consumer<String> showDocument) {
        this(OperatingSystem.current(), Starter.processes(), Background.EXECUTOR, showDocument);
    }

    /**
     * Makes the helper for a given system, with the starter and the executor given, such as a test's that records the
     * commands and runs them at once.
     *
     * @param system       the system whose commands to start
     * @param starter      what starts a command
     * @param executor     what runs the starter, off the JavaFX Application Thread
     * @param showDocument what hands a URI to the system on any system but Windows and Linux
     * @throws NullPointerException if an argument is null
     * @since 1.1.0-RC3
     */
    public SystemFiles(OperatingSystem system, Starter starter, Executor executor, Consumer<String> showDocument) {
        this(system, starter, executor, showDocument, System::getenv);
    }

    /** Makes the helper with the environment's variables given, as a test gives the Windows folder. */
    SystemFiles(OperatingSystem system, Starter starter, Executor executor, Consumer<String> showDocument,
                Function<String, String> environment) {
        this.system = Objects.requireNonNull(system, "system");
        this.starter = Objects.requireNonNull(starter, "starter");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.showDocument = Objects.requireNonNull(showDocument, "showDocument");
        this.explorer = explorerIn(Objects.requireNonNull(environment, "environment").apply("SystemRoot"));
    }

    /**
     * Opens a file with the program the system assigns to its type, or shows a folder in the system's file manager.
     *
     * @param file the file or the folder
     * @return a stage that completes once the program started, or fails with the reason, such as an
     *         {@link IOException} for a command that could not be started or failed
     * @throws NullPointerException if the file is null
     * @since 1.1.0-RC3
     */
    public CompletionStage<Void> open(Path file) {
        Path absolute = absolute(file);
        return switch (system) {
            case WINDOWS -> start(absolute, () -> explorer(List.of(explorer, quoted(absolute))));
            case LINUX -> start(absolute, () -> xdgOpen(absolute));
            case OTHER -> hostServices(absolute.toUri().toString());
        };
    }

    /**
     * Shows a file in the system's file manager, selected where the system can, else its folder.
     *
     * @param file the file
     * @return a stage that completes once the file manager was asked, or fails with the reason, such as an
     *         {@link IOException} for a command that could not be started or failed
     * @throws NullPointerException if the file is null
     * @since 1.1.0-RC3
     */
    public CompletionStage<Void> showInFolder(Path file) {
        Path absolute = absolute(file);
        Path folder = absolute.getParent() == null ? absolute : absolute.getParent();
        return switch (system) {
            case WINDOWS -> start(absolute, () -> explorer(List.of(explorer, "/select,", quoted(absolute))));
            case LINUX -> start(absolute, () -> {
                if (!showItems(absolute)) {
                    xdgOpen(folder);
                }
            });
            case OTHER -> hostServices(folder.toUri().toString());
        };
    }

    // --- The commands ------------------------------------------------------------------------------------------------

    /** The path, absolute and without {@code .} and {@code ..}, so that no argument starts with a dash. */
    private static Path absolute(Path file) {
        return Objects.requireNonNull(file, "file").toAbsolutePath().normalize();
    }

    /**
     * A path in double quotes, which Windows does not allow in a name: Explorer splits its arguments at commas, and the
     * quotes keep a comma in a name, and Java's process start passes an argument in quotes on as it is.
     */
    private static String quoted(Path path) {
        return "\"" + path + "\"";
    }

    /**
     * Explorer by its full path in the Windows folder that {@code SystemRoot} names, which Windows sets for every
     * program, or in {@code C:\Windows} when it names no absolute path. The program search, which a bare
     * {@code explorer.exe} would go through, looks into Java's own folder and the current folder before the Windows
     * folder, so that an {@code explorer.exe} lying in the folder the application runs in would start.
     */
    private static String explorerIn(String systemRoot) {
        String folder = systemRoot == null ? "" : systemRoot.strip();
        if (!ABSOLUTE_WINDOWS_PATH.matcher(folder).matches()) {
            folder = WINDOWS_FOLDER;
        }
        return folder.replaceFirst("[\\\\/]+$", "") + "\\explorer.exe";
    }

    /** Runs Explorer: only a start that fails is a failure, as its exit code is not 0 also when it worked. */
    private void explorer(List<String> command) throws IOException, InterruptedException {
        starter.run(command);
    }

    /** Runs {@code xdg-open} on a path: a non-zero exit code is a failure, a program still running is not. */
    private void xdgOpen(Path path) throws IOException, InterruptedException {
        OptionalInt exit = starter.run(List.of("xdg-open", path.toString()));
        if (exit.isPresent() && exit.getAsInt() != 0) {
            throw new IOException("xdg-open ended with exit code " + exit.getAsInt());
        }
    }

    /**
     * Asks the file manager over the session's D-Bus to show the file selected, waiting for its answer.
     *
     * @return whether the file manager answered; false when the call failed, timed out or {@code dbus-send} is missing
     */
    private boolean showItems(Path file) throws InterruptedException {
        try {
            OptionalInt exit = starter.run(List.of("dbus-send", "--session", "--print-reply",
                    "--reply-timeout=" + REPLY_TIMEOUT_MILLIS, "--dest=org.freedesktop.FileManager1",
                    "--type=method_call", "/org/freedesktop/FileManager1", "org.freedesktop.FileManager1.ShowItems",
                    "array:string:" + fileUri(file), "string:"));
            return exit.isPresent() && exit.getAsInt() == 0;
        } catch (IOException missing) {
            return false;
        }
    }

    /**
     * The file's URI with every byte but the unreserved characters and the slash percent-encoded: {@code dbus-send}
     * splits an array at commas, and an encoded comma, space or umlaut is the same file to every file manager.
     */
    static String fileUri(Path file) {
        StringBuilder uri = new StringBuilder("file://");
        for (byte b : file.toString().getBytes(StandardCharsets.UTF_8)) {
            char c = (char) (b & 0xFF);
            if (c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || "-._~/".indexOf(c) >= 0) {
                uri.append(c);
            } else {
                uri.append('%').append(String.format(Locale.ROOT, "%02X", b & 0xFF));
            }
        }
        return uri.toString();
    }

    // --- Running them ------------------------------------------------------------------------------------------------

    /** Runs a command's work on the executor, after checking that the file is there. */
    private CompletionStage<Void> start(Path file, Work work) {
        CompletableFuture<Void> stage = new CompletableFuture<>();
        executor.execute(() -> {
            try {
                if (!Files.exists(file)) {
                    throw new NoSuchFileException(file.toString());
                }
                work.run();
                stage.complete(null);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                stage.completeExceptionally(interrupted);
            } catch (IOException | RuntimeException failure) {
                stage.completeExceptionally(failure);
            }
        });
        return stage;
    }

    /** Hands a URI to the host services on the calling thread. */
    private CompletionStage<Void> hostServices(String uri) {
        try {
            showDocument.accept(uri);
            return CompletableFuture.completedFuture(null);
        } catch (RuntimeException failure) {
            return CompletableFuture.failedFuture(failure);
        }
    }

    /** A command's work on the background thread. */
    @FunctionalInterface
    private interface Work {
        void run() throws IOException, InterruptedException;
    }

    /** The shared threads of the helpers made for the current system: daemons, so that they never keep a JVM up. */
    private static final class Background {
        static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(task -> {
            Thread thread = new Thread(task, "karthu-fx-system-files");
            thread.setDaemon(true);
            return thread;
        });
    }

    // --- The system and the starter ----------------------------------------------------------------------------------

    /**
     * The systems the helper tells apart, each with its own commands.
     *
     * @since 1.1.0-RC3
     */
    public enum OperatingSystem {

        /**
         * Windows: Explorer.
         *
         * @since 1.1.0-RC3
         */
        WINDOWS,
        /**
         * Linux: the file manager over D-Bus and {@code xdg-open}.
         *
         * @since 1.1.0-RC3
         */
        LINUX,
        /**
         * Any other system: the host services.
         *
         * @since 1.1.0-RC3
         */
        OTHER;

        /**
         * Returns the system the program runs on, by the JVM's {@code os.name}.
         *
         * @return the current system
         * @since 1.1.0-RC3
         */
        public static OperatingSystem current() {
            return of(System.getProperty("os.name"));
        }

        /**
         * Returns the system of a name as the JVM's {@code os.name} gives it: Windows for a name that starts with
         * <i>Windows</i>, Linux for <i>Linux</i>, any other for the rest and for null.
         *
         * @param osName the name, such as <i>Windows 11</i>
         * @return the system
         * @since 1.1.0-RC3
         */
        public static OperatingSystem of(String osName) {
            if (osName == null) {
                return OTHER;
            }
            if (osName.startsWith("Windows")) {
                return WINDOWS;
            }
            return osName.startsWith("Linux") ? LINUX : OTHER;
        }
    }

    /**
     * What starts a command, which a test replaces to see the commands without opening anything.
     *
     * @since 1.1.0-RC3
     */
    @FunctionalInterface
    public interface Starter {

        /**
         * Starts a command, the program first and each argument as one, and waits for it to end, at most
         * {@value SystemFiles#WAIT_SECONDS} seconds. Called on the helper's executor, never on the JavaFX Application
         * Thread.
         *
         * @param command the program and its arguments
         * @return the command's exit code, or empty for one still running after the wait
         * @throws IOException          if the program cannot be started, such as one that is not installed
         * @throws InterruptedException if the thread is interrupted while it waits
         * @since 1.1.0-RC3
         */
        OptionalInt run(List<String> command) throws IOException, InterruptedException;

        /**
         * Returns the starter of real processes: no shell, no input, the output thrown away.
         *
         * @return the starter
         * @since 1.1.0-RC3
         */
        static Starter processes() {
            return command -> {
                Process process = new ProcessBuilder(command)
                        .redirectErrorStream(true)
                        .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                        .start();
                // No input: a program that reads gets the end at once.
                process.getOutputStream().close();
                if (process.waitFor(WAIT_SECONDS, TimeUnit.SECONDS)) {
                    return OptionalInt.of(process.exitValue());
                }
                return OptionalInt.empty();
            };
        }
    }
}
