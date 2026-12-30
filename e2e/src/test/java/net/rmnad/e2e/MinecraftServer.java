package net.rmnad.e2e;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.containers.wait.strategy.WaitAllStrategy;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;

/**
 * A real dedicated server running the jar under test. The target comes from the
 * {@code e2e.*} system properties set by {@code e2e/build.gradle}.
 */
class MinecraftServer extends GenericContainer<MinecraftServer> {

    // Pinned so an image update can't change test results.
    private static final String IMAGE_RELEASE = "2026.12.1";

    private static final String ENV_PREFIX = "e2e.env.";

    private static final Duration BOOT_TIMEOUT = Duration.ofMinutes(5);
    private static final Duration RCON_TIMEOUT = Duration.ofSeconds(15);
    private static final int STARTUP_ATTEMPTS = 5;

    /** Where a command is typed: Bukkit reports the two as different events. */
    enum CommandSource { CONSOLE, RCON }

    MinecraftServer(String modConfig) {
        super("itzg/minecraft-server:" + IMAGE_RELEASE + "-java" + property("javaVersion"));

        withEnv("EULA", "TRUE");
        for (String key : System.getProperties().stringPropertyNames()) {
            if (key.startsWith(ENV_PREFIX)) {
                withEnv(key.substring(ENV_PREFIX.length()), System.getProperty(key));
            }
        }
        withEnv("CREATE_CONSOLE_IN_PIPE", "TRUE");
        // Offline mode accepts made-up player names; online mode rejects them.
        withEnv("ONLINE_MODE", "FALSE");
        withEnv("MEMORY", "1G");
        withEnv("GENERATE_STRUCTURES", "FALSE");
        // Minecraft 1.21.2+ stops ticking while nobody is online, after 60 seconds by default.
        // Changes must still arrive then, or a newly whitelisted player could never join.
        withEnv("PAUSE_WHEN_EMPTY_SECONDS", "1");

        // The image copies /mods, /plugins and /config into the server directory on startup.
        withCopyFileToContainer(MountableFile.forHostPath(builtJar()), property("jarDir") + "/whitelistsync2.jar");
        withCopyToContainer(Transferable.of(modConfig), property("configDir") + "/whitelistsync2-common.toml");

        Path logFile = newLogFile();
        withLogConsumer(frame -> append(logFile, frame.getUtf8String()));

        // The sync thread starts after mod setup, which for plugins is before RCON is up.
        waitingFor(new WaitAllStrategy(WaitAllStrategy.Mode.WITH_INDIVIDUAL_TIMEOUTS_ONLY)
                .withStrategy(Wait.forLogMessage(".*Sync thread starting\\.\\.\\..*", 1).withStartupTimeout(BOOT_TIMEOUT))
                .withStrategy(Wait.forLogMessage(".*RCON running on.*", 1).withStartupTimeout(BOOT_TIMEOUT))
                .withStrategy(Wait.forSuccessfulCommand("rcon-cli list").withStartupTimeout(RCON_TIMEOUT)));
        // Minecraft 1.14 and 1.15 start the RCON thread before setting its "running" flag.
        // When the thread checks the flag first, it closes the RCON port for good even
        // though "RCON running" was logged. Only booting the server again helps.
        withStartupAttempts(STARTUP_ATTEMPTS);
    }

    void run(CommandSource source, String command) throws IOException, InterruptedException {
        if (source == CommandSource.RCON) {
            rcon(command);
        } else {
            // The console pipe belongs to the image's server user.
            check(command, execInContainerWithUser("1000", "mc-send-to-console", command));
        }
    }

    /** Runs a command over RCON and returns its reply. */
    String rcon(String command) throws IOException, InterruptedException {
        ExecResult result = execInContainer("rcon-cli", command);
        // Old servers sometimes drop a new RCON connection. The command was not sent
        // then, so it is safe to try again.
        for (int retry = 0; retry < 3 && result.getStderr().contains("Failed to connect to RCON"); retry++) {
            Thread.sleep(500);
            result = execInContainer("rcon-cli", command);
        }
        return check(command, result);
    }

    private static String check(String command, ExecResult result) {
        if (result.getExitCode() != 0) {
            throw new IllegalStateException("'" + command + "' failed: " + result);
        }
        return result.getStdout();
    }

    /** Reads one of the server's own list files, such as whitelist.json. */
    String listFile(String name) throws IOException, InterruptedException {
        // The server rewrites these files in place, so a read can catch one half-written.
        // They hold one JSON array: without its closing bracket, read again.
        String json = "";
        for (int attempt = 0; attempt < 20; attempt++) {
            json = check("read " + name, execInContainer("cat", "/data/" + name)).strip();
            if (json.endsWith("]")) {
                return json;
            }
            Thread.sleep(50);
        }
        throw new IllegalStateException(name + " is not a complete JSON array: " + json);
    }

    private static String property(String name) {
        String value = System.getProperty("e2e." + name);
        if (value == null) {
            throw new IllegalStateException("e2e." + name + " is not set, run the tests through Gradle with -Pe2e=<module>.");
        }
        return value;
    }

    private static Path builtJar() {
        Path jar = Path.of(property("jar"));
        if (!Files.isRegularFile(jar)) {
            throw new IllegalStateException(jar + " does not exist, build it first or add -Pmc=" + property("module") + ".");
        }
        return jar;
    }

    private static Path newLogFile() {
        Path file = Path.of(property("serverLog"));
        try {
            Files.createDirectories(file.getParent());
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return file;
    }

    private static void append(Path file, String text) {
        try {
            Files.writeString(file, text, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
