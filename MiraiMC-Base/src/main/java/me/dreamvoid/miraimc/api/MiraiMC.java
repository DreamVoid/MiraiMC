package me.dreamvoid.miraimc.api;

import me.dreamvoid.miraimc.LifeCycle;
import me.dreamvoid.miraimc.interfaces.Platform;
import me.dreamvoid.miraimc.interfaces.PluginConfig;
import me.dreamvoid.miraimc.internal.database.Database;
import org.jetbrains.annotations.Nullable;

import java.sql.*;
import java.util.UUID;

import static me.dreamvoid.miraimc.internal.database.DatabaseHandler.getDatabase;

/**
 * MiraiMC 插件接口
 */
@SuppressWarnings("unused")
public class MiraiMC {
    /**
     * 获取 MiraiMC 用于适配不同平台的桥接接口<br>
     * 开发者可利用此接口为 MiraiMC 强关联的功能兼容不同的平台<br>
     * 在 Paper 和 Folia 中非常有用
     *
     * @return MiraiMC 桥接接口
     */
    public static Platform getPlatform() {
        return LifeCycle.getPlatform();
    }

    /**
     * 获取 MiraiMC 的配置
     *
     * @return MiraiMC 配置
     */
    public static PluginConfig getConfig() {
        return LifeCycle.getPlatform().getPluginConfig();
    }

    /**
     * MiraiMC 绑定管理
     */
    public static class Bind {
        private static final Object LOCK = new Object();
        private static String ensuredPrefix;

        private static String prefix() {
            String prefix = getConfig().Database_Settings_Prefix;
            if (prefix == null || !prefix.matches("[A-Za-z0-9_]+")) {
                throw new IllegalStateException("数据库表前缀无效，只允许字母、数字和下划线");
            }
            return prefix;
        }

        private static Database database() {
            Database database = getDatabase();
            if (database == null) {
                throw new IllegalStateException("数据库尚未初始化");
            }
            return database;
        }

        private static void ensureTable() {
            String prefix = prefix();
            if (prefix.equals(ensuredPrefix)) {
                return;
            }
            try (Connection conn = database().getConnection();
                 Statement stmt = conn.createStatement()) {
                stmt.executeUpdate("CREATE TABLE IF NOT EXISTS " + prefix + "bind (uuid VARCHAR(36) NOT NULL PRIMARY KEY, qqid BIGINT NOT NULL UNIQUE)");
                ensuredPrefix = prefix;
            } catch (SQLException e) {
                throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
            }
        }

        /**
         * 添加一个MC-QQ绑定
         * 如果数据库已经有相关数据，将会直接替换
         *
         * @param uuid    玩家UUID
         * @param account 玩家QQ号
         */
        public static void addBind(UUID uuid, long account) {
            if (uuid == null) {
                throw new IllegalArgumentException("玩家UUID不能为空");
            }
            if (account <= 0) {
                throw new IllegalArgumentException("QQ号必须为正数");
            }
            synchronized (LOCK) {
                ensureTable();
                try (Connection conn = database().getConnection()) {
                    boolean autoCommit = conn.getAutoCommit();
                    conn.setAutoCommit(false);
                    try {
                        try (PreparedStatement delete = conn.prepareStatement("DELETE FROM " + prefix() + "bind WHERE uuid=? OR qqid=?")) {
                            delete.setString(1, uuid.toString());
                            delete.setLong(2, account);
                            delete.executeUpdate();
                        }
                        try (PreparedStatement insert = conn.prepareStatement("INSERT INTO " + prefix() + "bind (uuid, qqid) VALUES (?, ?)")) {
                            insert.setString(1, uuid.toString());
                            insert.setLong(2, account);
                            insert.executeUpdate();
                        }
                        conn.commit();
                    } catch (SQLException e) {
                        try {
                            conn.rollback();
                        } catch (SQLException ignored) {
                        }
                        throw e;
                    } finally {
                        try {
                            conn.setAutoCommit(autoCommit);
                        } catch (SQLException ignored) {
                        }
                    }
                } catch (SQLException e) {
                    throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
                }
            }
        }

        /**
         * 移除一个Minecraft账号绑定的QQ
         *
         * @param uuid 玩家UUID
         */
        public static void removeBind(UUID uuid) {
            if (uuid == null) {
                return;
            }
            synchronized (LOCK) {
                ensureTable();
                try (Connection conn = database().getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("DELETE FROM " + prefix() + "bind WHERE uuid=?")) {
                    pstmt.setString(1, uuid.toString());
                    pstmt.executeUpdate();
                } catch (SQLException e) {
                    throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
                }
            }
        }

        /**
         * 移除一个QQ账号绑定的玩家
         *
         * @param account 玩家QQ号
         */
        public static void removeBind(long account) {
            synchronized (LOCK) {
                ensureTable();
                try (Connection conn = database().getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("DELETE FROM " + prefix() + "bind WHERE qqid=?")) {
                    pstmt.setLong(1, account);
                    pstmt.executeUpdate();
                } catch (SQLException e) {
                    throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
                }
            }
        }

        /**
         * 获取Minecraft账号绑定的QQ号
         * 如果不存在，返回0
         *
         * @param uuid 玩家UUID
         * @return QQ号
         */
        public static long getBind(UUID uuid) {
            if (uuid == null) {
                return 0L;
            }
            synchronized (LOCK) {
                ensureTable();
                try (Connection conn = database().getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("SELECT qqid FROM " + prefix() + "bind WHERE uuid=? LIMIT 1")) {
                    pstmt.setString(1, uuid.toString());
                    try (ResultSet resultSet = pstmt.executeQuery()) {
                        return resultSet.next() ? resultSet.getLong("qqid") : 0L;
                    }
                } catch (SQLException e) {
                    throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
                }
            }
        }

        /**
         * 获取QQ号绑定的Minecraft账号
         * 此方法返回数据库记录的UUID
         * 如果不存在，返回null
         *
         * @param account 玩家QQ号
         * @return UUID
         */
        @Nullable
        public static UUID getBind(long account) {
            synchronized (LOCK) {
                ensureTable();
                try (Connection conn = database().getConnection();
                     PreparedStatement pstmt = conn.prepareStatement("SELECT uuid FROM " + prefix() + "bind WHERE qqid=? LIMIT 1")) {
                    pstmt.setLong(1, account);
                    try (ResultSet resultSet = pstmt.executeQuery()) {
                        if (!resultSet.next()) {
                            return null;
                        }
                        try {
                            return UUID.fromString(resultSet.getString("uuid"));
                        } catch (IllegalArgumentException e) {
                            return null;
                        }
                    }
                } catch (SQLException e) {
                    throw new RuntimeException("处理数据时出现异常，请检查MiraiMC数据库配置是否正确", e);
                }
            }
        }
    }

    /**
     * 添加一个MC-QQ绑定
     * 如果数据库已经有相关数据，将会直接替换
     *
     * @param uuid    玩家UUID
     * @param account 玩家QQ号
     * @deprecated
     */
    @Deprecated
    public static void addBind(UUID uuid, long account) {
        getPlatform().getPluginLogger().warning("正在调用一个弃用的 MiraiMC 方法，请通知开发者尽快更新插件以避免未来出现问题！");
        Bind.addBind(uuid, account);
    }

    /**
     * 移除一个Minecraft账号绑定的QQ
     *
     * @param uuid 玩家UUID
     * @deprecated
     */
    @Deprecated
    public static void removeBind(UUID uuid) {
        getPlatform().getPluginLogger().warning("正在调用一个弃用的 MiraiMC 方法，请通知开发者尽快更新插件以避免未来出现问题！");
        Bind.removeBind(uuid);
    }

    /**
     * 移除一个QQ账号绑定的玩家
     *
     * @param account 玩家QQ号
     * @deprecated
     */
    @Deprecated
    public static void removeBind(long account) {
        getPlatform().getPluginLogger().warning("正在调用一个弃用的 MiraiMC 方法，请通知开发者尽快更新插件以避免未来出现问题！");
        Bind.removeBind(account);
    }

    /**
     * 获取Minecraft账号绑定的QQ号
     * 如果不存在，返回0
     *
     * @param uuid 玩家UUID
     * @return QQ号
     * @deprecated
     */
    @Deprecated
    public static long getBind(UUID uuid) {
        getPlatform().getPluginLogger().warning("正在调用一个弃用的 MiraiMC 方法，请通知开发者尽快更新插件以避免未来出现问题！");
        return Bind.getBind(uuid);
    }

    /**
     * 获取QQ号绑定的Minecraft账号
     * 此方法返回数据库记录的UUID
     * 如果不存在，返回null
     *
     * @param account 玩家QQ号
     * @return UUID
     * @deprecated
     */
    @Deprecated
    @Nullable
    public static UUID getBind(long account) {
        getPlatform().getPluginLogger().warning("正在调用一个弃用的 MiraiMC 方法，请通知开发者尽快更新插件以避免未来出现问题！");
        return Bind.getBind(account);
    }
}
