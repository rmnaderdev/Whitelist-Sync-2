package net.rmnad.e2e;

import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.Transferable;
import org.testcontainers.utility.MountableFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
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

    MinecraftServer(String modConfig) {
        super("itzg/minecraft-server:" + IMAGE_RELEASE + "-java" + property("javaVersion"));

        withEnv("EULA", "TRUE");
        withEnv("TYPE", "FABRIC");
        withEnv("VERSION", property("minecraftVersion"));
        withEnv("FABRIC_LOADER_VERSION", property("fabricLoaderVersion"));
        withEnv("MODRINTH_PROJECTS", "fabric-api:" + property("fabricApiVersion"));
        // Offline mode accepts made-up player names; online mode rejects them.
        withEnv("ONLINE_MODE", "FALSE");
        withEnv("MEMORY", "1G");
        withEnv("GENERATE_STRUCTURES", "FALSE");

        // The image copies /mods and /config into the server directory on startup.
        withCopyFileToContainer(MountableFile.forHostPath(builtJar()), "/mods/whitelistsync2.jar");
        withCopyToContainer(Transferable.of(modConfig), "/config/whitelistsync2-common.toml");

        Path logFile = newLogFile();
        withLogConsumer(frame -> append(logFile, frame.getUtf8String()));

        // Logged by the polling thread once the server is up and setup has finished.
        waitingFor(Wait.forLogMessage(".*Sync thread starting\\.\\.\\..*", 1)
                .withStartupTimeout(Duration.ofMinutes(5)));
    }

    /** Runs a command as the server and returns its reply. */
    String command(String... command) throws IOException, InterruptedException {
        String[] exec = new String[command.length + 1];
        exec[0] = "rcon-cli";
        System.arraycopy(command, 0, exec, 1, command.length);
        ExecResult result = execInContainer(exec);
        if (result.getExitCode() != 0) {
            throw new IllegalStateException("'" + String.join(" ", command) + "' failed: " + result);
        }
        return result.getStdout();
    }

    String whitelistJson() {
        return copyFileFromContainer("/data/whitelist.json",
                in -> new String(in.readAllBytes(), StandardCharsets.UTF_8));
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
            throw new IllegalStateException(jar + " does not exist, build it first or add -Pmc=" + property("target") + ".");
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
