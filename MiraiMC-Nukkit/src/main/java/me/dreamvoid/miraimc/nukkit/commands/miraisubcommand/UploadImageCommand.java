package me.dreamvoid.miraimc.nukkit.commands.miraisubcommand;

import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParamType;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.utils.TextFormat;
import me.dreamvoid.miraimc.api.MiraiBot;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.Utils;
import me.dreamvoid.miraimc.nukkit.commands.base.BaseSubCommand;

import java.io.File;
import java.io.IOException;
import java.util.NoSuchElementException;

public class UploadImageCommand extends BaseSubCommand {
    public UploadImageCommand(String name) {
        super(name);
    }

    @Override
    public boolean canUser(CommandSender sender) {
        return sender.hasPermission("miraimc.command.mirai.uploadimage");
    }

    @Override
    public String[] getAliases() {
        return new String[0];
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (args.length >= 3) {
            File ImageDir = new File(MiraiMC.getConfig().PluginDir, "images");
            if (!ImageDir.exists() && !ImageDir.mkdir()) {
                sender.sendMessage(TextFormat.colorize('&', "&c图片文件夹创建失败，是否有目录的读写权限？"));
                return true;
            }
            File image;
            try {
                image = Utils.resolveImageFile(ImageDir, args[2]);
            } catch (IOException e) {
                sender.sendMessage(TextFormat.colorize('&', "&c指定的图片文件不存在或路径无效！"));
                return true;
            }

            try {
                sender.sendMessage(TextFormat.colorize('&', "&a图片上传成功，可使用Mirai Code发送图片：[mirai:image:" + MiraiBot.getBot(Long.parseLong(args[1])).uploadImage(image)) + "]");
            } catch (NoSuchElementException e) {
                sender.sendMessage(TextFormat.colorize('&', "&c指定的机器人不存在！"));
                return true;
            } catch (NumberFormatException e) {
                sender.sendMessage(TextFormat.colorize('&', "&c无效的机器人账号！"));
                return true;
            } catch (IOException e) {
                sender.sendMessage(TextFormat.colorize('&', "&c上传文件时出现异常: " + e));
                return true;
            }

        } else sender.sendMessage(TextFormat.colorize('&', "&c未知或不完整的命令，请输入 /mirai help 查看帮助！"));

        return false;
    }

    @Override
    public CommandParameter[] getParameters() {
        return new CommandParameter[]{
                CommandParameter.newType("账号", CommandParamType.INT),
                CommandParameter.newType("图片文件", CommandParamType.TEXT),
        };
    }

}
