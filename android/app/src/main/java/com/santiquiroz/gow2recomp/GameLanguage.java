// SPDX-License-Identifier: BSD-3-Clause
// Copyright (c) 2026, Santiago Quiroz Upegui and the gow2-recomp contributors
package com.santiquiroz.gow2recomp;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/**
 * The game's text language (the console's user_language) from the phone's language, so a phone set to
 * French starts the game in French without touching the settings. A user_language the player set in
 * gow2.toml (or in the in-game PC Options menu, which writes it there) always wins.
 */
final class GameLanguage {
    private GameLanguage() {
    }

    /** The user_language to pass on the command line, or null to leave the game's own setting. */
    static String defaultUserLanguage(File config) {
        if (configured(config)) {
            return null;
        }
        return forLocale(Locale.getDefault());
    }

    static String forLocale(Locale locale) {
        switch (locale.getLanguage()) {
            case "fr": return "4";
            case "de": return "3";
            case "es": return "5";
            case "it": return "6";
            case "pl": return "11";
            case "ru": return "12";
            case "ko": return "7";
            case "zh":
                return "TW".equals(locale.getCountry()) || "HK".equals(locale.getCountry())
                        || "Hant".equals(locale.getScript()) ? "8" : null;
            default: return null;
        }
    }

    private static boolean configured(File config) {
        try {
            String toml = new String(Files.readAllBytes(config.toPath()), StandardCharsets.UTF_8);
            return TomlRows.get(toml, "user_language") != null;
        } catch (IOException e) {
            return false;
        }
    }
}
