package com.minecraftcitiesnetwork.friends.core.storage;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.CallableStatement;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;
import org.apache.ibatis.type.BaseTypeHandler;
import org.apache.ibatis.type.JdbcType;
import org.apache.ibatis.type.MappedTypes;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Writes a {@link UUID} as 16 bytes and reads it back in either form. MariaDB accepts the bytes
 * into a native {@code UUID} column but returns the column as its 36-character text, so a handler
 * that only read 16 bytes would fail on every select.
 */
@MappedTypes(UUID.class)
public final class UuidTypeHandler extends BaseTypeHandler<UUID> {

    private static byte @NotNull [] toBytes(@NotNull UUID uuid) {
        return ByteBuffer.allocate(16)
                .putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits())
                .array();
    }

    private static @Nullable UUID fromBytes(byte @Nullable [] bytes) {
        if (bytes == null) {
            return null;
        }
        if (bytes.length == 16) {
            ByteBuffer buffer = ByteBuffer.wrap(bytes);
            return new UUID(buffer.getLong(), buffer.getLong());
        }
        return UUID.fromString(new String(bytes, StandardCharsets.US_ASCII));
    }

    @Override
    public void setNonNullParameter(@NotNull PreparedStatement ps, int i, @NotNull UUID parameter,
                                    @Nullable JdbcType jdbcType) throws SQLException {
        ps.setBytes(i, toBytes(parameter));
    }

    @Override
    public @Nullable UUID getNullableResult(@NotNull ResultSet rs, @NotNull String columnName) throws SQLException {
        return fromBytes(rs.getBytes(columnName));
    }

    @Override
    public @Nullable UUID getNullableResult(@NotNull ResultSet rs, int columnIndex) throws SQLException {
        return fromBytes(rs.getBytes(columnIndex));
    }

    @Override
    public @Nullable UUID getNullableResult(@NotNull CallableStatement cs, int columnIndex) throws SQLException {
        return fromBytes(cs.getBytes(columnIndex));
    }
}
