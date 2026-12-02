package com.minecraftcitiesnetwork.friends.paper.gui;

import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.util.Arrays;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

/** Item names and lore for the menus, from {@code messages.yml}, without the italics item text has by default. */
public final class ItemText {

    private final MessageContainer messages;

    public ItemText(@NotNull MessageContainer messages) {
        this.messages = messages;
    }

    public @NotNull Component name(@NotNull String key, @NotNull TagResolver... resolvers) {
        return this.messages.messageFor(key, resolvers).decorationIfAbsent(TextDecoration.ITALIC,
                TextDecoration.State.FALSE);
    }

    /**
     * One component per lore line. Lore needs separate lines and the container renders a list as
     * one multi-line component, so the file's template is rendered line by line. Only the template
     * is parsed: runtime values still enter only through {@code resolvers}, as plain text.
     */
    public @NotNull List<Component> lore(@NotNull String key, @NotNull TagResolver... resolvers) {
        TagResolver all = TagResolver.resolver(resolvers);
        return Arrays.stream(this.messages.miniMessageFormattedFor(key).split("\n", -1))
                .map(line -> MiniMessage.miniMessage().deserialize(line, all)
                        .decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE))
                .toList();
    }
}
