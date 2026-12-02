package com.minecraftcitiesnetwork.friends.paper.config;

import com.minecraftcitiesnetwork.friends.core.settings.CoreSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DatabaseSettings;
import com.minecraftcitiesnetwork.friends.core.settings.DefaultPlayerSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BundledConfigTest {

    @TempDir
    Path dataFolder;

    private ConfigFiles files() {
        return new ConfigFiles(this.dataFolder, BundledConfigTest.class.getClassLoader(), Logger.getLogger("test"));
    }

    @Test
    void theBundledConfigParses() throws IOException {
        Assertions.assertEquals(new CoreSettings(new DefaultPlayerSettings(true, true, true), 64),
                files().load("config.yml", CoreSettings.class));
    }

    @Test
    void theBundledConfigHasTheChatSettings() throws IOException {
        Assertions.assertEquals(new ChatSettings(new ChatSettings.JoinMessages(1, 1), new ChatSettings.Pagination(8, 8)),
                files().load("config.yml", ChatSettings.class));
    }

    @Test
    void aPageSizeOfZeroMeansTheDefault() {
        Assertions.assertEquals(8, new ChatSettings.Pagination(0, -3).friendsPerPage());
        Assertions.assertEquals(8, new ChatSettings.Pagination(0, -3).requestsPerPage());
    }

    @Test
    void theBundledDatabaseFileParses() throws IOException {
        Assertions.assertEquals(new DatabaseSettings("mariadb://localhost:3306/friends", "friends", ""),
                files().load("database.yml", DatabaseSettings.class));
    }

    @Test
    void anOperatorsFileIsReadAndNeverRewritten() throws IOException {
        String operator = "default-settings:\n  allow-requests: false\n  notify-on-join: true\n"
                + "  show-last-seen: true\nstatus-max-length: 10\n";
        Files.writeString(this.dataFolder.resolve("config.yml"), operator);
        Assertions.assertEquals(10, files().load("config.yml", CoreSettings.class).statusMaxLength());
        Assertions.assertEquals(operator, Files.readString(this.dataFolder.resolve("config.yml")));
        Assertions.assertTrue(Files.exists(this.dataFolder.resolve("defaults").resolve("config.yml")));
    }
}
