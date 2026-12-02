package com.minecraftcitiesnetwork.friends.paper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class PluginDescriptorTest {

    private static String descriptor() throws IOException {
        try (InputStream stream = FriendsPlugin.class.getResourceAsStream("/paper-plugin.yml")) {
            Assertions.assertNotNull(stream, "paper-plugin.yml is not on the classpath");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void theDescriptorNamesTheMainClassAndHasItsVersionExpanded() throws IOException {
        String descriptor = descriptor();
        Assertions.assertTrue(descriptor.contains("main: " + FriendsPlugin.class.getName()));
        Assertions.assertFalse(descriptor.contains("${"), "the version placeholder was not expanded");
    }

    @Test
    void namebookIsAnOptionalDependencyLoadedFirst() throws IOException {
        String descriptor = descriptor();
        Assertions.assertTrue(descriptor.contains("Namebook:"));
        Assertions.assertTrue(descriptor.contains("load: BEFORE"));
        Assertions.assertTrue(descriptor.contains("required: false"));
        Assertions.assertTrue(descriptor.contains("join-classpath: true"));
    }
}
