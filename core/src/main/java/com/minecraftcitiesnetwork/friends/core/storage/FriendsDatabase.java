package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.friends.core.settings.DatabaseSettings;
import java.sql.SQLException;
import java.util.UUID;
import java.util.logging.Logger;
import javax.sql.DataSource;
import org.apache.ibatis.datasource.pooled.PooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.apache.ibatis.session.SqlSessionFactoryBuilder;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.apache.ibatis.type.JdbcType;
import org.jetbrains.annotations.NotNull;

/** A pooled MariaDB connection with Friends' schema applied and MyBatis configured. */
public final class FriendsDatabase implements AutoCloseable {

    private final PooledDataSource dataSource;
    private final SqlSessionFactory sessionFactory;

    private FriendsDatabase(@NotNull PooledDataSource dataSource, @NotNull SqlSessionFactory sessionFactory) {
        this.dataSource = dataSource;
        this.sessionFactory = sessionFactory;
    }

    /**
     * Builds the connection pool and brings the schema up to date.
     *
     * @throws SQLException if the database is unreachable, a migration fails, or the schema is newer
     *                      than this plugin understands. The pool is closed before the exception leaves.
     */
    public static @NotNull FriendsDatabase open(@NotNull DatabaseSettings settings, @NotNull Logger logger)
            throws SQLException {
        PooledDataSource dataSource = new PooledDataSource(
                "org.mariadb.jdbc.Driver", jdbcUrl(settings), settings.username(), settings.password());
        dataSource.setPoolPingEnabled(true);
        dataSource.setPoolPingQuery("SELECT 1");
        dataSource.setPoolPingConnectionsNotUsedFor(600000);
        // Everything after the pool exists is inside the try, so no failure leaves it open.
        try {
            new FriendsSchemaMigrator().migrate(dataSource, FriendsSchemaMigrator.BASE_DIR,
                    FriendsSchemaMigrator.STEPS, FriendsDatabase.class.getClassLoader(), logger);
            return new FriendsDatabase(dataSource, buildSessionFactory(dataSource));
        } catch (SQLException | RuntimeException ex) {
            dataSource.forceCloseAll();
            throw ex;
        }
    }

    /**
     * Builds the JDBC URL, adding these settings unless the configured URL already sets them.
     *
     * <p>{@code connectTimeout} and {@code socketTimeout}: by default MariaDB waits 30 seconds to
     * connect and forever on a read. A database host that vanished would then hold Friends' one
     * database thread on a dead socket.
     *
     * <p>{@code connectionTimeZone}: Friends stores timestamps in {@code DATETIME} columns, which
     * carry no zone. Pinning the session to the JVM's zone makes a stored value mean the same instant
     * in Java and in SQL, whatever the database server's own zone is.
     */
    static @NotNull String jdbcUrl(@NotNull DatabaseSettings settings) {
        StringBuilder url = new StringBuilder("jdbc:").append(settings.url());
        appendUnlessSet(url, "connectionTimeZone", "connectionTimeZone=LOCAL&forceConnectionTimeZoneToSession=true");
        appendUnlessSet(url, "connectTimeout", "connectTimeout=5000");
        appendUnlessSet(url, "socketTimeout", "socketTimeout=10000");
        return url.toString();
    }

    private static void appendUnlessSet(@NotNull StringBuilder url, @NotNull String parameter,
                                        @NotNull String setting) {
        int query = url.indexOf("?");
        if (query >= 0) {
            for (String pair : url.substring(query + 1).split("&")) {
                if (pair.startsWith(parameter + "=")) {
                    return;
                }
            }
        }
        url.append(query >= 0 ? '&' : '?').append(setting);
    }

    private static @NotNull SqlSessionFactory buildSessionFactory(@NotNull DataSource dataSource) {
        Environment environment = new Environment("production", new JdbcTransactionFactory(), dataSource);
        Configuration configuration = new Configuration(environment);
        // Before any addMapper: a mapper naming UUID fails to register without a handler.
        configuration.getTypeHandlerRegistry().register(UUID.class, JdbcType.OTHER, UuidTypeHandler.class);
        // Registered by hand: the list is not discovered, so a new mapper is added here.
        configuration.addMapper(MariaPlayerMapper.class);
        configuration.addMapper(MariaFriendshipMapper.class);
        configuration.addMapper(MariaFriendRequestMapper.class);
        return new SqlSessionFactoryBuilder().build(configuration);
    }

    /** A session with auto-commit off: the caller commits, and closing without a commit rolls back. */
    public @NotNull SqlSessionWrapper openSession() {
        return new MariaSqlSession(this.sessionFactory.openSession());
    }

    /** A session with auto-commit on, for reads and single statements. */
    public @NotNull SqlSessionWrapper openAutoCommitSession() {
        return new MariaSqlSession(this.sessionFactory.openSession(true));
    }

    public @NotNull DataSource dataSource() {
        return this.dataSource;
    }

    @Override
    public void close() {
        this.dataSource.forceCloseAll();
    }
}
