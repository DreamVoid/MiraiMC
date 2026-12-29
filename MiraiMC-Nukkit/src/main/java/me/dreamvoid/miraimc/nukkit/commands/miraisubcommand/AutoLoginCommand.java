package me.dreamvoid.miraimc.nukkit.commands.miraisubcommand;

import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.utils.TextFormat;
import me.dreamvoid.miraimc.nukkit.MiraiAutoLogin;
import me.dreamvoid.miraimc.nukkit.commands.base.BaseSubCommand;
import net.mamoe.mirai.utils.BotConfiguration;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * @author LT_Name
 */
public class AutoLoginCommand extends BaseSubCommand {

    private final MiraiAutoLogin MiraiAutoLogin = me.dreamvoid.miraimc.nukkit.MiraiAutoLogin.instance;

    public AutoLoginCommand(String name) {
        super(name);
    }

    @Override
    public boolean canUser(CommandSender sender) {
        return sender.hasPermission("miraimc.command.mirai.autologin");
    }

    @Override
    public String[] getAliases() {
        return new String[0];
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (args.length >= 2) {
            switch (args[1]) {
                case "add": {
                    if (args.length >= 4) {
                        long account;
                        try {
                            account = Long.parseLong(args[2]);
                        } catch (NumberFormatException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&c无效的账号！"));
                            break;
                        }
                        String protocol = args.length == 5 ? args[4] : "ANDROID_PHONE";
                        try {
                            BotConfiguration.MiraiProtocol.valueOf(protocol.toUpperCase(Locale.ROOT));
                        } catch (IllegalArgumentException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&e无效的协议类型，请检查输入！"));
                            break;
                        }
                        final String password = args[3];
                        plugin.runTaskAsync(() -> {
                            boolean result = MiraiAutoLogin.addAutoLoginBot(account, password, protocol);
                            plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', result ? "&a新的自动登录机器人添加成功！" : "&c新的自动登录机器人添加失败，请检查控制台错误输出！")));
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /mirai autologin add <账号> <密码> [协议]"));
                    break;
                }
                case "remove": {
                    if (args.length >= 3) {
                        long account;
                        try {
                            account = Long.parseLong(args[2]);
                        } catch (NumberFormatException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&c无效的账号！"));
                            break;
                        }
                        plugin.runTaskAsync(() -> {
                            boolean result = MiraiAutoLogin.deleteAutoLoginBot(account);
                            plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', result ? "&a删除自动登录机器人成功！" : "&c删除自动登录机器人失败，请检查控制台错误输出！")));
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /mirai autologin remove <账号>"));
                    break;
                }
                case "list": {
                    plugin.runTaskAsync(() -> {
                        try {
                            List<Map<?, ?>> list = MiraiAutoLogin.loadAutoLoginList();
                            plugin.runTask(() -> {
                                sender.sendMessage(TextFormat.colorize('&', "&a存在的自动登录机器人: "));
                                for (Map<?, ?> bots : list) {
                                    sender.sendMessage(TextFormat.colorize('&', "&b" + bots.get("account")));
                                }
                            });
                        } catch (Exception e) {
                            plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c执行自动登录命令时出现异常: " + e)));
                        }
                    });
                    break;
                }
                default: {
                    sender.sendMessage(TextFormat.colorize('&', "&c未知或不完整的命令，请输入 /mirai help 查看帮助！"));
                    break;
                }
            }
        } else sender.sendMessage(TextFormat.colorize('&', "&c未知或不完整的命令，请输入 /mirai help 查看帮助！"));

        return false;
    }

    @Override
    public CommandParameter[] getParameters() {
        return new CommandParameter[0];
    }
}
