package org.alexdev.unlimitednametags.placeholders;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.alexdev.unlimitednametags.UnlimitedNameTags;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;
import java.util.function.BooleanSupplier;

public class UntPapiExpansion extends PlaceholderExpansion {

    private final UnlimitedNameTags plugin;

    public UntPapiExpansion(UnlimitedNameTags plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "unt";
    }

    @Override
    public @NotNull String getAuthor() {
        return "AlexDev";
    }

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String params) {
        return switch (params.toLowerCase(Locale.ROOT)) {
            case "phase-mm" -> plugin.getPlaceholderManager().getFormattedPhases(PlaceholderManager.PHASE_MM_KEY);
            case "phase-md" -> plugin.getPlaceholderManager().getFormattedPhases(PlaceholderManager.PHASE_MD_KEY);
            case "phase-mm-g" -> plugin.getPlaceholderManager().getFormattedPhases(PlaceholderManager.PHASE_MM_G_KEY);
            case "-phase-mm" -> plugin.getPlaceholderManager().getFormattedPhases(PlaceholderManager.NEG_PHASE_MM_KEY);
            case "-phase-md" -> plugin.getPlaceholderManager().getFormattedPhases(PlaceholderManager.NEG_PHASE_MD_KEY);
            case "see_others", "pref_see_others", "seeothers" -> boolPref(player, () ->
                    !plugin.getNametagManager().isHiddenOtherNametags(player));
            case "show_own_self", "pref_show_own_self", "showown" -> boolPref(player,
                    () -> plugin.getNametagManager().isShowingOwnNametagToSelf(player));
            case "show_own_to_others", "pref_show_own_to_others", "showothers" -> boolPref(player,
                    () -> plugin.getNametagManager().isShowingOwnNametagToOthers(player));
            case "effective_show_own" -> boolPref(player,
                    () -> plugin.getNametagManager().isEffectiveShowOwnNametag(player));
            default -> null;
        };
    }

    /**
     * Reads the in-memory preference sets only (concurrent sets filled from the PDC at join), never the Bukkit
     * API, so PlaceholderAPI may parse this from any thread.
     *
     * @return {@code "true"} or {@code "false"}, or empty string when no player context
     */
    private static @NotNull String boolPref(@Nullable Player player, @NotNull BooleanSupplier valueIfPlayer) {
        if (player == null) {
            return "";
        }
        return Boolean.toString(valueIfPlayer.getAsBoolean());
    }

    // Placeholders (boolean as "true"/"false" strings):
    // %unt_seeothers% = %unt_see_others% / %unt_pref_see_others% — player sees other players' nametags (not "hide others").
    // %unt_showown% = %unt_show_own_self% / %unt_pref_show_own_self% — preference to show own nametag to self (PDC + runtime).
    // %unt_showothers% = %unt_show_own_to_others% / %unt_pref_show_own_to_others% — preference to show own nametag to other viewers.
    // %unt_effective_show_own% — whether own nametag is actually shown above the player (global + prefs).
}
