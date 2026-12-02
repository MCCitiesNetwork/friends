package com.minecraftcitiesnetwork.friends.paper.gui;

import java.util.List;

/**
 * Where everything sits in the menus. These slots are what the resource pack's backgrounds are
 * drawn around, so they are fixed here rather than configurable.
 */
public final class MenuLayout {

    public static final int ROWS = 6;
    public static final int SIZE = ROWS * 9;

    /** The bottom-right slot of a 2x2 head; the other three are this minus 1, 9 and 10. */
    public static final int HEAD = 10;
    public static final int BACK = 48;
    /** How many slots after the first a wide button also covers. */
    public static final int BACK_EXTRA = 2;

    public static final int MAIN_SETTINGS = 2;
    public static final int MAIN_REQUESTS = 11;
    public static final int MAIN_SORT = 35;
    public static final int MAIN_PREVIOUS = 36;
    public static final int MAIN_NEXT = 44;

    public static final int REQUESTS_PREVIOUS = 18;
    public static final int REQUESTS_NEXT = 26;

    public static final int SETTINGS_REQUESTS = 10;
    public static final int SETTINGS_NOTIFY = 19;
    public static final int SETTINGS_NEXT = 35;
    public static final int SETTINGS_LAST_SEEN = 10;
    public static final int SETTINGS_PREVIOUS = 27;

    public static final int PROFILE_FAVOURITE = 2;
    public static final int PROFILE_REMOVE = 8;
    public static final int PROFILE_ACCEPT = 12;
    public static final int PROFILE_DENY = 21;
    public static final int PROFILE_ACCEPT_DENY_EXTRA = 2;
    public static final int PROFILE_ALREADY_REQUESTED = 22;
    public static final int PROFILE_SEND = 20;
    public static final int PROFILE_SEND_EXTRA = 4;

    /** The friend slots of the main menu: columns 1 to 7 of rows 3 to 5, in reading order. */
    public static final List<Integer> FRIEND_SLOTS = List.of(
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43,
            46, 47, 48, 49, 50, 51, 52);

    /** The first slot of each request row in the requests menu: column 1 of rows 0 to 4. */
    public static final List<Integer> REQUEST_ROWS = List.of(1, 10, 19, 28, 37);

    private MenuLayout() {
    }
}
