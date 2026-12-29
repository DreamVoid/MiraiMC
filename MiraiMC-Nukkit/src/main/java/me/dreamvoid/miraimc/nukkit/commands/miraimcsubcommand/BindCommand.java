package me.dreamvoid.miraimc.nukkit.commands.miraimcsubcommand;

import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.utils.TextFormat;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.nukkit.commands.base.BaseSubCommand;

import java.util.UUID;

/**
 * @author LT_Name
 */
public class BindCommand extends BaseSubCommand {

    public BindCommand(String name) {
        super(name);
    }

    @Override
    public boolean canUser(CommandSender sender) {
        return sender.hasPermission("miraimc.command.miraimc.bind");
    }

    @Override
    public String[] getAliases() {
        return new String[0];
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (args.length >= 2) {
            switch (args[1].toLowerCase()) {
                case "add": {
                    if (args.length >= 4) {
                        long qqid;
                        try {
                            qqid = Long.parseLong(args[3]);
                        } catch (NumberFormatException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&c无效的QQ号！"));
                            break;
                        }
                        UUID uuid = plugin.getServer().getOfflinePlayer(args[2]).getUniqueId();
                        final long finalQqid = qqid;
                        plugin.runTaskAsync(() -> {
                            try {
                                MiraiMC.Bind.addBind(uuid, finalQqid);
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&a已添加绑定！")));
                            } catch (Exception e) {
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c添加绑定失败: " + e.getMessage())));
                            }
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /miraimc bind add <玩家名> <QQ号>"));
                    break;
                }
                case "removeplayer": {
                    if (args.length >= 3) {
                        UUID uuid = plugin.getServer().getOfflinePlayer(args[2]).getUniqueId();
                        plugin.runTaskAsync(() -> {
                            try {
                                MiraiMC.Bind.removeBind(uuid);
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&a已移除相应绑定！")));
                            } catch (Exception e) {
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c移除绑定失败: " + e.getMessage())));
                            }
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /miraimc bind removeplayer <玩家名>"));
                    break;
                }
                case "removeqq": {
                    if (args.length >= 3) {
                        long qqid;
                        try {
                            qqid = Long.parseLong(args[2]);
                        } catch (NumberFormatException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&c无效的QQ号！"));
                            break;
                        }
                        final long finalQqid = qqid;
                        plugin.runTaskAsync(() -> {
                            try {
                                MiraiMC.Bind.removeBind(finalQqid);
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&a已移除相应绑定！")));
                            } catch (Exception e) {
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c移除绑定失败: " + e.getMessage())));
                            }
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /miraimc bind removeqq <QQ号>"));
                    break;
                }
                case "getplayer": {
                    if (args.length >= 3) {
                        UUID uuid = plugin.getServer().getOfflinePlayer(args[2]).getUniqueId();
                        plugin.runTaskAsync(() -> {
                            try {
                                long qqId = MiraiMC.Bind.getBind(uuid);
                                plugin.runTask(() -> {
                                    if (qqId != 0) {
                                        sender.sendMessage(TextFormat.colorize('&', "&a绑定的QQ号：" + qqId));
                                    } else sender.sendMessage(TextFormat.colorize('&', "&c未找到符合条件的记录！"));
                                });
                            } catch (Exception e) {
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c查询绑定失败: " + e.getMessage())));
                            }
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /miraimc bind getplayer <玩家名>"));
                    break;
                }
                case "getqq": {
                    if (args.length >= 3) {
                        long qqid;
                        try {
                            qqid = Long.parseLong(args[2]);
                        } catch (NumberFormatException e) {
                            sender.sendMessage(TextFormat.colorize('&', "&c无效的QQ号！"));
                            break;
                        }
                        final long finalQqid = qqid;
                        plugin.runTaskAsync(() -> {
                            try {
                                UUID uuid = MiraiMC.Bind.getBind(finalQqid);
                                plugin.runTask(() -> {
                                    if (uuid != null) {
                                        cn.nukkit.IPlayer player = plugin.getServer().getOfflinePlayer(uuid);
                                        sender.sendMessage(TextFormat.colorize('&', "&a绑定的玩家名：" + (player.getName() != null ? player.getName() : uuid)));
                                    } else sender.sendMessage(TextFormat.colorize('&', "&c未找到符合条件的记录！"));
                                });
                            } catch (Exception e) {
                                plugin.runTask(() -> sender.sendMessage(TextFormat.colorize('&', "&c查询绑定失败: " + e.getMessage())));
                            }
                        });
                    } else
                        sender.sendMessage(TextFormat.colorize('&', "&c无效的参数！用法: /miraimc bind getqq <QQ号>"));
                    break;
                }
                default: {
                    sender.sendMessage(TextFormat.colorize('&', "&c未知或不完整的命令，请输入 /miraimc bind 查看帮助！"));
                    break;
                }
            }
        }
        return true;
    }

    @Override
    public CommandParameter[] getParameters() {
        //TODO
        return new CommandParameter[0];
    }
}
