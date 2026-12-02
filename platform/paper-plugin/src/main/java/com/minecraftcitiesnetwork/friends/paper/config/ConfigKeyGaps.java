package com.minecraftcitiesnetwork.friends.paper.config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.configurate.ConfigurationNode;

/** Finds keys an upgrade added to a bundled file that the operator's copy lacks. */
public final class ConfigKeyGaps {

    private ConfigKeyGaps() {
    }

    /** The dotted leaf paths present in {@code bundled} and absent from {@code operator}, sorted. A list is one leaf. */
    public static @NotNull List<String> missingKeys(@NotNull ConfigurationNode bundled,
                                                    @NotNull ConfigurationNode operator) {
        List<String> missing = new ArrayList<>();
        collect(bundled, operator, missing);
        missing.sort(null);
        return missing;
    }

    private static void collect(@NotNull ConfigurationNode bundled, @NotNull ConfigurationNode operator,
                                @NotNull List<String> missing) {
        if (!bundled.isMap()) {
            if (operator.virtual()) {
                missing.add(Arrays.stream(bundled.path().array()).map(String::valueOf)
                        .collect(Collectors.joining(".")));
            }
            return;
        }
        for (ConfigurationNode child : bundled.childrenMap().values()) {
            collect(child, operator.node(child.key()), missing);
        }
    }
}
