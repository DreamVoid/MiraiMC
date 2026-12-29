package me.dreamvoid.miraimc.bungee;

import me.dreamvoid.miraimc.LifeCycle;
import me.dreamvoid.miraimc.bungee.utils.Metrics;
import me.dreamvoid.miraimc.commands.ICommandSender;
import me.dreamvoid.miraimc.commands.MiraiCommand;
import me.dreamvoid.miraimc.commands.MiraiMcCommand;
import me.dreamvoid.miraimc.commands.MiraiVerifyCommand;
import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.interfaces.IMiraiEvent;
import me.dreamvoid.miraimc.interfaces.Platform;
import me.dreamvoid.miraimc.interfaces.PluginConfig;
import me.dreamvoid.miraimc.internal.Utils;
import me.dreamvoid.miraimc.loader.LibraryLoader;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Plugin;

import java.net.URLClassLoader;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

public class BungeePlugin extends Plugin implements Platform {
    private MiraiEvent MiraiEvent;
    private MiraiAutoLogin MiraiAutoLogin;
    private final LifeCycle lifeCycle;
    private final PluginConfig config;
    private final LibraryLoader loader;

    public BungeePlugin() {
        lifeCycle = new LifeCycle(this);
        lifeCycle.startUp(getLogger());
        config = new BungeeConfig(this);
        loader = new LibraryLoader((URLClassLoader) this.getClass().getClassLoader());
    }

    @Override
    public void onLoad() {
        try {
            lifeCycle.preLoad();

            MiraiAutoLogin = new MiraiAutoLogin(this);
            MiraiEvent = new MiraiEvent();
        } catch (Exception e) {
            Utils.resolveException(e, getLogger(), "加载 MiraiMC 阶段 1 时出现异常！");
        }
    }

    @Override
    public void onEnable() {
        try {
            lifeCycle.postLoad();

            // 注册命令
            getLogger().info("正在注册命令.");
            ProxyServer.getInstance().getPluginManager().registerCommand(this, new Command("mirai", "miraimc.command.mirai") {
                @Override
                public void execute(CommandSender sender, String[] strings) {
                    new MiraiCommand().onCommand(getSender(sender), strings);
                }
            });
            ProxyServer.getInstance().getPluginManager().registerCommand(this, new Command("miraimc", "miraimc.command.miraimc") {
                @Override
                public void execute(CommandSender sender, String[] strings) {
                    new MiraiMcCommand().onCommand(getSender(sender), strings);
                }
            });
            ProxyServer.getInstance().getPluginManager().registerCommand(this, new Command("miraiverify", "miraimc.command.miraiverify") {
                @Override
                public void execute(CommandSender sender, String[] strings) {
                    new MiraiVerifyCommand().onCommand(getSender(sender), strings);
                }
            });

            // 监听事件
            if (config.General_LogEvents) {
                getLogger().info("正在注册事件监听器.");
                getProxy().getPluginManager().registerListener(this, new Events());
            }

            // bStats统计
            if (config.General_AllowBStats && !getDescription().getVersion().contains("dev")) {
                getLogger().info("正在初始化 bStats 统计.");
                int pluginId = 12154;
                new Metrics(this, pluginId);
            }
        } catch (Exception e) {
            Utils.resolveException(e, getLogger(), "加载 MiraiMC 阶段 2 时出现异常！");
        }
    }

    @Override
    public void onDisable() {
        lifeCycle.unload();
    }

    @Override
    public String getPlayerName(UUID uuid) {
        ProxiedPlayer player = getProxy().getPlayer(uuid);
        return player != null ? player.getName() : null;
    }

    @Override
    public UUID getPlayerUUID(String name) {
        ProxiedPlayer player = getProxy().getPlayer(name);
        return player != null ? player.getUniqueId() : null;
    }

    @Override
    public void runTaskAsync(Runnable task) {
        getProxy().getScheduler().runAsync(this, task);
    }

    @Override
    public void runTask(Runnable task) {
        getProxy().getScheduler().runAsync(this, task);
    }

    @Override
    public String getPluginName() {
        return getDescription().getName();
    }

    @Override
    public String getPluginVersion() {
        return getDescription().getVersion();
    }

    @Override
    public List<String> getAuthors() {
        return Collections.singletonList(getDescription().getAuthor());
    }

    @Override
    public Logger getPluginLogger() {
        return getLogger();
    }

    @Override
    public ClassLoader getPluginClassLoader() {
        return this.getClass().getClassLoader();
    }

    @Override
    public IMiraiAutoLogin getAutoLogin() {
        return MiraiAutoLogin;
    }

    @Override
    public IMiraiEvent getMiraiEvent() {
        return MiraiEvent;
    }

    @Override
    public LibraryLoader getLibraryLoader() {
        return loader;
    }

    @Override
    public String getType() {
        return "BungeeCord";
    }

    @Override
    public String getUpdateName() {
        return "Bungee";
    }

    @Override
    public PluginConfig getPluginConfig() {
        return config;
    }

    @Override
    public void runTaskLaterAsync(Runnable task, long delay) {
        getProxy().getScheduler().schedule(this, task, delay * 50, TimeUnit.MILLISECONDS);
    }

    @Override
    public void runTaskTimerAsync(Runnable task, long delay, long period) {
        getProxy().getScheduler().schedule(this, task, delay * 50, period * 50, TimeUnit.MILLISECONDS);
    }

    public static ICommandSender getSender(CommandSender sender) {
        return new ICommandSender() {
            @Override
            public void sendMessage(String message) {
                sender.sendMessage(new TextComponent(ChatColor.translateAlternateColorCodes('&', message)));
            }

            @Override
            public boolean hasPermission(String permission) {
                return sender.hasPermission(permission);
            }
        };
    }
}
