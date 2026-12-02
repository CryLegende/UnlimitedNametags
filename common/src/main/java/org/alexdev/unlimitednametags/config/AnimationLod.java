package org.alexdev.unlimitednametags.config;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Animation level of detail: the rules that decide which viewers get a still copy of an animated nametag, and the
 * substitution that turns an animated line into its still version. The wiring (who is far, which packets) lives in the
 * platform module.
 */
public final class AnimationLod {

    /**
     * Value every {@code #phase-...#} token takes in a still nametag. 0 is the neutral phase of a gradient or rainbow.
     */
    public static final String STILL_PHASE = "0";

    private AnimationLod() {
    }

    /**
     * Whether a viewer at {@code distance} blocks from the owner gets the still nametag. Moves to still beyond
     * {@code distance}; once still, goes back to animated only closer than {@code distance - hysteresis}, so a viewer
     * standing at the limit does not flip on every refresh. An infinite or unknown ({@code NaN}) distance is still.
     */
    public static boolean isStill(final boolean wasStill, final double distance,
            @NotNull final Settings.AnimationLod config) {
        if (Double.isNaN(distance)) {
            return true;
        }
        final double limit = Math.max(0.0, config.getDistance());
        if (!wasStill) {
            return distance > limit;
        }
        final double resumeBelow = Math.max(0.0, limit - Math.max(0.0, config.getHysteresis()));
        return distance > resumeBelow;
    }

    /**
     * The configured {@code stillPlaceholders}, compiled once per reload. Matching ignores case, as PlaceholderAPI does.
     * An entry written {@code %name%} -> {@code %other%} also replaces the same placeholder nested in another one in
     * curly braces ({@code {name}} -> {@code {other}}), the form used inside parameterised placeholders.
     */
    public static final class StillPlaceholders {

        public static final StillPlaceholders EMPTY = new StillPlaceholders(null, Map.of());

        private final Pattern pattern;
        private final Map<String, String> replacements;

        private StillPlaceholders(final Pattern pattern, @NotNull final Map<String, String> replacements) {
            this.pattern = pattern;
            this.replacements = replacements;
        }

        @NotNull
        public static StillPlaceholders compile(@NotNull final Map<String, String> raw) {
            final Map<String, String> byLowerKey = new LinkedHashMap<>();
            for (final Map.Entry<String, String> entry : raw.entrySet()) {
                final String key = entry.getKey() == null ? "" : entry.getKey().trim();
                final String value = entry.getValue();
                if (key.isEmpty() || value == null) {
                    continue;
                }
                byLowerKey.put(key.toLowerCase(Locale.ROOT), value);
                if (isPercentWrapped(key) && isPercentWrapped(value.trim())) {
                    final String braced = "{" + key.substring(1, key.length() - 1) + "}";
                    final String bracedValue = "{" + value.trim().substring(1, value.trim().length() - 1) + "}";
                    byLowerKey.putIfAbsent(braced.toLowerCase(Locale.ROOT), bracedValue);
                }
            }
            if (byLowerKey.isEmpty()) {
                return EMPTY;
            }
            final ArrayList<String> keys = new ArrayList<>(byLowerKey.keySet());
            keys.sort(Comparator.comparingInt(String::length).reversed());
            final StringBuilder regex = new StringBuilder();
            for (final String key : keys) {
                if (regex.length() > 0) {
                    regex.append('|');
                }
                regex.append(Pattern.quote(key));
            }
            return new StillPlaceholders(
                    Pattern.compile(regex.toString(), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE), byLowerKey);
        }

        private static boolean isPercentWrapped(@NotNull final String text) {
            return text.length() > 2 && text.charAt(0) == '%' && text.charAt(text.length() - 1) == '%';
        }

        public boolean isEmpty() {
            return pattern == null;
        }

        /**
         * Whether the text holds a placeholder that has a still equivalent.
         */
        public boolean matches(@NotNull final String text) {
            return pattern != null && !text.isEmpty() && pattern.matcher(text).find();
        }

        /**
         * The text with every animated placeholder replaced by its still equivalent.
         */
        @NotNull
        public String apply(@NotNull final String text) {
            if (pattern == null || text.isEmpty()) {
                return text;
            }
            final Matcher matcher = pattern.matcher(text);
            if (!matcher.find()) {
                return text;
            }
            final StringBuilder out = new StringBuilder(text.length() + 16);
            int last = 0;
            do {
                out.append(text, last, matcher.start());
                final String replacement = replacements.get(matcher.group().toLowerCase(Locale.ROOT));
                out.append(replacement != null ? replacement : matcher.group());
                last = matcher.end();
            } while (matcher.find());
            out.append(text, last, text.length());
            return out.toString();
        }
    }
}
