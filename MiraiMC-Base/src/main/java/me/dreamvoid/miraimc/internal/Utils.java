package me.dreamvoid.miraimc.internal;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import me.dreamvoid.miraimc.api.MiraiMC;
import me.dreamvoid.universalpluginupdater.BuildConstants;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Arrays;
import java.util.logging.Logger;

public final class Utils {
    static {
        Logger logger = Logger.getLogger("MiraiMC Preload Checker");
        // 此处放置插件自检代码
        if (!Boolean.getBoolean("MiraiMC.StandWithNpp") && System.getProperty("os.name").toLowerCase().contains("windows") && findProcess("notepad++.exe")) {
            Arrays.asList("========================================",
                    "喜欢用Notepad++，拦不住的", "建议使用 Visual Studio Code 或 Sublime",
                    "VSCode: https://code.visualstudio.com/",
                    "Sublime: https://www.sublimetext.com/",
                    "不要向MiraiMC作者寻求任何帮助。",
                    "进程将在20秒后继续运行",
                    "========================================").forEach(logger::severe);
            try {
                Thread.sleep(20000);
            } catch (InterruptedException ignored) {
            }
        }
        if (Boolean.getBoolean("MiraiMC.StandWithNpp")) {
            logger.severe("不要向MiraiMC作者寻求任何帮助。");
        }

        if (findClass("cpw.mods.modlauncher.Launcher") || findClass("net.minecraftforge.server.console.TerminalHandler")) { // 抛弃Forge用户，别问为什么
            logger.severe("任何Forge服务端均不受MiraiMC支持，请尽量更换其他服务端使用！");
            logger.severe("作者不会处理任何使用了Forge服务端导致的问题。");
            logger.severe("兼容性报告: https://docs.miraimc.dreamvoid.me/troubleshoot/compatibility-report");
        }
    }

    @SuppressWarnings("SameParameterValue")
    private static boolean findProcess(String processName) {
        BufferedReader bufferedReader = null;
        try {
            Process proc = Runtime.getRuntime().exec(new String[]{"tasklist", "/FI", "\"IMAGENAME", "eq", processName, "\""});
            bufferedReader = new BufferedReader(new InputStreamReader(proc.getInputStream()));
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                if (line.contains(processName)) {
                    return true;
                }
            }
            return false;
        } catch (Exception ex) {
            return false;
        } finally {
            if (bufferedReader != null) {
                try {
                    bufferedReader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    public static boolean findClass(String className) {
        try {
            Class.forName(className);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static Logger logger;
    private static ClassLoader classLoader;

    public static boolean isDebugMode() {
        return Boolean.getBoolean("MiraiMC.debug");
    }

    public static void setLogger(Logger logger) {
        Utils.logger = logger;
    }

    public static Logger getLogger() {
        return logger;
    }

    public static void setClassLoader(ClassLoader classLoader) {
        Utils.classLoader = classLoader;
        if (isDebugMode() && logger != null && classLoader != null) {
            ClassLoader parent = classLoader.getParent();
            logger.info("ClassLoader parent: " + (parent != null ? parent.getClass().getName() : "null"));
            if (classLoader instanceof URLClassLoader urlClassLoader) {
                logger.info((classLoader) + "is an instance of URLClassLoader.");
                logger.info("Paths: ");
                Arrays.stream(urlClassLoader.getURLs()).forEach(u -> logger.info("- " + u.getPath()));
            } else {
                logger.info((classLoader) + "is NOT an instance of URLClassLoader.");
            }
        }
    }

    public static ClassLoader getClassLoader() {
        return classLoader;
    }

    public static File resolveImageFile(File imageDir, String input) throws IOException {
        Path base = imageDir.toPath().toAbsolutePath().normalize();
        Path relative;
        try {
            relative = Path.of(input);
        } catch (InvalidPathException e) {
            throw new IOException("无效的图片文件名", e);
        }
        if (relative.isAbsolute()) {
            throw new IOException("不允许使用绝对路径");
        }
        Path target = base.resolve(relative).normalize();
        if (!target.startsWith(base)) {
            throw new IOException("文件路径超出允许范围");
        }
        Path realBase = base.toRealPath();
        Path realTarget = target.toRealPath();
        if (!realTarget.startsWith(realBase) || !Files.isRegularFile(realTarget)) {
            throw new IOException("指定的图片文件不存在");
        }
        return realTarget.toFile();
    }

    public static Long parseLongOrNull(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Http 相关实用类
     */
    public static final class Http {
        private static HttpURLConnection openConnection(String url) throws IOException {
            URL obj = new URL(url.replace(" ", "%20"));
            HttpURLConnection connection = (HttpURLConnection) obj.openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(10000);
            connection.setRequestProperty("User-Agent", String.format("MiraiMC/%s (%s; Java %s)", BuildConstants.VERSION, System.getProperty("os.name"), Utils.getJavaVersion()));
            return connection;
        }

        /**
         * 发送HTTP GET请求
         *
         * @param url URL 链接
         * @return 远程服务器返回内容
         * @throws IOException 出现任何连接问题时抛出
         */
        public static String get(String url) throws IOException {
            HttpURLConnection connection = openConnection(url);
            try {
                connection.setDoInput(true);
                connection.setRequestMethod("GET");
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String data = br.readLine();
                    while (data != null) {
                        sb.append(data).append(System.lineSeparator());
                        data = br.readLine();
                    }
                }
                return sb.toString();
            } finally {
                connection.disconnect();
            }
        }

        /**
         * 发送HTTP POST请求
         *
         * @param json Gson对象
         * @param url  链接
         * @return 远程服务器返回内容
         */
        public static String post(JsonObject json, String url) throws IOException {
            HttpURLConnection connection = openConnection(url);
            try {
                connection.setDoInput(true);
                connection.setDoOutput(true);
                connection.setRequestMethod("POST");
                connection.setRequestProperty("Content-Type", "application/json");

                try (DataOutputStream os = new DataOutputStream(connection.getOutputStream())) {
                    os.write(new Gson().toJson(json).getBytes(StandardCharsets.UTF_8));
                }

                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                    String data = br.readLine();
                    while (data != null) {
                        sb.append(data).append(System.lineSeparator());
                        data = br.readLine();
                    }
                }
                return sb.toString();
            } finally {
                connection.disconnect();
            }
        }

        /**
         * 下载一个文件，覆盖已存在的文件
         *
         * @param url      链接
         * @param saveFile 将要保存到的文件
         */
        public static void download(String url, File saveFile) throws IOException {
            HttpURLConnection connection = openConnection(url);
            try {
                connection.setRequestMethod("GET");
                try (InputStream inputStream = connection.getInputStream()) {
                    logger.info("正在下载 " + url);
                    Files.copy(inputStream, saveFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                connection.disconnect();
            }
        }
    }

    /**
     * 解析 mirai 工作目录
     *
     * @return mirai 工作目录
     */
    @NotNull
    public static File getMiraiDir() {
        return MiraiMC.getConfig().General_MiraiWorkingDir.equals("default") ? new File(MiraiMC.getConfig().PluginDir, "MiraiBot") : new File(MiraiMC.getConfig().General_MiraiWorkingDir);
    }

    /**
     * 将目录权限收紧为仅当前用户可访问（非 POSIX 平台尽力而为）。
     *
     * @param dir 目录路径
     */
    public static void secureDirectory(Path dir) {
        try {
            Files.createDirectories(dir);
            try {
                Files.setPosixFilePermissions(dir, PosixFilePermissions.fromString("rwx------"));
            } catch (UnsupportedOperationException ignored) {
            }
        } catch (IOException ignored) {
        }
    }

    /**
     * 将文件权限收紧为仅当前用户可读写（非 POSIX 平台尽力而为）。
     *
     * @param file 文件路径
     */
    public static void secureFile(Path file) {
        try {
            if (!Files.exists(file)) return;
            try {
                Files.setPosixFilePermissions(file, PosixFilePermissions.fromString("rw-------"));
            } catch (UnsupportedOperationException ignored) {
                File f = file.toFile();
                f.setReadable(false, false);
                f.setReadable(true, true);
                f.setWritable(false, false);
                f.setWritable(true, true);
            }
        } catch (IOException ignored) {
        }
    }

    /**
     * 以原子方式写入文本文件并收紧文件权限。
     *
     * @param target  目标文件
     * @param content 文本内容
     * @throws IOException 写入失败时抛出
     */
    public static void writeStringAtomically(Path target, String content) throws IOException {
        Path absolute = target.toAbsolutePath();
        Path parent = absolute.getParent();
        Path temp = Files.createTempFile(Files.createDirectories(parent), absolute.getFileName().toString(), ".tmp");
        try {
            Files.writeString(temp, content, StandardCharsets.UTF_8);
            secureFile(temp);
            try {
                Files.move(temp, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, absolute, StandardCopyOption.REPLACE_EXISTING);
            }
            secureFile(absolute);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * 处理异常和错误<br>
     * [!] 此方法不应当由 MiraiMC 以外的代码调用
     *
     * @param throwable 抛出的异常或错误
     * @param logger    用于输出日志的 {@link Logger}
     * @param reason    自定义异常的原因，空字符串或 null 则不输出
     */
    public static void resolveException(Throwable throwable, Logger logger, @Nullable String reason) {
        Logger targetLogger = logger != null ? logger : getLogger();
        if (targetLogger == null) return;
        if (reason != null && !reason.isEmpty()) targetLogger.severe(reason);
        targetLogger.severe("如果你确信这是 MiraiMC 的错误，前往 GitHub 报告 issue 并附上完整服务器日志。");

        Throwable t = throwable;
        while (t != null) {
            targetLogger.severe(t == throwable ? throwable.toString() : "Caused by: " + t);

            for (StackTraceElement element : t.getStackTrace()) {
                targetLogger.severe(String.format("\tat %s.%s(%s:%d)", element.getClassName(), element.getMethodName(), element.getFileName(), element.getLineNumber()));
            }

            t = t.getCause();
        }
    }

    /**
     * 获取当前运行插件的 Java 版本
     *
     * @return 数字格式的 Java 版本
     */
    public static int getJavaVersion() {
        try {
            return Runtime.version().feature();
        } catch (Throwable ignored) {
            String version = System.getProperty("java.version");
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("^(?:1\\.)?(\\d+)").matcher(version);
            if (matcher.find()) {
                try {
                    return Integer.parseInt(matcher.group(1));
                } catch (NumberFormatException ignored2) {
                }
            }
            return 17;
        }
    }

    /**
     * 获取插件版本名
     *
     * @return 版本
     */
    @SuppressWarnings("SameReturnValue")
    public static String getVersion() {
        return BuildConstants.VERSION;
    }

    /**
     * 获取插件版本号
     *
     * @return 版本号
     */
    public static int getVersionCode() {
        return Integer.parseInt(BuildConstants.VERSION_CODE);
    }


}
