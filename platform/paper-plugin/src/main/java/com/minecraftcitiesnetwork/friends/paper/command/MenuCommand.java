package com.minecraftcitiesnetwork.friends.paper.command;

import com.minecraftcitiesnetwork.friends.paper.gui.Menus;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.jetbrains.annotations.NotNull;

/** {@code /f}: opens the friends menus. */
@SuppressWarnings("UnstableApiUsage")
public final class MenuCommand {

    public static final String DESCRIPTION = "Open the friends menu";
    public static final String PERMISSION = "friends.command.menu";

    private MenuCommand() {
    }

    public static @NotNull LiteralCommandNode<CommandSourceStack> create(@NotNull Menus menus,
                                                                        @NotNull FriendReplies replies) {
        return Commands.literal("f")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .executes(context -> Senders.asPlayer(context.getSource(), replies, player -> menus.openMain(player, 1)))
                .then(Commands.literal("requests").executes(context -> Senders.asPlayer(context.getSource(), replies,
                        player -> menus.openRequests(player, 1))))
                .then(Commands.literal("settings").executes(context -> Senders.asPlayer(context.getSource(), replies,
                        menus::openSettings)))
                .build();
    }
}
