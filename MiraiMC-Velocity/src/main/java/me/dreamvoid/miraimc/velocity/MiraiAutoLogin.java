package me.dreamvoid.miraimc.velocity;

import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.internal.Utils;
import me.dreamvoid.miraimc.velocity.utils.AutoLoginObject;
import net.mamoe.mirai.utils.BotConfiguration;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.Tag;

import java.io.*;
import java.nio.file.Files;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;

public class MiraiAutoLogin implements IMiraiAutoLogin {

    public MiraiAutoLogin(VelocityPlugin plugin) {
        this.plugin = plugin;
        logger = new VelocityLogger("MiraiMC-AutoLogin", plugin.getLogger());
        logger.setParent(Utils.getLogger());
    }

    private final VelocityPlugin plugin;
    private final Logger logger;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private static File AutoLoginFile;

    @Override
    public void loadFile() {
        // 建立文件夹
        File ConfigDir = new File(Utils.getMiraiDir(), "config");
        File ConsoleDir = new File(ConfigDir, "Console");
        Utils.secureDirectory(ConsoleDir.toPath());

        // 建立自动登录文件
        AutoLoginFile = new File(ConsoleDir, "AutoLogin.yml");
        if(!AutoLoginFile.exists()) {
            try {
                Utils.writeStringAtomically(AutoLoginFile.toPath(), "accounts: " + System.lineSeparator());
            } catch (IOException e) {
                Utils.resolveException(e, logger, "创建自动登录文件时出现异常！");
            }
        }
        Utils.secureFile(AutoLoginFile.toPath());
    }

    @Override
    public synchronized List<Map<?, ?>> loadAutoLoginList() throws IOException {
        List<Map<?,?>> list = new ArrayList<>();
        loadAutoLoginListVelocity().forEach(accounts -> {
            Map<String, Long> map = new HashMap<>();
            map.put("account", accounts.getAccount());
            list.add(map);
        });
        return list;
    }

    public synchronized List<AutoLoginObject.Accounts> loadAutoLoginListVelocity() throws IOException {
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
        Object loaded;
        try (InputStream inputStream = Files.newInputStream(AutoLoginFile.toPath())) {
            loaded = yaml.load(inputStream);
        }
        List<AutoLoginObject.Accounts> result = new ArrayList<>();
        if (!(loaded instanceof Map<?, ?> root)) {
            return result;
        }
        Object accountsObject = root.get("accounts");
        if (!(accountsObject instanceof List<?> list)) {
            return result;
        }
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> accountMap)) {
                continue;
            }
            AutoLoginObject.Accounts account = new AutoLoginObject.Accounts();
            Object accountValue = accountMap.get("account");
            if (accountValue instanceof Number number) {
                account.setAccount(number.longValue());
            } else if (accountValue instanceof String text) {
                try {
                    account.setAccount(Long.parseLong(text.trim()));
                } catch (NumberFormatException e) {
                    continue;
                }
            } else {
                continue;
            }
            if (accountMap.get("password") instanceof Map<?, ?> passwordMap) {
                AutoLoginObject.Password password = new AutoLoginObject.Password();
                Object kind = passwordMap.get("kind");
                Object value = passwordMap.get("value");
                password.setKind(kind != null ? kind.toString() : null);
                password.setValue(value != null ? value.toString() : null);
                account.setPassword(password);
            }
            if (accountMap.get("configuration") instanceof Map<?, ?> configurationMap) {
                AutoLoginObject.Configuration configuration = new AutoLoginObject.Configuration();
                Object protocol = configurationMap.get("protocol");
                Object device = configurationMap.get("device");
                configuration.setProtocol(protocol != null ? protocol.toString() : null);
                configuration.setDevice(device != null ? device.toString() : null);
                account.setConfiguration(configuration);
            }
            result.add(account);
        }
        return result;
    }

    @Override
    public void startAutoLogin() {
        running.set(true);
        Runnable thread = () -> {
            try {
                logger.info("正在启动自动登录机器人任务.");
                for(AutoLoginObject.Accounts accounts : loadAutoLoginListVelocity()){
                    try {
                        AutoLoginObject.Password password = accounts.getPassword();
                        AutoLoginObject.Configuration configuration = accounts.getConfiguration();
                        long Account = accounts.getAccount();
                        if (Account <= 0) {
                            logger.warning("跳过无效的自动登录账号: " + Account);
                            continue;
                        }
                        String Password = password != null ? password.getValue() : null;
                        String protocol = configuration != null ? configuration.getProtocol() : null;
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
            } catch (IOException e){
                logger.warning("登录机器人时出现异常，原因: " + e);
            }
        };
        plugin.getServer().getScheduler().buildTask(plugin, thread).schedule();
    }

    @Override
    public void stopAutoLogin() {
        running.set(false);
    }

    @SuppressWarnings("ExtractMethodRecommender")
    @Override
    public synchronized boolean addAutoLoginBot(long Account, String Password, String Protocol){
        try {
            AutoLoginObject data = new AutoLoginObject();
            List<AutoLoginObject.Accounts> accounts = loadAutoLoginListVelocity();
            accounts.removeIf(bot -> bot.getAccount() == Account);

            // 新建用于添加进去的Map
            AutoLoginObject.Accounts account = new AutoLoginObject.Accounts();

            // account 节点
            account.setAccount(Account);

            // password 节点
            AutoLoginObject.Password password = new AutoLoginObject.Password();
            password.setKind("PLAIN");
            password.setValue(Password);
            account.setPassword(password);

            // configuration 节点
            AutoLoginObject.Configuration configuration = new AutoLoginObject.Configuration();
            configuration.setDevice("device.json");
            configuration.setProtocol(Protocol.toUpperCase(Locale.ROOT));
            account.setConfiguration(configuration);

            // 添加
            accounts.add(account);
            data.setAccounts(accounts);
            saveAtomically(data);
        } catch (Exception e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    @Override
    public synchronized boolean deleteAutoLoginBot(long Account){
        try {
            AutoLoginObject data = new AutoLoginObject();
            List<AutoLoginObject.Accounts> accounts = loadAutoLoginListVelocity();
            accounts.removeIf(bot -> bot.getAccount() == Account);
            data.setAccounts(accounts);
            saveAtomically(data);
        } catch (Exception e) {
            Utils.resolveException(e, logger, "保存自动登录文件时出现异常！");
            return false;
        }
        return true;
    }

    private static void saveAtomically(AutoLoginObject data) throws IOException {
        Yaml yaml = new Yaml(new SafeConstructor(new LoaderOptions()));
        Utils.writeStringAtomically(AutoLoginFile.toPath(), yaml.dumpAs(data, Tag.MAP, DumperOptions.FlowStyle.BLOCK));
    }
}