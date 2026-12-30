package me.dreamvoid.miraimc.interfaces;

import me.dreamvoid.miraimc.loader.LibraryLoader;

import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * MiraiMC 平台接口
 */
public interface Platform {
    /**
     * 获取玩家名
     * @param uuid 玩家 UUID
     * @return 玩家名称
     */
    String getPlayerName(UUID uuid);

    /**
     * 获取玩家 UUID
     * @param name 玩家名称
     * @return 玩家 UUID
     */
    UUID getPlayerUUID(String name);

    /**
     * 以异步方式运行任务
     * @param task 任务
     */
    void runTaskAsync(Runnable task);

    /**
     * 运行任务<br>
     * 在支持同步运行的平台上同步运行任务，否则异步运行任务
     * @param task 任务
     */
    default void runTask(Runnable task) {
        runTaskAsync(task);
    }

    /**
     * 以异步方式延迟运行任务
     * @param task 任务
     * @param delay 延迟时间（tick）
     */
    void runTaskLaterAsync(Runnable task, long delay);

    /**
     * 以异步方式循环运行任务
     * @param task 任务
     * @param delay 首次执行延迟时间（tick）
     * @param period 循环间隔（tick）
     */
    void runTaskTimerAsync(Runnable task, long delay, long period);

    /**
     * 获取插件名称
     * @return 插件名称
     */
    String getPluginName();

    /**
     * 获取插件版本
     * @return 版本名
     */
    String getPluginVersion();

    /**
     * 获取插件作者
     * @return 作者列表
     */
    List<String> getAuthors();

    /**
     * 获取插件日志对象
     * @return {@link Logger} 对象
     */
    Logger getPluginLogger();

    /**
     * 获取插件类加载器
     * @return {@link ClassLoader} 对象
     */
    ClassLoader getPluginClassLoader();

    /**
     * 获取 mirai 自动登录对象
     * @return 平台实现的 {@link IMiraiAutoLogin} 对象
     */
    IMiraiAutoLogin getAutoLogin();

    /**
     * 获取 mirai 事件管理器
     * @return 平台实现的 {@link IMiraiEvent} 对象
     */
    IMiraiEvent getMiraiEvent();

    /**
     * 获取 MiraiMC 依赖加载器
     * @return 依赖加载器对象
     */
    LibraryLoader getLibraryLoader();

    /**
     * 获取平台类型
     * @return 平台显示名称
     */
    String getType();

    /**
     * 获取插件配置
     * @return 插件配置对象
     */
    PluginConfig getPluginConfig();

    /**
     * 获取平台更新名称<br>
     * 默认跟随平台类型，用于获取插件更新。部分平台的更新名称可能与显示名称不同
     * @return 平台更新名称
     */
    default String getUpdateName() {
        return getType();
    }
}
