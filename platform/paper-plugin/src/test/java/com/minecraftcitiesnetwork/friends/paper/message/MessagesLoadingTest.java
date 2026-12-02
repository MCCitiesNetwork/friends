package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.friends.paper.config.ConfigFiles;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MessagesLoadingTest {

    @TempDir
    Path dataFolder;

    @Test
    void theOperatorsWordingWinsAndMissingKeysComeFromTheJar() throws IOException {
        String operator = "common:\n  error: 'Oops.'\n";
        Files.writeString(this.dataFolder.resolve("messages.yml"), operator);
        MessageContainer messages = new MessageContainer();

        new ConfigFiles(this.dataFolder, getClass().getClassLoader(), Logger.getLogger("test")).loadMessages(messages);

        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();
        Assertions.assertEquals("Oops.", plain.serialize(messages.messageFor(MessageKeys.COMMON_ERROR)));
        Assertions.assertEquals("Friends » Only players can use this.",
                plain.serialize(messages.messageFor(MessageKeys.COMMON_PLAYERS_ONLY)));
        Assertions.assertEquals(operator, Files.readString(this.dataFolder.resolve("messages.yml")));
    }
}
