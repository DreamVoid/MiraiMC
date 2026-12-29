package me.dreamvoid.miraimc.nukkit;

import cn.nukkit.scheduler.AsyncTask;
import cn.nukkit.utils.Config;
import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.internal.Utils;
import net.mamoe.mirai.utils.BotConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.MessageFormat;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

@SuppressWarnings("rawtypes")
public class MiraiAutoLogin implements IMiraiAutoLogin {

    public MiraiAutoLogin(NukkitPlugin plugin) {
        this.plugin = plugin;
        logger = new NukkitLogger("MiraiMC-AutoLogin", plugin.getLogger());
        logger.setParent(Utils.getLogger());
        instance = this;
    }

    private final NukkitPlugin plugin;
    private final Logger logger;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private static File autoLoginFile;
    public static MiraiAutoLogin instance;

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
    public synchronized List<Map<?, ?>> loadAutoLoginList() {
        Config data = new Config(autoLoginFile, Config.YAML);
        List<Map<?, ?>> list = new ArrayList<>();
        for (Map<?, ?> map : data.getMapList("accounts")) list.add(map);
        return list;
    }

    @Override
    public void startAutoLogin() {
        running.set(true);
        plugin.getServer().getScheduler().scheduleAsyncTask(plugin, new AsyncTask() {
            @Override
            public void onRun() {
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
            }
        });
    }

    @Override
    public void stopAutoLogin() {
        running.set(false);
    }

    @SuppressWarnings("ExtractMethodRecommender")
    @Override
    public synchronized boolean addAutoLoginBot(long Account, String Password, String Protocol) {
        // 获取自动登录文件
        Config data = new Config(autoLoginFile, Config.YAML);
        List<Map> list = data.getMapList("accounts");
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
            saveAtomically(data);
        } catch (Exception e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    @Override
    public synchronized boolean deleteAutoLoginBot(long Account) {
        // 获取自动登录文件
        Config data = new Config(autoLoginFile, Config.YAML);
        List<Map> list = data.getMapList("accounts");

        list.removeIf(bot -> {
            try {
                return Long.parseLong(String.valueOf(bot.get("account"))) == Account;
            } catch (NumberFormatException e) {
                return false;
            }
        });
        data.set("accounts", list);

        try {
            saveAtomically(data);
        } catch (Exception e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    private static void saveAtomically(Config data) throws IOException {
        Path target = autoLoginFile.toPath().toAbsolutePath();
        Path parent = target.getParent();
        Path temp = Files.createTempFile(parent, target.getFileName().toString(), ".tmp");
        try {
            if (!data.save(temp.toFile())) {
                throw new IOException("保存自动登录文件失败");
            }
            Utils.secureFile(temp);
            try {
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            Utils.secureFile(target);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
