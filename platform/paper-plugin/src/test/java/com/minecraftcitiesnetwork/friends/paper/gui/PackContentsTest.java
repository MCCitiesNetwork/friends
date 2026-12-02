package com.minecraftcitiesnetwork.friends.paper.gui;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** The bundled pack against the code that names its models, and against itself. */
class PackContentsTest {

    /** A quoted resource location, such as "friends:item/accept". */
    private static final Pattern LOCATION = Pattern.compile("\"([a-z0-9_.-]+):([a-z0-9_./-]+)\"");

    private static @NotNull Path pack() throws URISyntaxException {
        return Path.of(Objects.requireNonNull(PackContentsTest.class.getResource("/pack")).toURI());
    }

    private static @NotNull Path itemDefinitions() throws URISyntaxException {
        return pack().resolve("assets").resolve(Items.NAMESPACE).resolve("items");
    }

    @Test
    void everyModelItemsNamesHasAnItemDefinitionInTheNamespace() throws Exception {
        Path items = itemDefinitions();
        List<String> missing = new ArrayList<>();
        for (Field field : Items.class.getFields()) {
            if (Modifier.isStatic(field.getModifiers()) && field.getType() == String.class) {
                String model = (String) field.get(null);
                if (Files.notExists(items.resolve(model + ".json"))) {
                    missing.add(model);
                }
            }
        }
        Assertions.assertEquals(List.of(), missing);
    }

    @Test
    void everyLocationInThePackIsInTheNamespaceAndPointsAtAFile() throws Exception {
        Path assets = pack().resolve("assets");
        List<String> broken = new ArrayList<>();
        try (Stream<Path> files = Files.walk(assets)) {
            for (Path json : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                Matcher matcher = LOCATION.matcher(Files.readString(json));
                while (matcher.find()) {
                    String namespace = matcher.group(1);
                    String path = matcher.group(2);
                    if (namespace.equals("minecraft")) {
                        continue;
                    }
                    if (!namespace.equals(Items.NAMESPACE) || !resolves(assets.resolve(namespace), path)) {
                        broken.add(assets.relativize(json) + ": " + matcher.group(0));
                    }
                }
            }
        }
        Assertions.assertEquals(List.of(), broken);
    }

    @Test
    void playerHeadsDrawTheSkinFromTheItemsProfile() throws Exception {
        Path items = itemDefinitions();
        // minecraft:head draws a fixed texture for its kind, so a player kind is always the default skin.
        for (String model : List.of(Items.BIG_HEAD, Items.LITTLE_HEAD)) {
            String definition = Files.readString(items.resolve(model + ".json"));
            Assertions.assertTrue(definition.contains("\"minecraft:player_head\""), model);
        }
    }

    /** A model, or a texture: font bitmaps name the file with its extension, models without. */
    private static boolean resolves(@NotNull Path namespace, @NotNull String path) {
        return Files.exists(namespace.resolve("models").resolve(path + ".json"))
                || Files.exists(namespace.resolve("textures").resolve(path))
                || Files.exists(namespace.resolve("textures").resolve(path + ".png"));
    }
}
