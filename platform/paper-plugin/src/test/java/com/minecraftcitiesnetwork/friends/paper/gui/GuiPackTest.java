package com.minecraftcitiesnetwork.friends.paper.gui;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.logging.Logger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GuiPackTest {

    @TempDir
    Path temp;

    private Path jar(Map<String, String> entries) throws IOException {
        Path jar = this.temp.resolve("plugin.jar");
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream jarOut = new JarOutputStream(out)) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                jarOut.putNextEntry(new JarEntry(entry.getKey()));
                jarOut.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                jarOut.closeEntry();
            }
        }
        return jar;
    }

    @Test
    void thePackFolderIsCopiedOutAndNothingElse() throws IOException {
        Path packFolder = this.temp.resolve("data").resolve("pack");
        Path jar = jar(Map.of("pack/pack.mcmeta", "{}", "pack/assets/friends/items/empty.json", "{\"a\":1}",
                "config.yml", "x: 1"));

        new GuiPack(packFolder, Logger.getLogger("test")).extract(jar);

        Assertions.assertEquals("{}", Files.readString(packFolder.resolve("pack.mcmeta")));
        Assertions.assertEquals("{\"a\":1}", Files.readString(packFolder.resolve("assets/friends/items/empty.json")));
        Assertions.assertFalse(Files.exists(packFolder.resolve("config.yml")));
    }

    @Test
    void aFileNoLongerInTheJarIsRemoved() throws IOException {
        Path packFolder = this.temp.resolve("pack");
        Files.createDirectories(packFolder);
        Files.writeString(packFolder.resolve("stale.json"), "old");

        new GuiPack(packFolder, Logger.getLogger("test")).extract(jar(Map.of("pack/pack.mcmeta", "{}")));

        Assertions.assertFalse(Files.exists(packFolder.resolve("stale.json")));
        Assertions.assertTrue(Files.exists(packFolder.resolve("pack.mcmeta")));
    }

    @Test
    void anEntryThatWouldLeaveTheFolderIsSkipped() throws IOException {
        Path packFolder = this.temp.resolve("data").resolve("pack");

        new GuiPack(packFolder, Logger.getLogger("test")).extract(jar(Map.of("pack/../escaped.txt", "x",
                "pack/pack.mcmeta", "{}")));

        Assertions.assertFalse(Files.exists(this.temp.resolve("data").resolve("escaped.txt")));
        Assertions.assertTrue(Files.exists(packFolder.resolve("pack.mcmeta")));
    }
}
