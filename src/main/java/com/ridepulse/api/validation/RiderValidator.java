package com.ridepulse.api.validation;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Pure stateless validation and normalization helpers shared across services.
 */
public final class RiderValidator {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,30}$");
    private static final int MAX_AVATAR_LENGTH = 150_000;

    private RiderValidator() {}

    public static boolean isValidUsername(String candidate) {
        return candidate != null && USERNAME_PATTERN.matcher(candidate.trim()).matches();
    }

    public static String validateAndNormalizeUsername(String raw) {
        if (!isValidUsername(raw)) {
            throw new IllegalArgumentException("Username must be 3-30 characters (letters, numbers, underscore)");
        }
        return raw.trim();
    }

    public static String validateAvatarUrl(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.length() > MAX_AVATAR_LENGTH) {
            throw new IllegalArgumentException("Avatar image data is too large (max 150 KB)");
        }
        boolean allowedScheme = trimmed.startsWith("https://")
                || trimmed.startsWith("http://")
                || trimmed.startsWith("data:image/png;")
                || trimmed.startsWith("data:image/jpeg;")
                || trimmed.startsWith("data:image/webp;")
                || trimmed.startsWith("data:image/svg+xml;");
        if (!allowedScheme) {
            throw new IllegalArgumentException("Avatar must be a valid image URL or PNG/JPEG/WebP/SVG image");
        }
        return trimmed;
    }

    public static String trimToNull(String val) {
        if (val == null) {
            return null;
        }
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public static String slugify(String input) {
        if (input == null) {
            return "";
        }
        return input.trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
    }

    public static String buildSuggestedUsername(String name) {
        String slug = slugify(name);
        if (slug.length() > 24) {
            slug = slug.substring(0, 24);
        }
        return slug.length() >= 3 ? slug : "";
    }
}
