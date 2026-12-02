package com.minecraftcitiesnetwork.friends.paper.config;

import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.NodeStyle;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

/**
 * Loads the plugin's YAML files into their records. The operator's file is copied from the jar
 * only when it is absent and never written again: re-saving through Configurate would strip their
 * comments. A reference copy of the bundled file is rewritten to {@code defaults/} on every load,
 * so an operator can diff it against theirs after an upgrade.
 */
public final class ConfigFiles {

    private final Path dataFolder;
    private final ClassLoader resources;
    private final Logger logger;

    public ConfigFiles(@NotNull Path dataFolder, @NotNull ClassLoader resources, @NotNull Logger logger) {
        this.dataFolder = dataFolder;
        this.resources = resources;
        this.logger = logger;
    }

    /** Loads {@code fileName}, for example {@code config.yml}, into {@code type}. */
    public <T> @NotNull T load(@NotNull String fileName, @NotNull Class<T> type) throws IOException {
        return read(node(fileName), type, fileName);
    }

    /** The operator's file as a node, for reading one file into several records. */
    public @NotNull ConfigurationNode node(@NotNull String fileName) throws IOException {
        return loadOperatorFile(fileName);
    }

    /** Reads a node from {@link #node(String)} into {@code type}. */
    public static <T> @NotNull T read(@NotNull ConfigurationNode node, @NotNull Class<T> type,
                                      @NotNull String fileName) throws IOException {
        T value = node.get(type);
        if (value == null) {
            throw new IOException(fileName + " is empty");
        }
        return value;
    }

    /**
     * Loads {@code messages.yml} into {@code messages}. The bundled file fills, in memory only, the
     * keys the operator's file lacks: their wording wins, and a message added in an upgrade still
     * resolves. Nothing is saved back.
     */
    public void loadMessages(@NotNull MessageContainer messages) throws IOException {
        messages.load(messagesNode());
    }

    /** The operator's {@code messages.yml} with the bundled file merged under it, ready to load. */
    public @NotNull ConfigurationNode messagesNode() throws IOException {
        Pair files = loadPair("messages.yml");
        // The receiver keeps its own values: the operator's node must be the one merged into.
        files.operator().mergeFrom(files.bundled());
        return files.operator();
    }

    private @NotNull ConfigurationNode loadOperatorFile(@NotNull String fileName) throws IOException {
        Pair files = loadPair(fileName);
        ConfigurationNode operator = files.operator();
        List<String> missing = ConfigKeyGaps.missingKeys(files.bundled(), operator);
        if (!missing.isEmpty()) {
            this.logger.warning(fileName + " is missing keys added in this version: " + missing
                    + ". See defaults/" + fileName + ".");
        }
        return operator;
    }

    /** The operator's file and the bundled one, read after the bundled copies are written. */
    private record Pair(@NotNull ConfigurationNode operator, @NotNull ConfigurationNode bundled) {
    }

    private @NotNull Pair loadPair(@NotNull String fileName) throws IOException {
        writeBundledCopies(fileName);
        return new Pair(yamlLoader().path(this.dataFolder.resolve(fileName)).build().load(),
                yamlLoader().path(referencePath(fileName)).build().load());
    }

    /** Rewrites defaults/<fileName> from the jar, and copies it to the live file only when that is absent. */
    private void writeBundledCopies(@NotNull String fileName) throws IOException {
        Path live = this.dataFolder.resolve(fileName);
        Path reference = referencePath(fileName);
        Files.createDirectories(reference.getParent());
        try (InputStream bundled = this.resources.getResourceAsStream(fileName)) {
            if (bundled == null) {
                throw new IOException("No bundled " + fileName + " in the jar");
            }
            byte[] bytes = bundled.readAllBytes();
            Files.write(reference, bytes);
            if (Files.notExists(live)) {
                Files.write(live, bytes);
            }
        }
    }

    private @NotNull Path referencePath(@NotNull String fileName) {
        return this.dataFolder.resolve("defaults").resolve(fileName);
    }

    private static @NotNull YamlConfigurationLoader.Builder yamlLoader() {
        return YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK);
    }
}
