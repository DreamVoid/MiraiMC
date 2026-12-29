package me.dreamvoid.miraimc.internal;

import me.dreamvoid.miraimc.internal.webapi.Version;
import me.dreamvoid.universalpluginupdater.BuildConstants;

import java.io.IOException;

public class PluginUpdate {
    private final String latestRelease;
    private final int latestReleaseNo;
    private final String latestPreRelease;
    private final int latestPreReleaseNo;
    private final Version version;

    public PluginUpdate() throws IOException {
        version = Version.get(false);
        if (version == null || version.latest == null || version.latestUnstable == null || version.versions == null || version.unsupported == null) {
            throw new IOException("版本信息不完整");
        }

        latestRelease = version.latest;
        latestReleaseNo = version.versions.getOrDefault(version.latest, 0);

        latestPreRelease = version.latestUnstable;
        latestPreReleaseNo = version.versions.getOrDefault(version.latestUnstable, 0);
    }

    public String getLatestRelease() {
        return latestRelease;
    }

    public int getLatestReleaseNo() {
        return latestReleaseNo;
    }

    public String getLatestPreRelease() {
        return latestPreRelease;
    }

    public int getLatestPreReleaseNo() {
        return latestPreReleaseNo;
    }

    public boolean isUnsupported() {
        return Integer.parseInt(BuildConstants.VERSION_CODE) <= version.unsupported;
    }
}
