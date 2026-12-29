package me.dreamvoid.miraimc.internal;

import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.webapi.Info;
import me.dreamvoid.universalpluginupdater.BuildConstants;

import java.io.IOException;
import java.util.Map;

public class MiraiLoader {
    /**
     * 加载最新版 mirai 核心
     */
    public static void loadMiraiCore() {
        loadMiraiCore("latest");
    }

    public static String getStableVersion() {
        try {
            Info info = Info.get(false);
            if (info.mirai == null) {
                return "latest";
            }
            String mirai = info.mirai.getOrDefault("stable", "latest");

            try {
                int ver = Integer.parseInt(BuildConstants.VERSION_CODE);
                int temp = -1;

                for (Map.Entry<String, String> entry : info.mirai.entrySet()) {
                    if (entry.getKey().equalsIgnoreCase("stable")) {
                        continue;
                    }
                    int key;
                    try {
                        key = Integer.parseInt(entry.getKey());
                    } catch (NumberFormatException ignored) {
                        continue;
                    }
                    if (ver <= key && key > temp && entry.getValue() != null) {
                        mirai = entry.getValue();
                        temp = key;
                    }
                }
            } catch (Exception ignored) {
            }

            return mirai != null && !mirai.isBlank() ? mirai : "latest";
        } catch (IOException e) {
            Utils.getLogger().warning("无法获取稳定版本，回退到 latest. 原因: " + e);
            return "latest";
        }
    }


    /**
     * 加载指定版本的Mirai Core
     *
     * @param version 版本
     */
    public static void loadMiraiCore(String version) {
        try {
            String resolved = version;
            if (resolved == null || resolved.isBlank() || resolved.equalsIgnoreCase("latest")) {
                resolved = MiraiMC.getPlatform().getLibraryLoader().getLibraryVersion("net.mamoe", "mirai-core-all", MiraiMC.getConfig().General_MavenRepoUrl);
            }
            MiraiMC.getPlatform().getLibraryLoader().loadLibraryMaven(
                    "net.mamoe",
                    "mirai-core-all",
                    resolved,
                    MiraiMC.getConfig().General_MavenRepoUrl,
                    "-all.jar", // mirai 特性
                    Utils.getMiraiDir().toPath().resolve("libs"));
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
