package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.friends.core.settings.DatabaseSettings;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

class JdbcUrlTest {

    @Test
    void timeoutsAndTimeZoneAreAddedToAPlainUrl() {
        String url = FriendsDatabase.jdbcUrl(new DatabaseSettings("mariadb://db:3306/friends", "u", "p"));
        Assertions.assertEquals("jdbc:mariadb://db:3306/friends"
                + "?connectionTimeZone=LOCAL&forceConnectionTimeZoneToSession=true"
                + "&connectTimeout=5000&socketTimeout=10000", url);
    }

    @Test
    void aParameterTheOperatorSetIsLeftAlone() {
        String url = FriendsDatabase.jdbcUrl(
                new DatabaseSettings("mariadb://db:3306/friends?socketTimeout=60000", "u", "p"));
        Assertions.assertTrue(url.contains("socketTimeout=60000"));
        Assertions.assertFalse(url.contains("socketTimeout=10000"));
    }
}
