package com.minecraftcitiesnetwork.friends.paper.friend;

import java.util.List;
import org.jetbrains.annotations.NotNull;

/** Page arithmetic shared by the chat lists and the menus. Pages are numbered from 1. */
public final class Paging {

    private Paging() {
    }

    /** How many pages {@code rows} need, never fewer than one. */
    public static int pages(int rows, int perPage) {
        return Math.max(1, (rows + perPage - 1) / perPage);
    }

    public static int clamp(int page, int pages) {
        return Math.max(1, Math.min(page, pages));
    }

    /** The rows on {@code page}; empty for a page past the end. */
    public static <T> @NotNull List<T> slice(@NotNull List<T> rows, int page, int perPage) {
        int from = Math.min(rows.size(), Math.max(0, (page - 1) * perPage));
        return rows.subList(from, Math.min(rows.size(), from + perPage));
    }
}
