package com.minecraftcitiesnetwork.friends.core.storage;

import com.minecraftcitiesnetwork.pluginInfrastructure.sql.MigrationStep;
import com.minecraftcitiesnetwork.pluginInfrastructure.sql.SchemaMigrator;
import java.nio.file.Path;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/** Applies Friends' schema migrations, tracking progress in {@code friends_schema_version}. */
public final class FriendsSchemaMigrator extends SchemaMigrator {

    /**
     * Every migration, in order. A new migration needs both its {@code V<n>__*.sql} file and a
     * step here: the list is not discovered, and a file without a step never runs.
     */
    public static final List<MigrationStep> STEPS = List.of(
            new MigrationStep(1, "create tables", "V1__create_tables.sql"));

    public static final Path BASE_DIR = Path.of("sql/migrations");

    @Override
    protected @NotNull String bootstrapDdl() {
        return """
                CREATE TABLE IF NOT EXISTS friends_schema_version (
                    version INT PRIMARY KEY,
                    description VARCHAR(255) NOT NULL,
                    applied_at DATETIME NOT NULL DEFAULT NOW()
                )
                """;
    }

    @Override
    protected @NotNull String selectVersion() {
        return "SELECT COALESCE(MAX(version), 0) FROM friends_schema_version";
    }

    @Override
    protected @NotNull String insertVersion() {
        return "INSERT INTO friends_schema_version (version, description) VALUES (?, ?)";
    }
}
