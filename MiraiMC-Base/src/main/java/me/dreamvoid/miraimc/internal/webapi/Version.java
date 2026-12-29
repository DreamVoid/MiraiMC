package me.dreamvoid.miraimc.internal.webapi;

import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.Utils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public final class Version {
    private static volatile Version INSTANCE;
    /**
     * 最后更新时间戳
     */
    public final long lastUpdate;

    private Version() {
        lastUpdate = System.currentTimeMillis();
    }

    /**
     * 最新版本名称
     */
    @SerializedName("latest")
    @Expose
    public String latest;
    /**
     * 最新不稳定版本名称
     */
    @SerializedName(value = "latest-pre", alternate = {"latest-unstable"})
    @Expose
    public String latestUnstable;
    /**
     * 版本号映射表
     */
    @SerializedName("versions")
    @Expose
    public HashMap<String, Integer> versions;
    /**
     * 停止支持的版本号列表
     */
    @SerializedName("unsupported")
    @Expose
    public Integer unsupported;

    public static Version get(boolean force) throws IOException {
        if (INSTANCE != null && !force && ((System.currentTimeMillis() - INSTANCE.lastUpdate) < MiraiMC.getConfig().General_WebAPITimeout)) {
            return INSTANCE;
        }

        synchronized (Version.class) {
            if (INSTANCE != null && !force && ((System.currentTimeMillis() - INSTANCE.lastUpdate) < MiraiMC.getConfig().General_WebAPITimeout)) {
                return INSTANCE;
            }

            Info info = Info.get(false);
            List<String> list = info.apis != null ? new ArrayList<>(info.apis) : new ArrayList<>();
            Version candidate = null;

            for (String s : list) {
                if (s == null || s.isBlank()) continue;
                if (!s.endsWith("/")) s += "/";
                try {
                    Version parsed = new GsonBuilder().excludeFieldsWithoutExposeAnnotation().create().fromJson(Utils.Http.get(s + "version.json"), Version.class);
                    if (parsed == null || parsed.latest == null || parsed.versions == null || parsed.unsupported == null) {
                        Utils.getLogger().warning(s + " - 返回内容无效");
                        continue;
                    }
                    candidate = parsed;
                    break;
                } catch (Exception e) {
                    Utils.getLogger().warning(s + " - " + e);
                }
            }

            if (candidate != null) {
                INSTANCE = candidate;
                return candidate;
            } else {
                throw new IOException("所有API均请求失败，请检查您的互联网连接！");
            }
        }
    }
}
