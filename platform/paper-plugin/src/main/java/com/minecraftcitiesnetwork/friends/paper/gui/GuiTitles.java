package com.minecraftcitiesnetwork.friends.paper.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.jetbrains.annotations.NotNull;

/**
 * Menu titles: each is a glyph from the resource pack's {@code minecraft:default} font that draws
 * the whole menu background (assets/minecraft/font/default.json). They must match that file.
 */
public final class GuiTitles {

    /** A space glyph with an advance of -18, moving the background onto the inventory frame. */
    private static final String SHIFT = "";

    public static final Component MAIN = title("");
    public static final Component REQUESTS = title("");
    public static final Component SETTINGS = title("");
    public static final Component SETTINGS_2 = title("");
    public static final Component PROFILE = title("");

    private GuiTitles() {
    }

    // White, so the bitmap shows in its own colours.
    private static @NotNull Component title(@NotNull String glyph) {
        return Component.text(SHIFT + glyph, NamedTextColor.WHITE);
    }
}
