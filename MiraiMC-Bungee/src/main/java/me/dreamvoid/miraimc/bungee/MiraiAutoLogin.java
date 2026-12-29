package me.dreamvoid.miraimc.bungee;

import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.internal.Utils;
import net.mamoe.mirai.utils.BotConfiguration;
import net.md_5.bungee.config.Configuration;
import net.md_5.bungee.config.ConfigurationProvider;

import java.io.File;
import java.io.IOException;
import java.io.StringWriter;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

public class MiraiAutoLogin implements IMiraiAutoLogin {

    public MiraiAutoLogin(BungeePlugin plugin) {
        this.plugin = plugin;
        logger = Logger.getLogger("MiraiMC-AutoLogin");
        logger.setParent(Utils.getLogger());
    }

    private final BungeePlugin plugin;
    private final Logger logger;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private static File autoLoginFile;

    @Override
    public void loadFile() {
        // 建立控制台文件夹
        File ConfigDir = new File(Utils.getMiraiDir(), "config");
        File ConsoleDir = new File(ConfigDir, "Console");
        Utils.secureDirectory(ConsoleDir.toPath());

        // 建立自动登录文件
        autoLoginFile = new File(ConsoleDir, "AutoLogin.yml");
        if (!autoLoginFile.exists()) {
            try {
                Utils.writeStringAtomically(autoLoginFile.toPath(), "accounts: " + System.lineSeparator());
            } catch (IOException e) {
                Utils.resolveException(e, logger, "创建自动登录文件时出现异常！");
            }
        }
        Utils.secureFile(autoLoginFile.toPath());
    }

    @Override
    public synchronized List<Map<?, ?>> loadAutoLoginList() throws IOException {
        Configuration data = ConfigurationProvider.getProvider(net.md_5.bungee.config.YamlConfiguration.class).load(autoLoginFile);
        return getMapList(data.getList("accounts"));
    }

    @Override
    public void startAutoLogin() {
        running.set(true);
        Runnable thread = () -> {
            logger.info("正在启动自动登录机器人任务.");

            try {
                for (Map<?, ?> map : loadAutoLoginList()) {
                    try {
                        Object accountObject = map.get("account");
                        if (accountObject == null) {
                            logger.warning("跳过缺少账号字段的自动登录条目");
                            continue;
                        }
                        long Account = accountObject instanceof Number ? ((Number) accountObject).longValue() : Long.parseLong(String.valueOf(accountObject));
                        if (Account <= 0) {
                            logger.warning("跳过无效的自动登录账号: " + Account);
                            continue;
                        }
                        Object passwordObject = map.get("password");
                        Object configurationObject = map.get("configuration");
                        Map<?, ?> password = passwordObject instanceof Map ? (Map<?, ?>) passwordObject : null;
                        Map<?, ?> configuration = configurationObject instanceof Map ? (Map<?, ?>) configurationObject : null;
                        String Password = password != null && password.get("value") != null ? password.get("value").toString() : null;
                        String protocol = configuration != null && configuration.get("protocol") != null ? configuration.get("protocol").toString() : null;
                        if (Password == null || Password.isEmpty() || protocol == null) {
                            logger.warning("跳过缺少密码或协议字段的自动登录账号: " + Account);
                            continue;
                        }
                        BotConfiguration.MiraiProtocol Protocol = BotConfiguration.MiraiProtocol.valueOf(protocol.toUpperCase(Locale.ROOT));
                        plugin.runTaskAsync(() -> {
                            if (!running.get()) return;
                            logger.info(MessageFormat.format("自动登录机器人账号: {0} 协议: {1}", Account, Protocol.name()));
                            MiraiBot.doBotLogin(Account, Password, Protocol);
                        });
                    } catch (Exception e) {
                        logger.warning("跳过无效的自动登录条目: " + e);
                    }
                }
            } catch (IOException e) {
                logger.severe("执行自动登录时出现异常，原因: " + e);
            }
        };
        plugin.getProxy().getScheduler().runAsync(plugin, thread);
    }

    @Override
    public void stopAutoLogin() {
        running.set(false);
    }

    @Override
    public synchronized boolean addAutoLoginBot(long Account, String Password, String Protocol) {
        try {
            // 获取自动登录文件
            Configuration data = ConfigurationProvider.getProvider(net.md_5.bungee.config.YamlConfiguration.class).load(autoLoginFile);
            List<Map<?, ?>> list = getMapList(data.getList("accounts"));
            list.removeIf(bot -> {
                try {
                    return Long.parseLong(String.valueOf(bot.get("account"))) == Account;
                } catch (NumberFormatException e) {
                    return false;
                }
            });

            // 新建用于添加进去的Map
            Map<Object, Object> account = new HashMap<>();

            // account 节点
            account.put("account", Account);

            // password 节点
            Map<Object, Object> password = new HashMap<>();
            password.put("kind", "PLAIN");
            password.put("value", Password);
            account.put("password", password);

            // configuration 节点
            Map<Object, Object> configuration = new HashMap<>();
            configuration.put("protocol", Protocol.toUpperCase(Locale.ROOT));
            configuration.put("device", "device.json");
            account.put("configuration", configuration);

            list.add(account);
            data.set("accounts", list);

            // 保存
            saveAtomically(data);
        } catch (IOException e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    @Override
    public synchronized boolean deleteAutoLoginBot(long Account) {
        try {
            // 获取自动登录文件
            Configuration data = ConfigurationProvider.getProvider(net.md_5.bungee.config.YamlConfiguration.class).load(autoLoginFile);
            List<Map<?, ?>> list = getMapList(data.getList("accounts"));

            list.removeIf(bot -> {
                try {
                    return Long.parseLong(String.valueOf(bot.get("account"))) == Account;
                } catch (NumberFormatException e) {
                    return false;
                }
            });
            data.set("accounts", list);

            // 保存
            saveAtomically(data);
        } catch (IOException e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    private static void saveAtomically(Configuration data) throws IOException {
        StringWriter writer = new StringWriter();
        ConfigurationProvider.getProvider(net.md_5.bungee.config.YamlConfiguration.class).save(data, writer);
        Utils.writeStringAtomically(autoLoginFile.toPath(), writer.toString());
    }

    private static List<Map<?, ?>> getMapList(List<?> list) {
        List<Map<?, ?>> result = new ArrayList<>();
        if (list != null) {

            for (Object object : list) {
                if (object instanceof Map) {
                    result.add((Map<?, ?>) object);
                }
            }

        }
        return result;
    }
}
