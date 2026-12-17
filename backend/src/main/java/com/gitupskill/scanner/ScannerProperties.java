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
    private int engineVersion = 2;
    private boolean rescanEnabled = true;
    private String rescanWeeklyCron = "0 0 0 * * MON";
    private String rescanZone = "Europe/Istanbul";
    private int rescanStaleDays = 7;
    private int rescanBatchSize = 20;
    private long rescanDelayMs = 1500L;
    private long rescanVersionSweepDelayMs = 1_800_000L;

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

    public int getEngineVersion() {
        return engineVersion;
    }

    public void setEngineVersion(int engineVersion) {
        this.engineVersion = engineVersion;
    }

    public boolean isRescanEnabled() {
        return rescanEnabled;
    }

    public void setRescanEnabled(boolean rescanEnabled) {
        this.rescanEnabled = rescanEnabled;
    }

    public String getRescanWeeklyCron() {
        return rescanWeeklyCron;
    }

    public void setRescanWeeklyCron(String rescanWeeklyCron) {
        this.rescanWeeklyCron = rescanWeeklyCron;
    }

    public String getRescanZone() {
        return rescanZone;
    }

    public void setRescanZone(String rescanZone) {
        this.rescanZone = rescanZone;
    }

    public int getRescanStaleDays() {
        return rescanStaleDays;
    }

    public void setRescanStaleDays(int rescanStaleDays) {
        this.rescanStaleDays = rescanStaleDays;
    }

    public int getRescanBatchSize() {
        return rescanBatchSize;
    }

    public void setRescanBatchSize(int rescanBatchSize) {
        this.rescanBatchSize = rescanBatchSize;
    }

    public long getRescanDelayMs() {
        return rescanDelayMs;
    }

    public void setRescanDelayMs(long rescanDelayMs) {
        this.rescanDelayMs = rescanDelayMs;
    }

    public long getRescanVersionSweepDelayMs() {
        return rescanVersionSweepDelayMs;
    }

    public void setRescanVersionSweepDelayMs(long rescanVersionSweepDelayMs) {
        this.rescanVersionSweepDelayMs = rescanVersionSweepDelayMs;
    }
}
