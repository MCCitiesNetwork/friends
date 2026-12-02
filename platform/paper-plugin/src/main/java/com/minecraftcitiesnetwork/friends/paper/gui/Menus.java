package com.minecraftcitiesnetwork.friends.paper.gui;

import com.minecraftcitiesnetwork.friends.api.Friend;
import com.minecraftcitiesnetwork.friends.api.FriendProfile;
import com.minecraftcitiesnetwork.friends.api.FriendRequest;
import com.minecraftcitiesnetwork.friends.api.Setting;
import com.minecraftcitiesnetwork.friends.paper.action.FriendActions;
import com.minecraftcitiesnetwork.friends.paper.friend.FriendSort;
import com.minecraftcitiesnetwork.friends.paper.friend.Paging;
import com.minecraftcitiesnetwork.friends.paper.message.FriendReplies;
import com.minecraftcitiesnetwork.friends.paper.message.MessageKeys;
import com.minecraftcitiesnetwork.pluginInfrastructure.configurate.MessageContainer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Builds and opens the {@code /f} menus. Every {@code open} method may be called from any thread:
 * it reads the profiles it needs, then builds and opens the menu on the main thread.
 */
public final class Menus {

    private static final int REQUEST_ACCEPT_OFFSET = 1;
    private static final int REQUEST_DENY_OFFSET = 4;
    private static final int REQUEST_BUTTON_EXTRA = 2;

    /** The order a player chose for the main menu, kept until they leave. */
    private record SortChoice(@NotNull FriendSort sort, boolean reversed) {
    }

    private final Server server;
    private final FriendActions actions;
    private final FriendReplies replies;
    private final MessageContainer messages;
    private final ItemText text;
    private final Items items;
    private final Skins skins;
    private final Executor mainThread;
    private final Map<UUID, SortChoice> sorts = new ConcurrentHashMap<>();

    public Menus(@NotNull Server server, @NotNull FriendActions actions, @NotNull FriendReplies replies,
                 @NotNull MessageContainer messages, @NotNull Skins skins, @NotNull Executor mainThread) {
        this.server = server;
        this.actions = actions;
        this.replies = replies;
        this.messages = messages;
        this.text = new ItemText(messages);
        this.skins = skins;
        this.items = new Items(server, skins);
        this.mainThread = mainThread;
    }

    /** Drops what was remembered about a player who left. */
    void forget(@NotNull UUID player) {
        this.sorts.remove(player);
    }

    public void openMain(@NotNull Player player, int page) {
        withOwnProfile(player, profile -> show(player, mainMenu(player, profile, page)));
    }

    public void openRequests(@NotNull Player player, int page) {
        withOwnProfile(player, profile -> show(player, requestsMenu(player, profile, page)));
    }

    public void openSettings(@NotNull Player player) {
        withOwnProfile(player, profile -> show(player, settingsMenu(player, profile)));
    }

    public void openSettings2(@NotNull Player player) {
        withOwnProfile(player, profile -> show(player, settings2Menu(player, profile)));
    }

    /** The menu for one other player: what can be done depends on how the two are related. */
    public void openProfile(@NotNull Player player, @NotNull UUID target) {
        this.actions.profileOf(target).thenAcceptAsync(other -> other.ifPresent(found ->
                withOwnProfile(player, own -> show(player, profileMenu(player, own, found)))), this.mainThread);
    }

    private void withOwnProfile(@NotNull Player player, @NotNull Consumer<FriendProfile> build) {
        this.actions.withProfile(player, build);
    }

    /**
     * Opens the menu, then looks up the skins its heads lack and puts each on as it arrives, so one
     * slow lookup does not hold back the rest. A menu nobody has open any more is left alone.
     */
    private void show(@NotNull Player player, @NotNull Menu menu) {
        if (!player.isOnline()) {
            return;
        }
        Inventory inventory = menu.getInventory();
        player.openInventory(inventory);
        for (UUID missing : this.items.missingSkins(inventory)) {
            this.skins.fetch(missing).thenRunAsync(() -> {
                if (!inventory.getViewers().isEmpty()) {
                    this.items.reskin(inventory);
                }
            }, this.mainThread);
        }
    }

    // ----- main menu ---------------------------------------------------------------------------

    private @NotNull Menu mainMenu(@NotNull Player player, @NotNull FriendProfile profile, int requestedPage) {
        Menu menu = new Menu(this.server, GuiTitles.MAIN);

        menu.setBigHead(MenuLayout.HEAD, this.items.head(player.getUniqueId(), Items.BIG_HEAD,
                this.text.name(MessageKeys.GUI_MAIN_OWN_INFO, MessageContainer.value("player", player.getName())),
                this.text.lore(MessageKeys.GUI_MAIN_OWN_INFO_LORE,
                        MessageContainer.markup("time", this.replies.since(profile.lastSeen())),
                        status(profile.status()))));
        menu.set(MenuLayout.MAIN_SETTINGS, this.items.button(Material.REDSTONE, Items.SETTINGS,
                this.text.name(MessageKeys.GUI_MAIN_SETTINGS), List.of()), click -> openSettings(player));
        int requests = profile.incomingRequests().size();
        menu.set(MenuLayout.MAIN_REQUESTS, this.items.button(Material.WRITABLE_BOOK,
                requests > 0 ? Items.NOTIFY : Items.NO_NOTIFY, this.text.name(MessageKeys.GUI_MAIN_REQUESTS),
                this.text.lore(MessageKeys.GUI_MAIN_REQUESTS_LORE,
                        MessageContainer.value("count", String.valueOf(requests)))), click -> openRequests(player, 1));

        SortChoice choice = this.sorts.getOrDefault(player.getUniqueId(), new SortChoice(FriendSort.FAVOURITES, false));
        menu.set(MenuLayout.MAIN_SORT, this.items.button(Material.HOPPER, Items.SORT,
                this.text.name(MessageKeys.GUI_MAIN_SORT), this.text.lore(MessageKeys.GUI_MAIN_SORT_LORE,
                        MessageContainer.markup("order", this.messages.messageFor(sortKey(choice.sort()))))),
                click -> {
                    SortChoice next = click.isRightClick()
                            ? new SortChoice(choice.sort(), !choice.reversed())
                            : new SortChoice(choice.sort().next(), choice.reversed());
                    this.sorts.put(player.getUniqueId(), next);
                    openMain(player, 1);
                });

        Set<UUID> online = this.actions.onlineFriends(profile);
        List<Friend> friends = new ArrayList<>(profile.friends());
        friends.sort(choice.sort().comparator(online::contains, choice.reversed()));
        List<Integer> slots = MenuLayout.FRIEND_SLOTS;
        int pages = Paging.pages(friends.size(), slots.size());
        int page = Paging.clamp(requestedPage, pages);
        List<Friend> shown = Paging.slice(friends, page, slots.size());
        for (int i = 0; i < shown.size(); i++) {
            Friend friend = shown.get(i);
            menu.set(slots.get(i), friendItem(friend, online.contains(friend.uuid())),
                    click -> openProfile(player, friend.uuid()));
        }
        arrows(menu, MenuLayout.MAIN_PREVIOUS, MenuLayout.MAIN_NEXT, page, pages, to -> openMain(player, to));
        return menu;
    }

    private @NotNull ItemStack friendItem(@NotNull Friend friend, boolean online) {
        TagResolver[] values = {
                MessageContainer.markup("favourite", friend.favourite()
                        ? this.messages.messageFor(MessageKeys.GUI_FAVOURITE_MARKER) : Component.empty()),
                this.replies.name("player", friend.name()),
                MessageContainer.markup("time", this.replies.since(friend.lastSeen())),
                status(friend.status()),
                MessageContainer.markup("since", this.replies.since(friend.since()))
        };
        Component name = this.text.name(online ? MessageKeys.GUI_MAIN_FRIEND_ONLINE : MessageKeys.GUI_MAIN_FRIEND_OFFLINE,
                values);
        List<Component> lore = this.text.lore(online ? MessageKeys.GUI_MAIN_FRIEND_ONLINE_LORE
                : MessageKeys.GUI_MAIN_FRIEND_OFFLINE_LORE, values);
        return this.items.head(friend.uuid(), Items.LITTLE_HEAD, name, lore);
    }

    private static @NotNull String sortKey(@NotNull FriendSort sort) {
        return switch (sort) {
            case FAVOURITES -> MessageKeys.GUI_SORT_FAVOURITES;
            case ALPHABETICAL -> MessageKeys.GUI_SORT_ALPHABETICAL;
            case LAST_SEEN -> MessageKeys.GUI_SORT_LAST_SEEN;
            case FRIENDS_SINCE -> MessageKeys.GUI_SORT_FRIENDS_SINCE;
        };
    }

    // ----- requests menu -----------------------------------------------------------------------

    private @NotNull Menu requestsMenu(@NotNull Player player, @NotNull FriendProfile profile, int requestedPage) {
        Menu menu = new Menu(this.server, GuiTitles.REQUESTS);
        backButton(menu, player);

        List<FriendRequest> requests = profile.incomingRequests();
        List<Integer> rows = MenuLayout.REQUEST_ROWS;
        int pages = Paging.pages(requests.size(), rows.size());
        int page = Paging.clamp(requestedPage, pages);
        List<FriendRequest> shown = Paging.slice(requests, page, rows.size());
        for (int i = 0; i < shown.size(); i++) {
            FriendRequest request = shown.get(i);
            int row = rows.get(i);
            String name = request.senderName();
            TagResolver[] values = {this.replies.name("player", name),
                    MessageContainer.markup("time", this.replies.since(request.sentAt()))};
            menu.set(row, this.items.head(request.sender(), Items.LITTLE_HEAD,
                            this.text.name(MessageKeys.GUI_REQUESTS_HEAD, values),
                            this.text.lore(MessageKeys.GUI_REQUESTS_HEAD_LORE, values)),
                    click -> openProfile(player, request.sender()));
            menu.setWideTask(row + REQUEST_ACCEPT_OFFSET, REQUEST_BUTTON_EXTRA, this.items.button(Material.LIME_DYE,
                            Items.ACCEPT, this.text.name(MessageKeys.GUI_REQUESTS_ACCEPT, values), List.of()),
                    () -> this.actions.accept(player, request.sender(), name), player::closeInventory);
            menu.setWideTask(row + REQUEST_DENY_OFFSET, REQUEST_BUTTON_EXTRA, this.items.button(Material.RED_DYE,
                            Items.DENY, this.text.name(MessageKeys.GUI_REQUESTS_DENY, values), List.of()),
                    () -> this.actions.deny(player, request.sender(), name), player::closeInventory);
        }

        arrows(menu, MenuLayout.REQUESTS_PREVIOUS, MenuLayout.REQUESTS_NEXT, page, pages, to -> openRequests(player, to));
        return menu;
    }

    // ----- settings menus ----------------------------------------------------------------------

    private @NotNull Menu settingsMenu(@NotNull Player player, @NotNull FriendProfile profile) {
        Menu menu = new Menu(this.server, GuiTitles.SETTINGS);
        backButton(menu, player);
        boolean requests = profile.settings().allowRequests();
        menu.setTask(MenuLayout.SETTINGS_REQUESTS, toggleItem(requests, MessageKeys.GUI_SETTINGS_REQUESTS_ON,
                        MessageKeys.GUI_SETTINGS_REQUESTS_ON_LORE, MessageKeys.GUI_SETTINGS_REQUESTS_OFF,
                        MessageKeys.GUI_SETTINGS_REQUESTS_OFF_LORE),
                () -> this.actions.toggle(player, Setting.ALLOW_REQUESTS), () -> openSettings(player));
        boolean notify = profile.settings().notifyOnJoin();
        menu.setTask(MenuLayout.SETTINGS_NOTIFY, toggleItem(notify, MessageKeys.GUI_SETTINGS_NOTIFY_ON,
                        MessageKeys.GUI_SETTINGS_NOTIFY_ON_LORE, MessageKeys.GUI_SETTINGS_NOTIFY_OFF,
                        MessageKeys.GUI_SETTINGS_NOTIFY_OFF_LORE),
                () -> this.actions.toggle(player, Setting.NOTIFY_ON_JOIN), () -> openSettings(player));
        // The arrow is part of the background art, so the button itself is invisible.
        menu.set(MenuLayout.SETTINGS_NEXT, this.items.button(Material.ARROW, Items.EMPTY,
                this.text.name(MessageKeys.GUI_NEXT), List.of()), click -> openSettings2(player));
        return menu;
    }

    private @NotNull Menu settings2Menu(@NotNull Player player, @NotNull FriendProfile profile) {
        Menu menu = new Menu(this.server, GuiTitles.SETTINGS_2);
        backButton(menu, player);
        boolean lastSeen = profile.settings().showLastSeen();
        menu.setTask(MenuLayout.SETTINGS_LAST_SEEN, toggleItem(lastSeen, MessageKeys.GUI_SETTINGS_LAST_SEEN_ON,
                        MessageKeys.GUI_SETTINGS_LAST_SEEN_ON_LORE, MessageKeys.GUI_SETTINGS_LAST_SEEN_OFF,
                        MessageKeys.GUI_SETTINGS_LAST_SEEN_OFF_LORE),
                () -> this.actions.toggle(player, Setting.SHOW_LAST_SEEN), () -> openSettings2(player));
        menu.set(MenuLayout.SETTINGS_PREVIOUS, this.items.button(Material.ARROW, Items.EMPTY,
                this.text.name(MessageKeys.GUI_PREVIOUS), List.of()), click -> openSettings(player));
        return menu;
    }

    private @NotNull ItemStack toggleItem(boolean on, @NotNull String onName, @NotNull String onLore,
                                          @NotNull String offName, @NotNull String offLore) {
        return on
                ? this.items.button(Material.LIME_STAINED_GLASS_PANE, Items.TOGGLE_ON, this.text.name(onName),
                        this.text.lore(onLore))
                : this.items.button(Material.RED_STAINED_GLASS_PANE, Items.TOGGLE_OFF, this.text.name(offName),
                        this.text.lore(offLore));
    }

    // ----- profile menu ------------------------------------------------------------------------

    private @NotNull Menu profileMenu(@NotNull Player player, @NotNull FriendProfile own,
                                      @NotNull FriendProfile other) {
        Menu menu = new Menu(this.server, GuiTitles.PROFILE);
        backButton(menu, player);
        UUID target = other.uuid();
        String name = other.name();
        menu.setBigHead(MenuLayout.HEAD, this.items.head(target, Items.BIG_HEAD,
                this.text.name(MessageKeys.GUI_PROFILE_HEAD, this.replies.name("player", name)), List.of()));

        Optional<Friend> friendship = own.friend(target);
        if (friendship.isPresent()) {
            boolean favourite = friendship.get().favourite();
            menu.setTask(MenuLayout.PROFILE_FAVOURITE, this.items.button(Material.NETHER_STAR, Items.LIKE,
                            this.text.name(favourite ? MessageKeys.GUI_PROFILE_FAVOURITE_REMOVE
                                    : MessageKeys.GUI_PROFILE_FAVOURITE_ADD), List.of()),
                    () -> this.actions.toggleFavourite(player, target, name), player::closeInventory);
            menu.setTask(MenuLayout.PROFILE_REMOVE, this.items.button(Material.BARRIER, Items.CANCEL,
                            this.text.name(MessageKeys.GUI_PROFILE_REMOVE), List.of()),
                    () -> this.actions.remove(player, target, name), player::closeInventory);
        } else if (own.isRequestedBy(target)) {
            menu.setWideTask(MenuLayout.PROFILE_ACCEPT, MenuLayout.PROFILE_ACCEPT_DENY_EXTRA,
                    this.items.button(Material.LIME_DYE, Items.ACCEPT, this.text.name(MessageKeys.GUI_PROFILE_ACCEPT),
                            List.of()), () -> this.actions.accept(player, target, name), player::closeInventory);
            menu.setWideTask(MenuLayout.PROFILE_DENY, MenuLayout.PROFILE_ACCEPT_DENY_EXTRA,
                    this.items.button(Material.RED_DYE, Items.DENY, this.text.name(MessageKeys.GUI_PROFILE_DENY),
                            List.of()), () -> this.actions.deny(player, target, name), player::closeInventory);
        } else if (other.isRequestedBy(own.uuid())) {
            menu.set(MenuLayout.PROFILE_ALREADY_REQUESTED, this.items.button(Material.BARRIER,
                    this.text.name(MessageKeys.GUI_PROFILE_ALREADY_REQUESTED), List.of()), click -> player.closeInventory());
        } else {
            menu.setWideTask(MenuLayout.PROFILE_SEND, MenuLayout.PROFILE_SEND_EXTRA,
                    this.items.button(Material.DANDELION, Items.SEND, this.text.name(MessageKeys.GUI_PROFILE_SEND),
                            List.of()), () -> this.actions.sendRequest(player, target, name), player::closeInventory);
        }
        return menu;
    }

    // ----- shared ------------------------------------------------------------------------------

    /** Previous and next page arrows; an arrow with no page beyond it does nothing. */
    private void arrows(@NotNull Menu menu, int previousSlot, int nextSlot, int page, int pages,
                        @NotNull IntConsumer open) {
        arrow(menu, previousSlot, Items.ARROW_LEFT, MessageKeys.GUI_PREVIOUS, page > 1, () -> open.accept(page - 1));
        arrow(menu, nextSlot, Items.ARROW_RIGHT, MessageKeys.GUI_NEXT, page < pages, () -> open.accept(page + 1));
    }

    private void arrow(@NotNull Menu menu, int slot, @NotNull String model, @NotNull String nameKey, boolean enabled,
                       @NotNull Runnable open) {
        ItemStack arrow = this.items.button(Material.ARROW, model, this.text.name(nameKey), List.of());
        if (enabled) {
            menu.set(slot, arrow, click -> open.run());
        } else {
            menu.set(slot, arrow);
        }
    }

    private void backButton(@NotNull Menu menu, @NotNull Player player) {
        // The button is drawn in the background art; the item only makes the area clickable.
        menu.setWide(MenuLayout.BACK, MenuLayout.BACK_EXTRA, this.items.button(Material.OAK_DOOR, Items.EMPTY,
                this.text.name(MessageKeys.GUI_BACK), List.of()), click -> openMain(player, 1));
    }

    private @NotNull TagResolver status(@Nullable String status) {
        return status == null
                ? MessageContainer.markup("status", this.messages.messageFor(MessageKeys.GUI_NO_STATUS))
                : MessageContainer.value("status", status);
    }
}
