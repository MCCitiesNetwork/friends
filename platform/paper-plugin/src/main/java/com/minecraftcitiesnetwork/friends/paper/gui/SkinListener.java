package com.minecraftcitiesnetwork.friends.paper.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

/** Keeps the skin of each player who leaves, so their head needs no lookup while they are away. */
public final class SkinListener implements Listener {

    private final Skins skins;

    public SkinListener(@NotNull Skins skins) {
        this.skins = skins;
    }

    @EventHandler
    public void onQuit(@NotNull PlayerQuitEvent event) {
        this.skins.remember(event.getPlayer().getPlayerProfile());
    }
}
