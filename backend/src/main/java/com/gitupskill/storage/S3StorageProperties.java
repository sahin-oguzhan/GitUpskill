package com.gitupskill.storage;

import jakarta.annotation.PostConstruct;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.aws.s3")
public class S3StorageProperties {

    private String endpoint = "";
    private String region = "eu-central-1";
    private String bucketName = "gitupskill-assets";
    private String accessKey = "";
    private String secretKey = "";
    private boolean pathStyleAccess = true;
    private boolean enforceSseAes256 = true;
    private boolean verifyObjectExistsOnDownload = true;
    private long presignPutTtlSeconds = 300;
    private long presignGetTtlSeconds = 3600;
    private long maxUploadBytes = 2_097_152; // 2 MiB

    @PostConstruct
    void validateStartupConfiguration() {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalStateException("app.aws.s3.bucket-name must not be blank.");
        }
        if (region == null || region.isBlank()) {
            throw new IllegalStateException("app.aws.s3.region must not be blank.");
        }
        if (presignPutTtlSeconds <= 0 || presignPutTtlSeconds > 900) {
            throw new IllegalStateException("app.aws.s3.presign-put-ttl-seconds must be between 1 and 900.");
        }
        if (presignGetTtlSeconds <= 0 || presignGetTtlSeconds > 3600) {
            throw new IllegalStateException("app.aws.s3.presign-get-ttl-seconds must be between 1 and 3600.");
        }
        if (maxUploadBytes <= 0 || maxUploadBytes > 5_242_880) {
            throw new IllegalStateException("app.aws.s3.max-upload-bytes must be between 1 byte and 5 MiB.");
        }
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getBucketName() {
        return bucketName;
    }

    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    public String getAccessKey() {
        return accessKey;
    }

    public void setAccessKey(String accessKey) {
        this.accessKey = accessKey;
    }

    public String getSecretKey() {
        return secretKey;
    }

    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    public boolean isPathStyleAccess() {
        return pathStyleAccess;
    }

    public void setPathStyleAccess(boolean pathStyleAccess) {
        this.pathStyleAccess = pathStyleAccess;
    }

    public boolean isEnforceSseAes256() {
        return enforceSseAes256;
    }

    public void setEnforceSseAes256(boolean enforceSseAes256) {
        this.enforceSseAes256 = enforceSseAes256;
    }

    public boolean isVerifyObjectExistsOnDownload() {
        return verifyObjectExistsOnDownload;
    }

    public void setVerifyObjectExistsOnDownload(boolean verifyObjectExistsOnDownload) {
        this.verifyObjectExistsOnDownload = verifyObjectExistsOnDownload;
    }

    public long getPresignPutTtlSeconds() {
        return presignPutTtlSeconds;
    }

    public void setPresignPutTtlSeconds(long presignPutTtlSeconds) {
        this.presignPutTtlSeconds = presignPutTtlSeconds;
    }

    public long getPresignGetTtlSeconds() {
        return presignGetTtlSeconds;
    }

    public void setPresignGetTtlSeconds(long presignGetTtlSeconds) {
        this.presignGetTtlSeconds = presignGetTtlSeconds;
    }

    public long getMaxUploadBytes() {
        return maxUploadBytes;
    }

    public void setMaxUploadBytes(long maxUploadBytes) {
        this.maxUploadBytes = maxUploadBytes;
    }
}
