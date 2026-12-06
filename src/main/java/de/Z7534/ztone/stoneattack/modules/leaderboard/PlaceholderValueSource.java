package de.Z7534.ztone.stoneattack.modules.leaderboard;

import de.Z7534.ztone.stoneattack.util.ColorUtil;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.OfflinePlayer;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class PlaceholderValueSource {

    private static final Pattern DURATION_PART = Pattern.compile(
            "(?i)(\\d+(?:[.,]\\d+)?)\\s*(days?|tage?|d|t|hours?|stunden?|std|h|minutes?|minuten?|min|m|seconds?|sekunden?|sek|sec|s)\\b");

    private PlaceholderValueSource() {
    }

    static boolean isExpansionAvailable(String placeholder) {
        String identifier = extractIdentifier(placeholder);
        if (identifier == null) {
            return false;
        }
        try {
            return PlaceholderAPI.isRegistered(identifier);
        } catch (Throwable ignored) {
            return false;
        }
    }

    static String extractIdentifier(String placeholder) {
        if (placeholder == null) {
            return null;
        }
        String trimmed = placeholder.trim();
        if (trimmed.length() < 4 || !trimmed.startsWith("%") || !trimmed.endsWith("%")) {
            return null;
        }
        String inner = trimmed.substring(1, trimmed.length() - 1);
        int underscore = inner.indexOf('_');
        if (underscore <= 0) {
            return null;
        }
        return inner.substring(0, underscore).toLowerCase(Locale.ROOT);
    }

    static double read(OfflinePlayer player, String placeholder) {
        String stripped = resolveStripped(player, placeholder);
        if (stripped == null) {
            return Double.NaN;
        }
        return parseNumber(stripped);
    }

    static double readPlaytimeTicks(OfflinePlayer player, String placeholder, String configuredUnit) {
        String stripped = resolveStripped(player, placeholder);
        if (stripped == null) {
            return Double.NaN;
        }
        double durationTicks = tryParseDurationToTicks(stripped);
        if (!Double.isNaN(durationTicks)) {
            return durationTicks;
        }
        double number = parseNumber(stripped);
        if (Double.isNaN(number) || Double.isInfinite(number)) {
            return Double.NaN;
        }
        String effectiveUnit = resolveUnit(placeholder, configuredUnit);
        return playtimeToTicks(number, effectiveUnit);
    }

    private static String resolveStripped(OfflinePlayer player, String placeholder) {
        String resolved = PlaceholderAPI.setPlaceholders(player, placeholder);
        if (resolved == null || resolved.isBlank() || resolved.equalsIgnoreCase(placeholder)) {
            return null;
        }
        String stripped = ColorUtil.stripFormatting(resolved).trim();
        if (stripped.isEmpty()
                || stripped.equals("-")
                || stripped.equals("---")
                || stripped.equalsIgnoreCase("none")
                || stripped.equalsIgnoreCase("null")
                || stripped.equalsIgnoreCase("n/a")) {
            return null;
        }
        if (stripped.startsWith("%") && stripped.endsWith("%")) {
            return null;
        }
        return stripped;
    }

    static double tryParseDurationToTicks(String text) {
        if (text == null || text.isEmpty()) {
            return Double.NaN;
        }
        Matcher matcher = DURATION_PART.matcher(text);
        double totalSeconds = 0.0;
        int matchCount = 0;
        while (matcher.find()) {
            String numStr = matcher.group(1).replace(',', '.');
            String unit = matcher.group(2).toLowerCase(Locale.ROOT);
            double value;
            try {
                value = Double.parseDouble(numStr);
            } catch (NumberFormatException e) {
                return Double.NaN;
            }
            double factor = switch (unit) {
                case "d", "t", "day", "days", "tag", "tage" -> 86400.0;
                case "h", "std", "hour", "hours", "stunde", "stunden" -> 3600.0;
                case "m", "min", "minute", "minutes", "minute.", "minuten" -> 60.0;
                case "s", "sec", "sek", "second", "seconds", "sekunde", "sekunden" -> 1.0;
                default -> 0.0;
            };
            totalSeconds += value * factor;
            matchCount++;
        }
        if (matchCount == 0) {
            return Double.NaN;
        }
        String remainder = DURATION_PART.matcher(text).replaceAll("").trim();
        for (int i = 0; i < remainder.length(); i++) {
            if (Character.isDigit(remainder.charAt(i))) {
                return Double.NaN;
            }
        }
        return Math.max(0.0, totalSeconds * 20.0);
    }

    static double parseNumber(String text) {
        if (text == null) {
            return Double.NaN;
        }
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if ((c >= '0' && c <= '9') || c == '.' || c == ',' || (c == '-' && sb.isEmpty())) {
                sb.append(c);
            }
        }
        String s = sb.toString();
        if (s.isEmpty() || s.equals("-")) {
            return Double.NaN;
        }

        int lastDot = s.lastIndexOf('.');
        int lastComma = s.lastIndexOf(',');
        String normalized;
        if (lastDot >= 0 && lastComma >= 0) {
            if (lastDot > lastComma) {
                normalized = s.replace(",", "");
            } else {
                normalized = s.replace(".", "").replace(',', '.');
            }
        } else if (lastComma >= 0) {
            boolean single = s.indexOf(',') == lastComma;
            boolean thousands = !single || s.length() - lastComma - 1 == 3;
            normalized = thousands ? s.replace(",", "") : s.replace(',', '.');
        } else if (lastDot >= 0) {
            boolean single = s.indexOf('.') == lastDot;
            normalized = single ? s : s.replace(".", "");
        } else {
            normalized = s;
        }

        try {
            return Double.parseDouble(normalized);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    static String resolveUnit(String placeholder, String configuredUnit) {
        if (configuredUnit != null && !configuredUnit.isBlank()
                && !configuredUnit.trim().equalsIgnoreCase("auto")) {
            return configuredUnit.trim().toLowerCase(Locale.ROOT);
        }
        String detected = detectUnitFromName(placeholder);
        return detected != null ? detected : "seconds";
    }

    static String detectUnitFromName(String placeholder) {
        if (placeholder == null) {
            return null;
        }
        String lower = placeholder.trim().toLowerCase(Locale.ROOT);
        if (lower.endsWith("%")) {
            lower = lower.substring(0, lower.length() - 1);
        }
        if (lower.endsWith("_ticks") || lower.endsWith("_tick")) {
            return "ticks";
        }
        if (lower.endsWith("_milliseconds") || lower.endsWith("_millis") || lower.endsWith("_ms")) {
            return "milliseconds";
        }
        if (lower.endsWith("_seconds") || lower.endsWith("_second") || lower.endsWith("_sec")) {
            return "seconds";
        }
        if (lower.endsWith("_minutes") || lower.endsWith("_minute") || lower.endsWith("_min")) {
            return "minutes";
        }
        if (lower.endsWith("_hours") || lower.endsWith("_hour")) {
            return "hours";
        }
        if (lower.endsWith("_days") || lower.endsWith("_day")) {
            return "days";
        }
        return null;
    }

    static double playtimeToTicks(double value, String unit) {
        return switch (unit == null ? "seconds" : unit.toLowerCase(Locale.ROOT)) {
            case "ticks", "tick" -> value;
            case "minutes", "minute", "min" -> value * 20.0 * 60.0;
            case "hours", "hour", "h" -> value * 20.0 * 60.0 * 60.0;
            case "days", "day", "d" -> value * 20.0 * 60.0 * 60.0 * 24.0;
            case "milliseconds", "millis", "ms" -> value / 1000.0 * 20.0;
            default -> value * 20.0;
        };
    }

    static Map<String, Double> readStoneSmpCoreTopList(TimePeriod period, int maxEntries) {
        Map<String, Double> result = new LinkedHashMap<>();
        if (!isExpansionAvailable("%stonesmpcore_playtime%")) {
            return result;
        }
        String prefix = switch (period) {
            case GLOBAL -> "%stonesmpcore_playtime_top_";
            case WEEK -> "%stonesmpcore_playtime_top_week_";
            case MONTH -> "%stonesmpcore_playtime_top_month_";
        };
        int limit = Math.max(10, Math.min(maxEntries, 200));
        int emptyStreak = 0;
        for (int rank = 1; rank <= limit; rank++) {
            String namePlaceholder = prefix + rank + "_name%";
            String name = resolveStripped(null, namePlaceholder);
            if (name == null || name.isBlank()) {
                emptyStreak++;
                if (emptyStreak >= 3) {
                    break;
                }
                continue;
            }
            emptyStreak = 0;

            double ticks = readPlaytimeTicks(null, prefix + rank + "_seconds%", "seconds");
            if (Double.isNaN(ticks)) {
                ticks = readPlaytimeTicks(null, prefix + rank + "_time%", "auto");
            }
            if (Double.isNaN(ticks)) {
                ticks = readPlaytimeTicks(null, prefix + rank + "_minutes%", "minutes");
            }
            if (Double.isNaN(ticks)) {
                ticks = readPlaytimeTicks(null, prefix + rank + "_hours%", "hours");
            }
            if (!Double.isNaN(ticks)) {
                result.putIfAbsent(name, Math.max(0.0, ticks));
            }
        }
        return result;
    }
}
