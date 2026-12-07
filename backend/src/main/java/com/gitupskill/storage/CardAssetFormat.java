package com.gitupskill.storage;

import java.util.Locale;

/**
 * Strict allowlist of object formats permitted in GitUpskill card storage.
 */
public enum CardAssetFormat {
    PNG("image/png", "png"),
    SVG("image/svg+xml", "svg");

    private final String contentType;
    private final String extension;

    CardAssetFormat(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    public String contentType() {
        return contentType;
    }

    public String extension() {
        return extension;
    }

    public static CardAssetFormat fromContentType(String rawContentType) {
        if (rawContentType == null || rawContentType.isBlank()) {
            throw new IllegalArgumentException("Content-Type is required.");
        }
        String normalized = rawContentType.trim().toLowerCase(Locale.ROOT);
        for (CardAssetFormat format : values()) {
            if (format.contentType.equals(normalized)) {
                return format;
            }
        }
        throw new IllegalArgumentException("Unsupported card asset contentType. Allowed: image/png, image/svg+xml.");
    }

    public static CardAssetFormat fromFormatName(String rawFormat) {
        if (rawFormat == null || rawFormat.isBlank()) {
            return PNG;
        }
        String normalized = rawFormat.trim().toLowerCase(Locale.ROOT);
        for (CardAssetFormat format : values()) {
            if (format.extension.equals(normalized) || format.name().equalsIgnoreCase(normalized)) {
                return format;
            }
        }
        throw new IllegalArgumentException("Unsupported card format. Allowed: png, svg.");
    }
}
