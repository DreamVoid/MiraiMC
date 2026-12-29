package me.dreamvoid.miraimc.internal.webapi;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.miraimc.internal.Utils;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;

public final class Info {
    private static volatile Info INSTANCE = null;
    /**
     * 最后更新时间戳
     */
    public final long lastUpdate;

    private Info() {
        lastUpdate = System.currentTimeMillis();
    }

    /**
     * MiraiMC 版本对应的 mirai 版本映射表
     */
    @SerializedName("mirai")
    @Expose
    public HashMap<String, String> mirai;
    /**
     * 公告板信息
     */
    @SerializedName("announcement")
    @Expose
    public List<String> announcement;
    /**
     * 可用的 API 地址列表
     */
    @SerializedName("apis")
    @Expose
    public List<String> apis;

    public static Info get(boolean force) throws IOException {
        return get(Collections.singletonList("https://api.miraimc.dreamvoid.me/"), true, force);
    }

    /**
     * @param apis       API 列表
     * @param localCache 使用本地缓存
     * @param force      强制更新
     * @return {@link Info} 实例
     * @throws IOException 所有 API 请求失败时抛出
     */
    public static Info get(List<String> apis, boolean localCache, boolean force) throws IOException {
        // 第一次检查，避免大多数调用进入同步块（提升性能）
        if ((INSTANCE != null) && !force && ((System.currentTimeMillis() - INSTANCE.lastUpdate) < MiraiMC.getConfig().General_WebAPITimeout)) {
            return INSTANCE;
        }

        synchronized (Info.class) {
            if ((INSTANCE != null) && !force && ((System.currentTimeMillis() - INSTANCE.lastUpdate) < MiraiMC.getConfig().General_WebAPITimeout)) {
                return INSTANCE;
            }

            List<String> list = new ArrayList<>(apis);
            File CacheDir = new File(MiraiMC.getConfig().PluginDir, "cache");
            if (!CacheDir.exists() && !CacheDir.mkdirs() && !CacheDir.isDirectory())
                throw new RuntimeException("无法创建文件夹 " + CacheDir.getPath());
            File cache = new File(CacheDir, "apis.json");

            if (localCache) {
                try {
                    if (!cache.exists()) {
                        try (InputStream in = Info.class.getResourceAsStream("/apis.json")) {
                            if (in != null) {
                                Files.copy(in, cache.toPath());
                            }
                        }
                    }
                    if (cache.exists()) {
                        try (FileReader reader = new FileReader(cache, StandardCharsets.UTF_8)) {
                            String[] localString = new Gson().fromJson(reader, String[].class);
                            if (localString != null) {
                                List<String> local = new ArrayList<>(Arrays.asList(localString));
                                local.removeAll(list);
                                list.addAll(local);
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            Info candidate = null;
            for (String s : list) {
                if (s == null || s.isBlank()) continue;
                if (!s.endsWith("/")) s += "/";
                try {
                    Info parsed = new GsonBuilder().excludeFieldsWithoutExposeAnnotation().create().fromJson(Utils.Http.get(s + "info.json"), Info.class);
                    if (parsed == null || parsed.apis == null || parsed.apis.isEmpty()) {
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
                try {
                    Utils.writeStringAtomically(cache.toPath(), new Gson().toJson(candidate.apis.toArray(), String[].class));
                } catch (Exception e) {
                    Utils.getLogger().warning("保存 API 缓存时出现异常: " + e);
                }
                return candidate;
            } else {
                throw new IOException("所有API均请求失败，请检查您的互联网连接！");
            }
        }
    }
}
