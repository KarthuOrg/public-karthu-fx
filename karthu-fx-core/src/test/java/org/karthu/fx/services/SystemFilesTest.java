package org.karthu.fx.services;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.karthu.fx.services.SystemFiles.OperatingSystem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The commands the system files helper starts, through a starter that records them and answers as the test says, so
 * that nothing opens: Explorer from the Windows folder with {@code /select} and the file's association on Windows,
 * the file manager over D-Bus with {@code xdg-open} on the folder as the fallback and {@code xdg-open} for a file on
 * Linux, the host services elsewhere; a folder opened as a file is; paths with spaces, commas and umlauts; a failure
 * that reaches the caller, Explorer's exit code that does not; and the work done off the caller's thread.
 */
class SystemFilesTest {

    /** A name with a space, a comma and an umlaut, each of which a command line or a URI could break on. */
    private static final String AWKWARD_NAME = "Plan, März final.pdf";

    /** The Windows folder the tests' environment names, in capitals as Windows often reports it. */
    private static final Map<String, String> ENVIRONMENT = Map.of("SystemRoot", "C:\\WINDOWS");
    /** Explorer in that folder. */
    private static final String EXPLORER = "C:\\WINDOWS\\explorer.exe";

    @TempDir
    Path folder;

    // --- Windows -----------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Windows: Show in folder runs Explorer with /select and the file in quotes, so that a space or a comma"
            + " stays part of the path")
    void windowsShowInFolderSelectsTheFile() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder();

        done(files(OperatingSystem.WINDOWS, starter).showInFolder(file));

        assertEquals(List.of(List.of(EXPLORER, "/select,", "\"" + file + "\"")), starter.commands);
    }

    @Test
    @DisplayName("Windows: Open hands the file to Explorer, which starts the program the file's type is assigned to,"
            + " as a double click does")
    void windowsOpenThroughTheAssociation() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder();

        done(files(OperatingSystem.WINDOWS, starter).open(file));

        assertEquals(List.of(List.of(EXPLORER, "\"" + file + "\"")), starter.commands);
    }

    @Test
    @DisplayName("Windows: Open on a folder hands it to Explorer, which shows it, as Show in folder shows a file")
    void windowsOpenShowsAFolder() throws Exception {
        Path inner = Files.createDirectory(folder.resolve("Plan, März"));
        Recorder starter = new Recorder();

        done(files(OperatingSystem.WINDOWS, starter).open(inner));

        assertEquals(List.of(List.of(EXPLORER, "\"" + inner + "\"")), starter.commands);
    }

    @Test
    @DisplayName("Windows: Explorer starts by its full path in the Windows folder that SystemRoot names, so that an"
            + " explorer.exe in the current folder, which the program search looks into first, never runs")
    void windowsExplorerFromTheWindowsFolder() throws Exception {
        Path file = file("Plan.pdf");
        Recorder starter = new Recorder();
        SystemFiles files = files(OperatingSystem.WINDOWS, starter, Map.of("SystemRoot", "D:\\WinNT\\"));

        done(files.open(file));
        done(files.showInFolder(file));

        assertEquals(List.of("D:\\WinNT\\explorer.exe", "D:\\WinNT\\explorer.exe"),
                starter.commands.stream().map(List::getFirst).toList());
    }

    @Test
    @DisplayName("Windows: without SystemRoot, or with one that is blank or not absolute, Explorer starts from"
            + " C:\\Windows, never through the program search")
    void windowsExplorerWithoutSystemRoot() throws Exception {
        Path file = file("Plan.pdf");
        for (Map<String, String> environment : List.of(Map.<String, String>of(), Map.of("SystemRoot", " "),
                Map.of("SystemRoot", "Windows"), Map.of("SystemRoot", "\\Windows"))) {
            Recorder starter = new Recorder();

            done(files(OperatingSystem.WINDOWS, starter, environment).showInFolder(file));

            assertEquals("C:\\Windows\\explorer.exe", starter.commands.getFirst().getFirst(), environment.toString());
        }
    }

    @Test
    @DisplayName("Windows: Explorer's exit code is no failure, as it ends with 1 also when it showed the file")
    void explorersExitCodeIsNoFailure() throws Exception {
        Path file = file("Plan.pdf");
        Recorder starter = new Recorder(OptionalInt.of(1), OptionalInt.of(1));
        SystemFiles files = files(OperatingSystem.WINDOWS, starter);

        done(files.showInFolder(file));
        done(files.open(file));

        assertEquals(2, starter.commands.size());
    }

    @Test
    @DisplayName("Windows: Explorer that cannot be started fails the stage with the starter's exception")
    void windowsStartFailureReachesTheCaller() throws Exception {
        Path file = file("Plan.pdf");
        IOException missing = new IOException("Cannot run program \"explorer.exe\"");
        Recorder starter = new Recorder(missing);

        Throwable failure = failure(files(OperatingSystem.WINDOWS, starter).showInFolder(file));

        assertEquals(missing, failure);
    }

    // --- Linux -------------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("Linux: Show in folder asks the file manager over the session's D-Bus to show the file, its URI"
            + " percent-encoded, so that a space, a comma or an umlaut neither splits nor breaks it")
    void linuxShowInFolderAsksTheFileManager() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder();

        done(files(OperatingSystem.LINUX, starter).showInFolder(file));

        String uri = "file://" + folder.toString().replace(" ", "%20") + "/Plan%2C%20M%C3%A4rz%20final.pdf";
        assertEquals(List.of(List.of("dbus-send", "--session", "--print-reply", "--reply-timeout=5000",
                "--dest=org.freedesktop.FileManager1", "--type=method_call", "/org/freedesktop/FileManager1",
                "org.freedesktop.FileManager1.ShowItems", "array:string:" + uri, "string:")), starter.commands);
    }

    @Test
    @DisplayName("Linux: when the file manager's call fails, Show in folder opens the folder with xdg-open")
    void linuxFallsBackWhenTheCallFails() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder(OptionalInt.of(1), OptionalInt.of(0));

        done(files(OperatingSystem.LINUX, starter).showInFolder(file));

        assertEquals(2, starter.commands.size());
        assertEquals("dbus-send", starter.commands.get(0).getFirst());
        assertEquals(List.of("xdg-open", folder.toString()), starter.commands.get(1));
    }

    @Test
    @DisplayName("Linux: without dbus-send, Show in folder opens the folder with xdg-open")
    void linuxFallsBackWithoutDbusSend() throws Exception {
        Path file = file("Plan.pdf");
        Recorder starter = new Recorder(new IOException("Cannot run program \"dbus-send\""), OptionalInt.of(0));

        done(files(OperatingSystem.LINUX, starter).showInFolder(file));

        assertEquals(List.of("xdg-open", folder.toString()), starter.commands.get(1));
    }

    @Test
    @DisplayName("Linux: when the fallback fails too, the stage fails, naming xdg-open and its exit code")
    void linuxFallbackFailureReachesTheCaller() throws Exception {
        Path file = file("Plan.pdf");
        Recorder starter = new Recorder(OptionalInt.of(1), OptionalInt.of(3));

        Throwable failure = failure(files(OperatingSystem.LINUX, starter).showInFolder(file));

        assertInstanceOf(IOException.class, failure);
        assertTrue(failure.getMessage().contains("xdg-open") && failure.getMessage().contains("3"),
                failure.getMessage());
    }

    @Test
    @DisplayName("Linux: Open runs xdg-open on the file, its path as it is")
    void linuxOpenRunsXdgOpen() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder();

        done(files(OperatingSystem.LINUX, starter).open(file));

        assertEquals(List.of(List.of("xdg-open", file.toString())), starter.commands);
    }

    @Test
    @DisplayName("Linux: Open on a folder runs xdg-open on it, which opens the folder in the file manager")
    void linuxOpenOpensAFolder() throws Exception {
        Path inner = Files.createDirectory(folder.resolve("Plan, März"));
        Recorder starter = new Recorder();

        done(files(OperatingSystem.LINUX, starter).open(inner));

        assertEquals(List.of(List.of("xdg-open", inner.toString())), starter.commands);
    }

    @Test
    @DisplayName("Linux: xdg-open's non-zero exit code fails Open, and one still running after the wait counts as"
            + " started, as it may wait for the program it started")
    void linuxOpenFailsOnTheExitCode() throws Exception {
        Path file = file("Plan.pdf");
        Recorder starter = new Recorder(OptionalInt.of(4), OptionalInt.empty());
        SystemFiles files = files(OperatingSystem.LINUX, starter);

        Throwable failure = failure(files.open(file));
        done(files.open(file));

        assertInstanceOf(IOException.class, failure);
        assertTrue(failure.getMessage().contains("4"), failure.getMessage());
    }

    @Test
    @DisplayName("Linux: xdg-open that cannot be started fails Open with the starter's exception")
    void linuxOpenStartFailureReachesTheCaller() throws Exception {
        Path file = file("Plan.pdf");
        IOException missing = new IOException("Cannot run program \"xdg-open\"");

        Throwable failure = failure(files(OperatingSystem.LINUX, new Recorder(missing)).open(file));

        assertEquals(missing, failure);
    }

    // --- Any other system --------------------------------------------------------------------------------------------

    @Test
    @DisplayName("another system hands the file's URI, and for Show in folder the folder's, to the host services and"
            + " starts nothing")
    void otherSystemUsesTheHostServices() throws Exception {
        Path file = file(AWKWARD_NAME);
        Recorder starter = new Recorder();
        List<String> shown = new ArrayList<>();
        SystemFiles files = new SystemFiles(OperatingSystem.OTHER, starter, Runnable::run, shown::add);

        done(files.open(file));
        done(files.showInFolder(file));

        assertEquals(List.of(file.toUri().toString(), folder.toUri().toString()), shown);
        assertTrue(starter.commands.isEmpty());
    }

    @Test
    @DisplayName("another system: a host service that throws fails the stage")
    void otherSystemFailureReachesTheCaller() {
        RuntimeException broken = new IllegalStateException("no browser");
        SystemFiles files = new SystemFiles(OperatingSystem.OTHER, new Recorder(), Runnable::run, uri -> {
            throw broken;
        });

        assertEquals(broken, failure(files.open(folder.resolve("Plan.pdf"))));
    }

    // --- Every system ------------------------------------------------------------------------------------------------

    @Test
    @DisplayName("a file that is not there fails the stage before anything starts, also on Windows, where Explorer"
            + " would show some other folder instead")
    void missingFileFailsWithoutStarting() {
        Path gone = folder.resolve("gone.pdf");
        for (OperatingSystem system : List.of(OperatingSystem.WINDOWS, OperatingSystem.LINUX)) {
            Recorder starter = new Recorder();
            SystemFiles files = files(system, starter);

            assertInstanceOf(NoSuchFileException.class, failure(files.open(gone)), system.toString());
            assertInstanceOf(NoSuchFileException.class, failure(files.showInFolder(gone)), system.toString());
            assertTrue(starter.commands.isEmpty(), system.toString());
        }
    }

    @Test
    @DisplayName("the commands start on the executor, never on the caller's thread, which gets the stage at once")
    void startsOffTheCallersThread() throws Exception {
        Path file = file("Plan.pdf");
        Deque<Runnable> later = new ArrayDeque<>();
        Recorder starter = new Recorder();
        SystemFiles files = new SystemFiles(OperatingSystem.LINUX, starter, later::add, uri -> { });

        CompletableFuture<Void> stage = files.open(file).toCompletableFuture();

        assertFalse(stage.isDone());
        assertTrue(starter.commands.isEmpty());
        later.removeFirst().run();
        assertNull(stage.get());
        assertEquals(1, starter.commands.size());
    }

    @Test
    @DisplayName("a relative path counts from the working folder, so that no argument starts with a dash")
    void relativePathMadeAbsolute() throws Exception {
        Path relative = Path.of("").toAbsolutePath().relativize(file("-rf.pdf"));
        Recorder starter = new Recorder();

        done(files(OperatingSystem.LINUX, starter).open(relative));

        assertEquals(List.of("xdg-open", relative.toAbsolutePath().normalize().toString()),
                starter.commands.getFirst());
    }

    @Test
    @DisplayName("the current system is Windows, Linux or another by the name the JVM reports")
    void currentSystem() {
        assertEquals(OperatingSystem.WINDOWS, OperatingSystem.of("Windows 11"));
        assertEquals(OperatingSystem.LINUX, OperatingSystem.of("Linux"));
        assertEquals(OperatingSystem.OTHER, OperatingSystem.of("Mac OS X"));
        assertEquals(OperatingSystem.OTHER, OperatingSystem.of(null));
    }

    @Test
    @DisplayName("null arguments are refused")
    void refusesNull() {
        SystemFiles files = files(OperatingSystem.LINUX, new Recorder());
        assertThrows(NullPointerException.class, () -> files.open(null));
        assertThrows(NullPointerException.class, () -> files.showInFolder(null));
        assertThrows(NullPointerException.class, () -> new SystemFiles(null));
        assertThrows(NullPointerException.class,
                () -> new SystemFiles(null, new Recorder(), Runnable::run, uri -> { }));
        assertThrows(NullPointerException.class,
                () -> new SystemFiles(OperatingSystem.LINUX, null, Runnable::run, uri -> { }));
        assertThrows(NullPointerException.class,
                () -> new SystemFiles(OperatingSystem.LINUX, new Recorder(), null, uri -> { }));
        assertThrows(NullPointerException.class,
                () -> new SystemFiles(OperatingSystem.LINUX, new Recorder(), Runnable::run, null));
    }

    // --- Helpers -----------------------------------------------------------------------------------------------------

    /** The helper for the system, with the starter, running its work at once on the caller's thread. */
    private static SystemFiles files(OperatingSystem system, SystemFiles.Starter starter) {
        return files(system, starter, ENVIRONMENT);
    }

    /** The helper for the system, with the starter and the environment's variables. */
    private static SystemFiles files(OperatingSystem system, SystemFiles.Starter starter,
                                     Map<String, String> environment) {
        return new SystemFiles(system, starter, Runnable::run, uri -> {
            throw new AssertionError("the host services were asked for " + uri);
        }, environment::get);
    }

    /** A file of the name in the test's folder. */
    private Path file(String name) throws IOException {
        return Files.writeString(folder.resolve(name), "a file");
    }

    /** Checks that the stage completed without a failure. */
    private static void done(CompletionStage<Void> stage) throws Exception {
        CompletableFuture<Void> future = stage.toCompletableFuture();
        assertTrue(future.isDone(), "the stage is not complete");
        assertNull(future.get());
    }

    /** The failure the stage completed with. */
    private static Throwable failure(CompletionStage<Void> stage) {
        CompletableFuture<Void> future = stage.toCompletableFuture();
        assertTrue(future.isCompletedExceptionally(), "the stage did not fail");
        CompletionException thrown = assertThrows(CompletionException.class, future::join);
        return thrown.getCause();
    }

    /**
     * A starter that records every command and answers each with the next of its answers, an exit code, a program
     * still running or an exception, and with exit code 0 when they are used up.
     */
    private static final class Recorder implements SystemFiles.Starter {

        final List<List<String>> commands = new ArrayList<>();
        private final Deque<Object> answers = new ArrayDeque<>();

        Recorder(Object... answers) {
            this.answers.addAll(List.of(answers));
        }

        @Override
        public OptionalInt run(List<String> command) throws IOException {
            commands.add(List.copyOf(command));
            Object answer = answers.isEmpty() ? OptionalInt.of(0) : answers.removeFirst();
            if (answer instanceof IOException exception) {
                throw exception;
            }
            return (OptionalInt) answer;
        }
    }
}
