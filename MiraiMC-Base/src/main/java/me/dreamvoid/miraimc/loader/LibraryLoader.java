package me.dreamvoid.miraimc.loader;

import com.google.common.base.Supplier;
import com.google.common.base.Suppliers;
import me.dreamvoid.miraimc.internal.Utils;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.MessageFormat;
import java.util.HashMap;
import java.util.Locale;
import java.util.TreeMap;
import java.util.logging.Logger;

/**
 * Jar 库加载器
 */
public class LibraryLoader {
    private final Supplier<URLClassLoaderAccess> loader; // 把lucko的代码偷过来 XD
    private final Logger logger;

    public LibraryLoader(URLClassLoader urlClassLoader) {
        loader = () -> Suppliers.memoize(() -> URLClassLoaderAccess.create(urlClassLoader)).get();
        logger = Logger.getLogger("MiraiMC-LibraryLoader");
        //logger.setParent(Utils.getLogger());
    }

    /**
     * 加载本地 Jar<br>
     * [!] 请勿使用此方法加载与 MiraiMC 无关的依赖
     *
     * @param file Jar 文件
     */
    public void loadLibraryLocal(File file) throws MalformedURLException, FileNotFoundException {
        if (file.isFile()) {
            logger.info("正在加载依赖 " + file);
            loader.get().addURL(file.toURI().toURL());
        } else {
            logger.severe("依赖文件 " + file.getPath() + " 不存在");
            throw new FileNotFoundException("依赖文件 " + file.getPath() + " 不存在");
        }
    }

    /**
     * 加载远程Maven仓库依赖<br>
     * [!] 请勿使用此方法加载与 MiraiMC 无关的依赖
     *
     * @param groupId    组id
     * @param artifactId 构件id
     * @param version    版本
     * @param repo       仓库地址
     * @param savePath   保存路径
     */
    public void loadLibraryMaven(String groupId, String artifactId, String version, String repo, Path savePath) throws ParserConfigurationException, IOException, SAXException {
        loadLibraryMaven(groupId, artifactId, version, repo, ".jar", savePath);
    }

    /**
     * 加载远程Maven仓库依赖<br>
     * [!] 请勿使用此方法加载与 MiraiMC 无关的依赖
     *
     * @param groupId       组id
     * @param artifactId    构件id
     * @param version       版本
     * @param repo          仓库地址
     * @param archiveSuffix 文件后缀（通常为.jar）
     * @param savePath      保存路径
     */
    public void loadLibraryMaven(String groupId, String artifactId, String version, String repo, String archiveSuffix, Path savePath) throws ParserConfigurationException, IOException, SAXException {
        validatePathComponent(groupId, "groupId");
        validatePathComponent(artifactId, "artifactId");
        validatePathComponent(version, "version");
        validatePathComponent(archiveSuffix, "archiveSuffix");
        validateHttpsUrl(repo, "仓库地址");

        String filename = artifactId + "-" + version + archiveSuffix; // 文件名
        Path baseDir = savePath.toAbsolutePath().normalize();
        Path target = baseDir.resolve(filename).normalize();
        if (!target.startsWith(baseDir)) {
            throw new IOException("依赖保存路径超出允许范围: " + filename);
        }
        File file = target.toFile();
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("无法创建依赖文件夹 " + parent);
        }

        String url = getJarUrl(groupId, artifactId, version, repo, archiveSuffix);
        validateHttpsUrl(url, "依赖地址");
        boolean finished = false;
        File sidecar = new File(file.getPath() + ".sha256");
        if (file.isFile() && sidecar.isFile()) {
            String expected = Files.readString(sidecar.toPath()).trim().toLowerCase(Locale.ROOT);
            String actual = getFileDigest(file, "SHA-256");
            if (expected.matches("[0-9a-f]{64}") && expected.equals(actual)) {
                finished = true;
            }
        }
        if (!finished) {
            Checksum checksum = null;
            IOException last = null;
            for (String suffix : new String[]{".sha256", ".sha1"}) {
                try {
                    String content = Utils.Http.get(url + suffix);
                    if (content.isBlank()) {
                        throw new IOException("校验和内容为空");
                    }
                    String token = content.trim().split("\\s+")[0].toLowerCase(Locale.ROOT);
                    if (!token.matches("[0-9a-f]+")) {
                        throw new IOException("校验和格式无效");
                    }
                    int expectedLength = ".sha256".equals(suffix) ? 64 : 40;
                    if (token.length() != expectedLength) {
                        throw new IOException("无效的校验和格式: " + url + suffix);
                    }
                    checksum = new Checksum(".sha256".equals(suffix) ? "SHA-256" : "SHA-1", token);
                    break;
                } catch (IOException e1) {
                    last = e1;
                }
            }
            if (checksum == null) {
                throw new IOException("无法获取依赖校验和: " + url, last);
            }

            if (file.isFile() && verifyFile(file, checksum)) {
                writeSidecar(file, sidecar);
            } else {
                Path temp = Files.createTempFile(file.getParentFile().toPath(), file.getName(), ".tmp");
                try {
                    Utils.Http.download(url, temp.toFile());
                    if (!verifyFile(temp.toFile(), checksum)) {
                        throw new IOException("依赖校验和不匹配: " + url);
                    }
                    try {
                        Files.move(temp, file.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    } catch (AtomicMoveNotSupportedException e) {
                        Files.move(temp, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    }
                    writeSidecar(file, sidecar);
                } finally {
                    Files.deleteIfExists(temp);
                }
            }

        }

        loadLibraryLocal(file); // 下载完成后以本地方式加载jar
    }

    private static boolean verifyFile(File file, Checksum checksum) throws IOException {
        return getFileDigest(file, checksum.algorithm()).equalsIgnoreCase(checksum.value());
    }

    private static void writeSidecar(File file, File sidecar) throws IOException {
        String sha256 = getFileDigest(file, "SHA-256");
        Path temp = Files.createTempFile(sidecar.getParentFile().toPath(), sidecar.getName(), ".tmp");
        try {
            Files.writeString(temp, sha256);
            try {
                Files.move(temp, sidecar.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, sidecar.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static String getFileDigest(File file, String algorithm) throws IOException {
        try (FileInputStream fis = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance(algorithm);
            byte[] buffer = new byte[8192];
            int read;
            while ((read = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            byte[] bytes = digest.digest();
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IOException("不支持的校验算法: " + algorithm, e);
        }
    }

    private static void validateHttpsUrl(String url, String name) throws IOException {
        try {
            URL parsed = new URL(url);
            if (parsed.getHost() == null || parsed.getHost().isEmpty()) {
                throw new IOException(name + "格式无效");
            }
        } catch (MalformedURLException e) {
            throw new IOException(name + "格式无效", e);
        }
    }

    private record Checksum(String algorithm, String value) {
    }

    /**
     * 获取远程Maven仓库依赖最新版本
     *
     * @param groupId    组ID
     * @param artifactId 构件ID
     * @param repo       仓库地址
     * @return 版本号
     */
    public String getLibraryVersion(String groupId, String artifactId, String repo) {
        Document data = fetchMavenMetadata(groupId, artifactId, repo);

        SemVer.VersionKind kind = SemVer.VersionKind.Stable; // 我们只需要Stable，不需要别的

        NodeList versionsNodes = data.getElementsByTagName("versions");
        if (versionsNodes.getLength() == 0) {
            throw new IllegalStateException("Maven 元数据缺少 versions 节点");
        }
        NodeList vers = versionsNodes.item(0).getChildNodes();
        TreeMap<SemVer, String> map = new TreeMap<>();
        for (int i = 0; i < vers.getLength(); i++) {
            String ver = vers.item(i).getTextContent().trim();
            if (!ver.isEmpty() && SemVer.isKind(ver, kind)) {
                SemVer semVer = SemVer.parseFromText(ver);
                if (semVer != null) {
                    map.put(semVer, ver);
                    continue;
                }

                logger.warning(MessageFormat.format("Failed to parse version \"{0}\" for \"{1}:{2}\"", ver, groupId, artifactId));
            }
        }
        if (map.isEmpty()) {
            logger.warning(MessageFormat.format("Cannot find any version matches channel \"stable\" for \"{0}:{1}\", using default version.", groupId, artifactId));
        } else {
            return map.lastEntry().getValue();
        }

        NodeList releaseNodes = data.getElementsByTagName("release");
        if (releaseNodes.getLength() == 0) {
            throw new IllegalStateException("Maven 元数据缺少 release 节点");
        }
        return releaseNodes.item(0).getTextContent().trim();
    }

    private static Document fetchMavenMetadata(String groupId, String artifactId, String repo) {
        try {
            String content = Utils.Http.get(repo + "/" + groupId.replace(".", "/") + "/" + artifactId + "/maven-metadata.xml");
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            return factory.newDocumentBuilder().parse(new InputSource(new StringReader(content)));
        } catch (IOException | ParserConfigurationException | SAXException e) {
            throw new RuntimeException(e);
        }
    }

    private static String getJarUrl(String groupId, String artifactId, String version, String repo, String archiveSuffix) throws ParserConfigurationException, IOException, SAXException {
        if (version.endsWith("-SNAPSHOT")) {
            String base = repo + (repo.endsWith("/") ? "" : "/") + groupId.replace(".", "/") + "/" + artifactId + "/" + version + "/";
            return getSnapshotJarUrl(base, artifactId, archiveSuffix);
        } else {
            String base = repo + (repo.endsWith("/") ? "" : "/") + groupId.replace(".", "/") + "/" + artifactId + "/" + version + "/" + artifactId + "-" + version;
            return base + archiveSuffix;
        }
    }

    private static String getSnapshotJarUrl(String baseUrl, String packageName, String archiveSuffix) throws ParserConfigurationException, IOException, SAXException {
        String content = Utils.Http.get(baseUrl + "maven-metadata.xml");
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        Document document = factory.newDocumentBuilder().parse(new InputSource(new StringReader(content)));
        NodeList elements = document.getElementsByTagName("snapshotVersion");
        HashMap<String, String> versions = new HashMap<>();
        for (int i = 0; i < elements.getLength(); i++) {
            NodeList version = elements.item(i).getChildNodes();
            String classifier = findNodeValue(version, "classifier", "");
            String extension = findNodeValue(version, "extension", "");
            String value = findNodeValue(version, "value", "");
            String suffix = (classifier.isEmpty() ? "" : ("-" + classifier)) + "." + extension;

            String real = baseUrl + packageName + "-" + value + suffix;
            versions.put(suffix, real);
        }

        String result = versions.get(archiveSuffix);
        if (result == null) {
            throw new IOException("找不到匹配 " + archiveSuffix + " 的快照文件");
        }
        return result;
    }

    public static String findNodeValue(NodeList nodes, String name, String defValue) {
        for (int i = 0; i < nodes.getLength(); i++) {
            Node node = nodes.item(i);
            if (node.getNodeName().equals(name)) {
                return node.getTextContent().trim();
            }
        }
        return defValue;
    }

    /**
     * Validates that a path component does not contain path separators or parent directory references.
     *
     * @param component The string to validate.
     * @param name      The name of the component (for error messages).
     */
    private static void validatePathComponent(String component, String name) {
        if (component == null || component.isBlank()) {
            throw new IllegalArgumentException("Path component '" + name + "' must not be empty");
        }
        if (component.contains("..") || component.contains("/") || component.contains("\\")) {
            throw new IllegalArgumentException("Invalid path component for '" + name + "': " + component);
        }
    }
}
