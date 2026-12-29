package me.dreamvoid.miraimc.commands;

import me.dreamvoid.miraimc.interfaces.IMiraiAutoLogin;
import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.Utils;
import net.mamoe.mirai.Bot;
import net.mamoe.mirai.utils.BotConfiguration;

import java.io.File;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

public class MiraiCommand implements ICommandExecutor {
    private final IMiraiAutoLogin MiraiAutoLogin = MiraiMC.getPlatform().getAutoLogin();

    @Override
    public boolean onCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(MessageFormat.format("This server is running {0} version {1} by {2}", MiraiMC.getPlatform().getPluginName(), MiraiMC.getPlatform().getPluginVersion(), String.join(", ", MiraiMC.getPlatform().getAuthors())));
            return false;
        }

        switch (args[0].toLowerCase()) {
            case "login": {
                if (sender.hasPermission("miraimc.command.mirai.login")) {
                    if (args.length >= 3) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        if (account == null) {
                            sender.sendMessage("&c无效的账号！");
                            break;
                        }
                        BotConfiguration.MiraiProtocol protocol = BotConfiguration.MiraiProtocol.ANDROID_PHONE;
                        if (args.length > 3) {
                            try {
                                protocol = BotConfiguration.MiraiProtocol.valueOf(args[3].toUpperCase(java.util.Locale.ROOT));
                            } catch (IllegalArgumentException ignored) {
                                sender.sendMessage("&e无效的协议类型，请检查输入！");
                                sender.sendMessage("&e可用的协议类型: " + MiraiBot.getAvailableProtocol().toString().replace("[", "").replace("]", ""));
                                break;
                            }
                        }
                        final long accountId = account;
                        final BotConfiguration.MiraiProtocol finalProtocol = protocol;
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                MiraiBot.doBotLogin(accountId, args[2], finalProtocol);
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c登录机器人时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai login <账号> <密码> [协议]");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "logout": {
                if (sender.hasPermission("miraimc.command.mirai.logout")) {
                    if (args.length >= 2) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        if (account == null) {
                            sender.sendMessage("&c无效的账号！");
                            break;
                        }
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                MiraiBot.getBot(account).close();
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&a已退出指定机器人！"));
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c指定的机器人不存在！"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c退出机器人时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai logout <账号>");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "sendgroupmessage": {
                if (sender.hasPermission("miraimc.command.mirai.sendgroupmessage")) {
                    if (args.length >= 4) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        Long groupId = Utils.parseLongOrNull(args[2]);
                        if (account == null || groupId == null) {
                            sender.sendMessage("&c无效的参数！用法: /mirai sendgroupmessage <账号> <群号> <消息>");
                            break;
                        }
                        StringBuilder message = new StringBuilder();
                        for (int i = 3; i < args.length; i++) {
                            if (i > 3) message.append(' ');
                            message.append(args[i]);
                        }
                        String text = message.toString().replace("\\n", System.lineSeparator());
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                MiraiBot.getBot(account).getGroup(groupId).sendMessageMirai(text);
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c指定的机器人不存在！"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c发送群消息时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai sendgroupmessage <账号> <群号> <消息>");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "sendfriendmessage": {
                if (sender.hasPermission("miraimc.command.mirai.sendfriendmessage")) {
                    if (args.length >= 4) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        Long friendId = Utils.parseLongOrNull(args[2]);
                        if (account == null || friendId == null) {
                            sender.sendMessage("&c无效的参数！用法: /mirai sendfriendmessage <账号> <好友> <消息>");
                            break;
                        }
                        StringBuilder message = new StringBuilder();
                        for (int i = 3; i < args.length; i++) {
                            if (i > 3) message.append(' ');
                            message.append(args[i]);
                        }
                        String text = message.toString().replace("\\n", System.lineSeparator());
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                MiraiBot.getBot(account).getFriend(friendId).sendMessageMirai(text);
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c指定的机器人不存在！"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c发送好友消息时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai sendfriendmessage <账号> <好友> <消息>");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "sendfriendnudge": {
                if (sender.hasPermission("miraimc.command.mirai.sendfriendnudge")) {
                    if (args.length >= 3) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        Long friendId = Utils.parseLongOrNull(args[2]);
                        if (account == null || friendId == null) {
                            sender.sendMessage("&c无效的参数！用法: /mirai sendfriendnudge <账号> <好友>");
                            break;
                        }
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                MiraiBot.getBot(account).getFriend(friendId).nudge();
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c指定的机器人不存在！"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c发送戳一戳时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai sendfriendnudge <账号> <好友>");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "list": {
                if (sender.hasPermission("miraimc.command.mirai.list")) {
                    sender.sendMessage("&a存在的机器人: ");
                    MiraiBot.getOnlineBots().forEach(bots -> {
                        Bot bot = Bot.getInstanceOrNull(bots);
                        if (bot == null) return;
                        if (bot.isOnline()) {
                            sender.sendMessage("&b" + bot.getId() + "&r &7-&r &6" + bot.getNick());
                        } else {
                            sender.sendMessage("&b" + bot.getId() + "&r &7-&r &c离线");
                        }
                    });
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "checkonline": {
                if (sender.hasPermission("miraimc.command.mirai.checkonline")) {
                    if (args.length >= 2) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        if (account == null) {
                            sender.sendMessage("&c无效的账号！");
                            break;
                        }
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                boolean online = MiraiBot.getBot(account).isOnline();
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage(online ? "&a当前机器人在线" : "&e当前机器人不在线"));
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&e当前机器人不存在"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c检查机器人状态时出现异常: " + e.getMessage()));
                            }
                        });
                    } else {
                        sender.sendMessage("&c无效的参数！用法: /mirai checkonline <账号>");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "autologin": {
                if (sender.hasPermission("miraimc.command.mirai.autologin")) {
                    if (MiraiAutoLogin == null) {
                        sender.sendMessage("&c自动登录模块尚未初始化！");
                        break;
                    }
                    if (args.length >= 2) {
                        switch (args[1]) {
                            case "add": {
                                if (args.length >= 4) {
                                    Long account = Utils.parseLongOrNull(args[2]);
                                    if (account == null) {
                                        sender.sendMessage("&c无效的账号！");
                                        break;
                                    }
                                    String protocol = args.length >= 5 ? args[4] : "ANDROID_PHONE";
                                    try {
                                        BotConfiguration.MiraiProtocol.valueOf(protocol.toUpperCase(java.util.Locale.ROOT));
                                    } catch (IllegalArgumentException e) {
                                        sender.sendMessage("&e无效的协议类型，请检查输入！");
                                        break;
                                    }
                                    final long accountId = account;
                                    final String password = args[3];
                                    final String finalProtocol = protocol;
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        boolean result = MiraiAutoLogin.addAutoLoginBot(accountId, password, finalProtocol);
                                        MiraiMC.getPlatform().runTask(() -> sender.sendMessage(result ? "&a新的自动登录机器人添加成功！" : "&c新的自动登录机器人添加失败，请检查控制台错误输出！"));
                                    });
                                } else {
                                    sender.sendMessage("&c无效的参数！用法: /mirai autologin add <账号> <密码> [协议]");
                                }
                                break;
                            }
                            case "remove": {
                                if (args.length >= 3) {
                                    Long account = Utils.parseLongOrNull(args[2]);
                                    if (account == null) {
                                        sender.sendMessage("&c无效的账号！");
                                        break;
                                    }
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        boolean result = MiraiAutoLogin.deleteAutoLoginBot(account);
                                        MiraiMC.getPlatform().runTask(() -> sender.sendMessage(result ? "&a删除自动登录机器人成功！" : "&c删除自动登录机器人失败，请检查控制台错误输出！"));
                                    });
                                } else {
                                    sender.sendMessage("&c无效的参数！用法: /mirai autologin remove <账号>");
                                }
                                break;
                            }
                            case "list": {
                                MiraiMC.getPlatform().runTaskAsync(() -> {
                                    try {
                                        List<Map<?, ?>> AutoLoginBotList = MiraiAutoLogin.loadAutoLoginList();
                                        MiraiMC.getPlatform().runTask(() -> {
                                            sender.sendMessage("&a存在的自动登录机器人: ");
                                            for (Map<?, ?> bots : AutoLoginBotList) {
                                                sender.sendMessage("&b" + bots.get("account"));
                                            }
                                        });
                                    } catch (Exception e) {
                                        MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c执行自动登录命令时出现异常，原因: " + e));
                                    }
                                });
                                break;
                            }
                            default: {
                                sender.sendMessage("&c未知或不完整的命令，请输入 /mirai help 查看帮助！");
                                break;
                            }
                        }
                    } else {
                        sender.sendMessage("&c未知或不完整的命令，请输入 /mirai help 查看帮助！");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "uploadimage": {
                if (sender.hasPermission("miraimc.command.mirai.uploadimage")) {
                    if (args.length >= 3) {
                        Long account = Utils.parseLongOrNull(args[1]);
                        if (account == null) {
                            sender.sendMessage("&c无效的账号！");
                            break;
                        }
                        File ImageDir = new File(MiraiMC.getConfig().PluginDir, "images");
                        if (!ImageDir.exists() && !ImageDir.mkdir()) {
                            sender.sendMessage("&c图片文件夹创建失败，是否有目录的读写权限？");
                            break;
                        }

                        File image;
                        try {
                            image = Utils.resolveImageFile(ImageDir, args[2]);
                        } catch (IOException e) {
                            sender.sendMessage("&c指定的图片文件不存在或路径无效！");
                            break;
                        }

                        final long accountId = account;
                        final File finalImage = image;
                        MiraiMC.getPlatform().runTaskAsync(() -> {
                            try {
                                String imageId = MiraiBot.getBot(accountId).uploadImage(finalImage);
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&a图片上传成功，可使用Mirai Code发送图片：[mirai:image:" + imageId + "]"));
                            } catch (NoSuchElementException e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c指定的机器人不存在！"));
                            } catch (Exception e) {
                                MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c上传图片时出现异常: " + e));
                            }
                        });

                    } else {
                        sender.sendMessage("&c未知或不完整的命令，请输入 /mirai help 查看帮助！");
                    }
                } else {
                    sender.sendMessage("&c你没有足够的权限使用此命令！");
                }
                break;
            }
            case "help": {
                Arrays.asList(
                        "&6&lMiraiMC&r &b机器人帮助菜单",
                        "&6/mirai login <账号> <密码> [协议]:&r 登录一个机器人",
                        "&6/mirai logout <账号>:&r 退出一个机器人",
                        "&6/mirai list:&r 查看当前存在的机器人",
                        "&6/mirai sendfriendmessage <账号> <好友> <消息>:&r 向指定好友发送私聊消息",
                        "&6/mirai sendgroupmessage <账号> <群号> <消息>:&r 向指定群发送群聊消息",
                        "&6/mirai sendfriendnudge <账号> <好友>:&r 向指定好友发送戳一戳",
                        "&6/mirai uploadimage <账号> <图片文件名>:&r 上传指定图片",
                        "&6/mirai checkonline <账号>:&r 检查指定的机器人是否在线",
                        "&6/mirai autologin add <账号> <密码> [协议]:&r 添加一个自动登录账号",
                        "&6/mirai autologin list:&r 查看自动登录账号列表",
                        "&6/mirai autologin remove <账号>:&r 删除一个自动登录账号"
                ).forEach(sender::sendMessage);
                break;
            }
            default: {
                sender.sendMessage("&c未知或不完整的命令，请输入 /mirai help 查看帮助！");
                break;
            }
        }
        return true;
    }
}
