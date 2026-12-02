package com.minecraftcitiesnetwork.friends.paper.gui;

import com.nexomc.nexo.api.events.resourcepack.NexoPrePackGenerateEvent;
import java.io.File;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;

/**
 * Adds the GUI resource pack to the pack Nexo generates. The only class that names Nexo's types:
 * it is registered only when Nexo is enabled, so Nexo's classes are never loaded without it.
 */
public final class NexoPackHook implements Listener {

    private final File packFolder;

    public NexoPackHook(@NotNull File packFolder) {
        this.packFolder = packFolder;
    }

    @EventHandler
    public void onPrePackGenerate(@NotNull NexoPrePackGenerateEvent event) {
        event.addResourcePack(this.packFolder);
    }
}
