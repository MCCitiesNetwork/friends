package com.minecraftcitiesnetwork.friends.paper.message;

import com.minecraftcitiesnetwork.friends.paper.config.ConfigKeyGaps;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

/** The shipped messages.yml, for tests that check wording. */
public final class TestMessages {

    private TestMessages() {
    }

    public static @NotNull ConfigurationNode shippedNode() {
        try (InputStream in = TestMessages.class.getResourceAsStream("/messages.yml")) {
            if (in == null) {
                throw new IllegalStateException("messages.yml is not on the classpath");
            }
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return YamlConfigurationLoader.builder().source(() -> reader).build().load();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    public static @NotNull MessageContainer shipped() {
        MessageContainer messages = new MessageContainer();
        messages.load(shippedNode());
        return messages;
    }

    /** Every leaf key in the shipped file, dotted, without {@code prefix}. A list is one leaf. */
    public static @NotNull List<String> shippedKeys() {
        // Every leaf of the shipped file is missing from an empty one.
        List<String> keys = new ArrayList<>(ConfigKeyGaps.missingKeys(shippedNode(), BasicConfigurationNode.root()));
        keys.remove("prefix");
        return keys;
    }
}
