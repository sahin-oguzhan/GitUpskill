package com.gitupskill.scanner;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.scanner")
public class ScannerProperties {

    private String githubApiBaseUri = "https://api.github.com";
    private int maxReposPerScan = 18;
    private int maxReposPerScanWithToken = 48;
    private int maxFilesPerRepo = 12;
    private int maxFileBytes = 262_144;
    private int maxBossQuests = 5;
    private int cacheTtlHours = 24;
    private String serverFallbackToken = "";

    public String getGithubApiBaseUri() {
        return githubApiBaseUri;
    }

    public void setGithubApiBaseUri(String githubApiBaseUri) {
        this.githubApiBaseUri = githubApiBaseUri;
    }

    public int getMaxReposPerScan() {
        return maxReposPerScan;
    }

    public void setMaxReposPerScan(int maxReposPerScan) {
        this.maxReposPerScan = maxReposPerScan;
    }

    public int getMaxReposPerScanWithToken() {
        return maxReposPerScanWithToken;
    }

    public void setMaxReposPerScanWithToken(int maxReposPerScanWithToken) {
        this.maxReposPerScanWithToken = maxReposPerScanWithToken;
    }

    public int getMaxFilesPerRepo() {
        return maxFilesPerRepo;
    }

    public void setMaxFilesPerRepo(int maxFilesPerRepo) {
        this.maxFilesPerRepo = maxFilesPerRepo;
    }

    public int getMaxFileBytes() {
        return maxFileBytes;
    }

    public void setMaxFileBytes(int maxFileBytes) {
        this.maxFileBytes = maxFileBytes;
    }

    public int getMaxBossQuests() {
        return maxBossQuests;
    }

    public void setMaxBossQuests(int maxBossQuests) {
        this.maxBossQuests = maxBossQuests;
    }

    public int getCacheTtlHours() {
        return cacheTtlHours;
    }

    public void setCacheTtlHours(int cacheTtlHours) {
        this.cacheTtlHours = cacheTtlHours;
    }

    public String getServerFallbackToken() {
        return serverFallbackToken;
    }

    public void setServerFallbackToken(String serverFallbackToken) {
        this.serverFallbackToken = serverFallbackToken;
    }
}
