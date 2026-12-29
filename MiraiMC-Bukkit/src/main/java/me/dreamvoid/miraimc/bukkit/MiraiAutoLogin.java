package me.dreamvoid.miraimc.bukkit;

import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.internal.Utils;
import net.mamoe.mirai.utils.BotConfiguration;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

public class MiraiAutoLogin implements IMiraiAutoLogin {
    public MiraiAutoLogin(BukkitPlugin plugin) {
        this.plugin = plugin;
        logger = Logger.getLogger("MiraiMC-AutoLogin");
        logger.setParent(Utils.getLogger());
    }

    private final BukkitPlugin plugin;
    private final Logger logger;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private static File autoLoginFile;

    @Override
    public void loadFile() {
        // 建立文件夹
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
    public synchronized List<Map<?, ?>> loadAutoLoginList() {
        FileConfiguration data = YamlConfiguration.loadConfiguration(autoLoginFile);
        return data.getMapList("accounts");
    }

    @Override
    public void startAutoLogin() {
        running.set(true);
        Runnable thread = () -> {
            logger.info("正在启动自动登录机器人任务.");
            for (Map<?, ?> map : loadAutoLoginList()) {
                try {
                    Object accountObject = map.get("account");
                    if (accountObject == null) {
                        logger.warning("跳过缺少账号字段的自动登录条目");
                        continue;
                    }
                    long Account = Long.parseLong(String.valueOf(accountObject));
                    if (Account <= 0) {
                        logger.warning("跳过无效的自动登录账号: " + Account);
                        continue;
                    }
                    Map<?, ?> password = (Map<?, ?>) map.get("password");
                    Map<?, ?> configuration = (Map<?, ?>) map.get("configuration");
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
        };
        plugin.runTaskAsync(thread);
    }

    @Override
    public void stopAutoLogin() {
        running.set(false);
    }

    @SuppressWarnings("ExtractMethodRecommender")
    @Override
    public synchronized boolean addAutoLoginBot(long Account, String Password, String Protocol) {
        // 获取现有的机器人列表
        FileConfiguration data = YamlConfiguration.loadConfiguration(autoLoginFile);
        List<Map<?, ?>> list = data.getMapList("accounts");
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

        // 添加
        list.add(account);
        data.set("accounts", list);
        try {
            Utils.writeStringAtomically(autoLoginFile.toPath(), data.saveToString());
        } catch (IOException e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    @Override
    public synchronized boolean deleteAutoLoginBot(long Account) {
        FileConfiguration data = YamlConfiguration.loadConfiguration(autoLoginFile);
        List<Map<?, ?>> list = data.getMapList("accounts");

        list.removeIf(bot -> {
            try {
                return Long.parseLong(String.valueOf(bot.get("account"))) == Account;
            } catch (NumberFormatException e) {
                return false;
            }
        });

        data.set("accounts", list);

        try {
            Utils.writeStringAtomically(autoLoginFile.toPath(), data.saveToString());
        } catch (IOException e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }
}
