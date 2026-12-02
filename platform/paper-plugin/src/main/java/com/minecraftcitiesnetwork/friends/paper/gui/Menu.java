package com.minecraftcitiesnetwork.friends.paper.gui;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.kyori.adventure.text.Component;
import org.bukkit.Server;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

/** One open Friends menu: its inventory and what each slot does when clicked. Main thread only. */
public final class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Consumer<ClickType>> actions = new HashMap<>();
    private boolean busy;

    public Menu(@NotNull Server server, @NotNull Component title) {
        this.inventory = server.createInventory(this, MenuLayout.SIZE, title);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return this.inventory;
    }

    /** An item that does nothing when clicked. */
    public void set(int slot, @NotNull ItemStack item) {
        this.inventory.setItem(slot, item);
        this.actions.remove(slot);
    }

    public void set(int slot, @NotNull ItemStack item, @NotNull Consumer<ClickType> action) {
        this.inventory.setItem(slot, item);
        this.actions.put(slot, action);
    }

    /**
     * A button drawn across {@code 1 + extra} slots: the art on the first, an invisible copy on the
     * rest, so the whole drawn area is clickable.
     */
    public void setWide(int slot, int extra, @NotNull ItemStack item, @NotNull Consumer<ClickType> action) {
        set(slot, item, action);
        ItemStack invisible = Items.invisible(item);
        for (int i = 1; i <= extra; i++) {
            set(slot + i, invisible, action);
        }
    }

    /**
     * A button that starts an operation, such as a friend request. The menu ignores every click
     * from then on, so a double click cannot send it twice; {@code then} runs once the operation is
     * done, and usually closes or replaces the menu.
     */
    public void setTask(int slot, @NotNull ItemStack item, @NotNull Supplier<CompletableFuture<?>> task,
                        @NotNull Runnable then) {
        set(slot, item, startOnce(task, then));
    }

    public void setWideTask(int slot, int extra, @NotNull ItemStack item,
                            @NotNull Supplier<CompletableFuture<?>> task, @NotNull Runnable then) {
        setWide(slot, extra, item, startOnce(task, then));
    }

    private @NotNull Consumer<ClickType> startOnce(@NotNull Supplier<CompletableFuture<?>> task,
                                                   @NotNull Runnable then) {
        return type -> {
            this.busy = true;
            task.get().thenRun(then);
        };
    }

    /**
     * A 2x2 head that does nothing when clicked: the head's model on the bottom-right slot,
     * invisible copies on the other three.
     */
    public void setBigHead(int slot, @NotNull ItemStack head) {
        set(slot, head);
        ItemStack invisible = Items.invisible(head);
        set(slot - 1, invisible);
        set(slot - 9, invisible);
        set(slot - 10, invisible);
    }

    /** Runs the slot's action, unless a task has already started in this menu. */
    void click(int slot, @NotNull ClickType type) {
        if (this.busy) {
            return;
        }
        Optional.ofNullable(this.actions.get(slot)).ifPresent(action -> action.accept(type));
    }
}
