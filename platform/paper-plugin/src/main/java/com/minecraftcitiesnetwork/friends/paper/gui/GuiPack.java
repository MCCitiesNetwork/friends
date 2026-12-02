package com.minecraftcitiesnetwork.friends.paper.gui;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;

/**
 * Copies the GUI resource pack out of the plugin jar. The pack belongs to the plugin, not the
 * operator, so the folder is replaced on every start to match the jar.
 */
public final class GuiPack {

    private static final String JAR_FOLDER = "pack/";

    private final Path packFolder;
    private final Logger logger;

    public GuiPack(@NotNull Path packFolder, @NotNull Logger logger) {
        this.packFolder = packFolder.toAbsolutePath().normalize();
        this.logger = logger;
    }

    public @NotNull Path packFolder() {
        return this.packFolder;
    }

    /** Replaces the pack folder with the jar's {@code pack/} folder. A failure is logged, not thrown. */
    public void extract(@NotNull Path pluginJar) {
        try {
            deleteFolder(this.packFolder);
            try (JarFile jar = new JarFile(pluginJar.toFile())) {
                Enumeration<JarEntry> entries = jar.entries();
                while (entries.hasMoreElements()) {
                    JarEntry entry = entries.nextElement();
                    if (entry.isDirectory() || !entry.getName().startsWith(JAR_FOLDER)) {
                        continue;
                    }
                    Path target = this.packFolder.resolve(entry.getName().substring(JAR_FOLDER.length())).normalize();
                    // A crafted "../" entry must not write outside the folder.
                    if (!target.startsWith(this.packFolder)) {
                        continue;
                    }
                    Files.createDirectories(target.getParent());
                    try (InputStream in = jar.getInputStream(entry)) {
                        Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                    }
                }
            }
        } catch (IOException ex) {
            this.logger.log(Level.SEVERE, "Could not write the GUI resource pack to " + this.packFolder, ex);
        }
    }

    private static void deleteFolder(@NotNull Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return;
        }
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(folder)) {
            paths = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path path : paths) {
            Files.delete(path);
        }
    }
}
