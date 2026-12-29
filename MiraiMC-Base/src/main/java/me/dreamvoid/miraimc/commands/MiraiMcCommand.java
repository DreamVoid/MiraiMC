package me.dreamvoid.miraimc.commands;

import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.Utils;

import java.text.MessageFormat;
import java.util.Arrays;
import java.util.UUID;

public class MiraiMcCommand implements ICommandExecutor {

    private static UUID lookupPlayerUUID(String name) {
        try {
            return MiraiMC.getPlatform().getPlayerUUID(name);
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public boolean onCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(MessageFormat.format("This server is running {0} version {1} by {2}", MiraiMC.getPlatform().getPluginName(), MiraiMC.getPlatform().getPluginVersion(), String.join(", ", MiraiMC.getPlatform().getAuthors())));
            return false;
        }

        switch (args[0].toLowerCase()) {
            case "reload": {
                if (sender.hasPermission("miraimc.command.miraimc.reload")) {
                    try {
                        MiraiMC.getConfig().loadConfig();
                        sender.sendMessage("&a配置文件已经重新加载，部分配置可能需要重新启动服务器才能生效！");
                    } catch (Exception e) {
                        Utils.resolveException(e, Utils.getLogger(), "加载配置文件时出现问题！");
                        sender.sendMessage("&c重新加载配置文件时出现问题，请查看控制台了解更多信息！");
                    }
                } else sender.sendMessage("&c你没有足够的权限使用此命令！");
                break;
            }
            case "bind": {
                if (sender.hasPermission("miraimc.command.miraimc.bind")) {
                    if (args.length >= 2) {
                        switch (args[1].toLowerCase()) {
                            case "add": {
                                if (args.length >= 4) {
                                    Long qqid = Utils.parseLongOrNull(args[3]);
                                    if (qqid == null) {
                                        sender.sendMessage("&c无效的QQ号！");
                                        break;
                                    }
                                    UUID uuid = lookupPlayerUUID(args[2]);
                                    if (uuid == null) {
                                        sender.sendMessage("&c找不到指定的玩家，请确认玩家在线或名称正确！");
                                        break;
                                    }
                                    final long account = qqid;
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        try {
                                            MiraiMC.Bind.addBind(uuid, account);
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&a已添加绑定！"));
                                        } catch (Exception e) {
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c添加绑定失败: " + e.getMessage()));
                                        }
                                    });
                                } else
                                    sender.sendMessage("&c无效的参数！用法: /miraimc bind add <玩家名> <QQ号>");
                                break;
                            }
                            case "removeplayer": {
                                if (args.length >= 3) {
                                    UUID uuid = lookupPlayerUUID(args[2]);
                                    if (uuid == null) {
                                        sender.sendMessage("&c找不到指定的玩家，请确认玩家在线或名称正确！");
                                        break;
                                    }
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        try {
                                            MiraiMC.Bind.removeBind(uuid);
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&a已移除相应绑定！"));
                                        } catch (Exception e) {
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c移除绑定失败: " + e.getMessage()));
                                        }
                                    });
                                } else
                                    sender.sendMessage("&c无效的参数！用法: /miraimc bind removeplayer <玩家名>");
                                break;
                            }
                            case "removeqq": {
                                if (args.length >= 3) {
                                    Long qqid = Utils.parseLongOrNull(args[2]);
                                    if (qqid == null) {
                                        sender.sendMessage("&c无效的QQ号！");
                                        break;
                                    }
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        try {
                                            MiraiMC.Bind.removeBind(qqid);
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&a已移除相应绑定！"));
                                        } catch (Exception e) {
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c移除绑定失败: " + e.getMessage()));
                                        }
                                    });
                                } else
                                    sender.sendMessage("&c无效的参数！用法: /miraimc bind removeqq <QQ号>");
                                break;
                            }
                            case "getplayer": {
                                if (args.length >= 3) {
                                    UUID uuid = lookupPlayerUUID(args[2]);
                                    if (uuid == null) {
                                        sender.sendMessage("&c找不到指定的玩家，请确认玩家在线或名称正确！");
                                        break;
                                    }
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        try {
                                            long qqId = MiraiMC.Bind.getBind(uuid);
                                            MiraiMC.getPlatform().runTask(() -> {
                                                if (qqId != 0) {
                                                    sender.sendMessage("&a绑定的QQ号：" + qqId);
                                                } else {
                                                    sender.sendMessage("&c未找到符合条件的记录！");
                                                }
                                            });
                                        } catch (Exception e) {
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c查询绑定失败: " + e.getMessage()));
                                        }
                                    });
                                } else
                                    sender.sendMessage("&c无效的参数！用法: /miraimc bind getplayer <玩家名>");
                                break;
                            }
                            case "getqq": {
                                if (args.length >= 3) {
                                    Long qqid = Utils.parseLongOrNull(args[2]);
                                    if (qqid == null) {
                                        sender.sendMessage("&c无效的QQ号！");
                                        break;
                                    }
                                    MiraiMC.getPlatform().runTaskAsync(() -> {
                                        try {
                                            UUID uuid = MiraiMC.Bind.getBind(qqid);
                                            MiraiMC.getPlatform().runTask(() -> {
                                                if (uuid != null) {
                                                    String name = MiraiMC.getPlatform().getPlayerName(uuid);
                                                    sender.sendMessage("&a绑定的玩家名：" + (name != null ? name : uuid.toString()));
                                                } else {
                                                    sender.sendMessage("&c未找到符合条件的记录！");
                                                }
                                            });
                                        } catch (Exception e) {
                                            MiraiMC.getPlatform().runTask(() -> sender.sendMessage("&c查询绑定失败: " + e.getMessage()));
                                        }
                                    });
                                } else
                                    sender.sendMessage("&c无效的参数！用法: /miraimc bind getqq <QQ号>");
                                break;
                            }
                            default: {
                                sender.sendMessage("&c未知或不完整的命令，请输入 /miraimc help 查看帮助！");
                                break;
                            }
                        }
                    } else {
                        Arrays.asList(
                                "&6&lMiraiMC&r &b插件帮助菜单&r &a玩家绑定",
                                "&6/miraimc bind add <玩家名> <QQ号>:&r 为玩家和QQ号添加绑定",
                                "&6/miraimc bind getplayer <玩家名>:&r 获取指定玩家名绑定的QQ号",
                                "&6/miraimc bind getqq <QQ号>:&r 获取指定QQ号绑定的玩家名",
                                "&6/miraimc bind removeplayer <玩家名>:&r 删除一个玩家的绑定",
                                "&6/miraimc bind removeqq <QQ号>:&r 删除一个QQ号的绑定"
                        ).forEach(sender::sendMessage);
                    }
                } else sender.sendMessage("&c你没有足够的权限使用此命令！");
                break;
            }
            case "help": {
                Arrays.asList(
                        "&6&lMiraiMC&r &b插件帮助菜单",
                        "&6/miraimc bind:&r 玩家绑定帮助菜单",
                        "&6/miraimc reload:&r 重新加载插件"
                ).forEach(sender::sendMessage);
                break;
            }
            default: {
                sender.sendMessage("&c未知或不完整的命令，请输入 /miraimc help 查看帮助！");
                break;
            }
        }
        return true;
    }
}
