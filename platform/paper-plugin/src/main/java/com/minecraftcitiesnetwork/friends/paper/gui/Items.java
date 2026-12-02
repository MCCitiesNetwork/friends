package com.minecraftcitiesnetwork.friends.paper.gui;

import com.destroystokyo.paper.profile.PlayerProfile;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Builds the menu items: a material for clients without the pack, and the pack's model for those with it. */
public final class Items {

    /** Must match the pack's assets folder, pack/assets/friends. */
    static final String NAMESPACE = "friends";

    public static final String EMPTY = "empty";
    public static final String ARROW_LEFT = "arrow_left";
    public static final String ARROW_RIGHT = "arrow_right";
    public static final String SETTINGS = "settings";
    public static final String SORT = "sort";
    public static final String LIKE = "like";
    public static final String NOTIFY = "notify";
    public static final String NO_NOTIFY = "no_notify";
    public static final String CANCEL = "cancel";
    public static final String ACCEPT = "accept";
    public static final String DENY = "deny";
    public static final String SEND = "send";
    public static final String TOGGLE_ON = "toggle_on";
    public static final String TOGGLE_OFF = "toggle_off";
    public static final String BIG_HEAD = "big_head";
    public static final String LITTLE_HEAD = "little_head";

    private final Server server;
    private final Skins skins;

    public Items(@NotNull Server server, @NotNull Skins skins) {
        this.server = server;
        this.skins = skins;
    }

    /** A button drawn with one of the pack's models. */
    public @NotNull ItemStack button(@NotNull Material material, @NotNull String model, @NotNull Component name,
                                     @NotNull List<Component> lore) {
        ItemStack item = button(material, name, lore);
        item.setData(DataComponentTypes.ITEM_MODEL, model(model));
        return item;
    }

    /** A button that keeps the material's own look. */
    public @NotNull ItemStack button(@NotNull Material material, @NotNull Component name,
                                     @NotNull List<Component> lore) {
        ItemStack item = ItemStack.of(material);
        describe(item, name, lore);
        return item;
    }

    /**
     * A player's head: an online player's live skin, or one {@link Skins} already knows. Without
     * either it carries only the UUID, and shows the default skin until {@link #reskin} finds one.
     */
    public @NotNull ItemStack head(@NotNull UUID player, @NotNull String model, @NotNull Component name,
                                   @NotNull List<Component> lore) {
        ItemStack item = ItemStack.of(Material.PLAYER_HEAD);
        describe(item, name, lore);
        item.setData(DataComponentTypes.ITEM_MODEL, model(model));
        item.setData(DataComponentTypes.PROFILE, skinOf(player).map(ResolvableProfile::resolvableProfile)
                .orElseGet(() -> ResolvableProfile.resolvableProfile().uuid(player).build()));
        return item;
    }

    /** The players whose heads in the inventory show no skin yet. */
    public @NotNull Set<UUID> missingSkins(@NotNull Inventory inventory) {
        return Arrays.stream(inventory.getContents())
                .map(Items::unskinned)
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
    }

    /** Gives the heads in the inventory the skins {@link Skins} has found since they were drawn. */
    public void reskin(@NotNull Inventory inventory) {
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack item = inventory.getItem(slot);
            int at = slot;
            unskinned(item).flatMap(this.skins::known).ifPresent(skin -> {
                item.setData(DataComponentTypes.PROFILE, ResolvableProfile.resolvableProfile(skin));
                inventory.setItem(at, item);
            });
        }
    }

    /** The UUID a head without a skin carries; empty for anything else, including an empty slot. */
    private static @NotNull Optional<UUID> unskinned(@Nullable ItemStack item) {
        return Optional.ofNullable(item)
                .map(stack -> stack.getData(DataComponentTypes.PROFILE))
                .filter(profile -> profile.properties().isEmpty())
                .map(ResolvableProfile::uuid);
    }

    private @NotNull Optional<PlayerProfile> skinOf(@NotNull UUID player) {
        Player online = this.server.getPlayer(player);
        if (online != null) {
            PlayerProfile live = online.getPlayerProfile();
            if (live.hasTextures()) {
                return Optional.of(live);
            }
        }
        return this.skins.known(player);
    }

    /** The key of one of the pack's item models. */
    private static @NotNull NamespacedKey model(@NotNull String name) {
        return new NamespacedKey(NAMESPACE, name);
    }

    /** A copy drawn with the pack's empty model: invisible, but it keeps its name and lore. */
    static @NotNull ItemStack invisible(@NotNull ItemStack item) {
        ItemStack copy = item.clone();
        copy.setData(DataComponentTypes.ITEM_MODEL, model(EMPTY));
        return copy;
    }

    /**
     * Written as data components, not through {@code editMeta}: rebuilding the meta would also
     * rewrite a head's profile.
     */
    private static void describe(@NotNull ItemStack item, @NotNull Component name, @NotNull List<Component> lore) {
        item.setData(DataComponentTypes.CUSTOM_NAME, name);
        item.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
    }
}
