package de.Z7534.ztone.stonelog.util;

public final class CodeBlockUtil {

    private CodeBlockUtil() {
    }

    public static String wrap(String value) {
        if (value == null || value.isBlank()) {
            return "```-```";
        }
        String safe = value.replace("`", "'");
        return "```" + safe + "```";
    }
}
