package org.alexdev.unlimitednametags.config;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AnimationLodTest {

    private static Settings.AnimationLod config(double distance, double hysteresis) {
        final Settings.AnimationLod cfg = new Settings.AnimationLod();
        cfg.setEnabled(true);
        cfg.setDistance(distance);
        cfg.setHysteresis(hysteresis);
        return cfg;
    }

    @Test
    void nearViewerBecomesStillOnlyBeyondDistance() {
        final Settings.AnimationLod cfg = config(16.0, 2.0);
        assertFalse(AnimationLod.isStill(false, 5.0, cfg));
        assertFalse(AnimationLod.isStill(false, 16.0, cfg));
        assertTrue(AnimationLod.isStill(false, 16.1, cfg));
    }

    @Test
    void stillViewerNeedsTheHysteresisMarginToGetTheAnimationBack() {
        final Settings.AnimationLod cfg = config(16.0, 2.0);
        assertTrue(AnimationLod.isStill(true, 15.0, cfg));
        assertTrue(AnimationLod.isStill(true, 14.1, cfg));
        assertFalse(AnimationLod.isStill(true, 14.0, cfg));
        assertFalse(AnimationLod.isStill(true, 5.0, cfg));
    }

    @Test
    void viewerStandingAtTheLimitDoesNotFlip() {
        final Settings.AnimationLod cfg = config(16.0, 2.0);
        boolean still = false;
        for (final double d : new double[] {15.9, 16.1, 15.9, 15.0, 16.0, 15.5}) {
            still = AnimationLod.isStill(still, d, cfg);
        }
        assertTrue(still);
    }

    @Test
    void unknownOrInfiniteDistanceIsStill() {
        final Settings.AnimationLod cfg = config(16.0, 2.0);
        assertTrue(AnimationLod.isStill(false, Double.POSITIVE_INFINITY, cfg));
        assertTrue(AnimationLod.isStill(false, Double.NaN, cfg));
        assertTrue(AnimationLod.isStill(true, Double.POSITIVE_INFINITY, cfg));
    }

    @Test
    void defaultsAreDisabledSixteenAndTwo() {
        final Settings.AnimationLod cfg = new Settings.AnimationLod();
        assertFalse(cfg.isEnabled());
        assertEquals(16.0, cfg.getDistance());
        assertEquals(2.0, cfg.getHysteresis());
        assertTrue(cfg.getStillPlaceholders().isEmpty());
    }

    @Test
    void stillPlaceholderReplacesTheAnimatedOneIgnoringCase() {
        final AnimationLod.StillPlaceholders still = AnimationLod.StillPlaceholders.compile(
                Map.of("%shtitres_titre_anime%", "%shtitres_titre%"));
        assertEquals("a %shtitres_titre% b", still.apply("a %shtitres_titre_anime% b"));
        assertEquals("%shtitres_titre%", still.apply("%SHTitres_Titre_Anime%"));
        assertEquals("%player_name%", still.apply("%player_name%"));
        assertTrue(still.matches("x %shtitres_titre_anime%"));
        assertFalse(still.matches("%player_name%"));
    }

    @Test
    void stillPlaceholderAlsoReplacesTheNestedBracedForm() {
        final AnimationLod.StillPlaceholders still = AnimationLod.StillPlaceholders.compile(
                Map.of("%shtitres_titre_anime%", "%shtitres_titre%"));
        final String line = "%changeoutput_equals_input:{combatlogx_in_combat}_matcher:Oui_ifmatch:X_else:{shtitres_titre_anime}%";
        assertEquals("%changeoutput_equals_input:{combatlogx_in_combat}_matcher:Oui_ifmatch:X_else:{shtitres_titre}%",
                still.apply(line));
        assertTrue(still.matches(line));
    }

    @Test
    void longerKeyWinsOverItsPrefix() {
        final Map<String, String> raw = new LinkedHashMap<>();
        raw.put("%a%", "%x%");
        raw.put("%a%%b%", "%y%");
        assertEquals("%y%", AnimationLod.StillPlaceholders.compile(raw).apply("%a%%b%"));
    }

    @Test
    void emptyMapChangesNothing() {
        final AnimationLod.StillPlaceholders still = AnimationLod.StillPlaceholders.compile(Map.of());
        assertTrue(still.isEmpty());
        assertEquals("%x%", still.apply("%x%"));
        assertFalse(still.matches("%x%"));
    }

    @Test
    void replacementTextWithDollarAndBackslashIsKeptLiteral() {
        final AnimationLod.StillPlaceholders still = AnimationLod.StillPlaceholders.compile(Map.of("%a%", "$1\\x"));
        assertEquals("$1\\x", still.apply("%a%"));
    }
}
