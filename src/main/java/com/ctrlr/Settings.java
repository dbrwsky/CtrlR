package com.ctrlr;

import burp.api.montoya.MontoyaApi;

/**
 * Holds all user-configurable settings and handles persistence via the Montoya API.
 */
class Settings {

    // --- Naming mode constants ---
    static final int OPTION_MAX_CHARS = 0;
    static final int OPTION_SMART     = 1;
    static final int OPTION_REGEX     = 2;

    // --- Defaults ---
    static final int    DEFAULT_MAX_CHARS      = 50;
    static final int    DEFAULT_OPTION         = OPTION_SMART;
    static final String DEFAULT_HOTKEY         = "Ctrl+Alt+R";

    // --- Persistence keys ---
    private static final String KEY_MAX_CHARS   = "CtrlR_MaxChars";
    private static final String KEY_REGEX       = "CtrlR_Regex";
    private static final String KEY_HOTKEY      = "CtrlR_Hotkey";
    private static final String KEY_OPTION      = "CtrlR_Option";
    private static final String KEY_REGEX_COUNT = "CtrlR_RegexCount";
    private static final String KEY_REGEX_ITEM  = "CtrlR_Regex_";
    /** Legacy key retained for one-time migration. */
    private static final String KEY_SMART_PATH  = "CtrlR_SmartPath";

    // --- Mutable state ---
    int    maxChars      = DEFAULT_MAX_CHARS;
    String customRegex   = "";
    String hotkeyString  = DEFAULT_HOTKEY;
    int    renamingOption = DEFAULT_OPTION;

    // -------------------------------------------------------------------------

    /** Loads all settings from Montoya preferences, migrating legacy keys if needed. */
    void load(MontoyaApi api) {
        String savedMaxChars = api.persistence().preferences().getString(KEY_MAX_CHARS);
        if (savedMaxChars != null && !savedMaxChars.isEmpty()) {
            try {
                maxChars = Integer.parseInt(savedMaxChars);
            } catch (NumberFormatException ignored) {
            }
        }

        String savedRegex = api.persistence().preferences().getString(KEY_REGEX);
        if (savedRegex != null) {
            customRegex = savedRegex;
        }

        String savedHotkey = api.persistence().preferences().getString(KEY_HOTKEY);
        if (savedHotkey != null && !savedHotkey.isEmpty()) {
            hotkeyString = savedHotkey;
        }

        String savedOption = api.persistence().preferences().getString(KEY_OPTION);
        if (savedOption != null && !savedOption.isEmpty()) {
            try {
                renamingOption = Integer.parseInt(savedOption);
            } catch (NumberFormatException ignored) {
            }
        } else {
            // One-time migration from the old boolean SmartPath flag
            String savedSmartPath = api.persistence().preferences().getString(KEY_SMART_PATH);
            if (savedSmartPath != null && !savedSmartPath.isEmpty() && Boolean.parseBoolean(savedSmartPath)) {
                renamingOption = OPTION_SMART;
            } else if (customRegex != null && !customRegex.isEmpty()) {
                renamingOption = OPTION_REGEX;
            }
        }
    }

    /** Persists current field values to Montoya preferences. */
    void save(MontoyaApi api) {
        api.persistence().preferences().setString(KEY_MAX_CHARS, String.valueOf(maxChars));
        api.persistence().preferences().setString(KEY_REGEX, customRegex);
        api.persistence().preferences().setString(KEY_HOTKEY, hotkeyString);
        api.persistence().preferences().setString(KEY_OPTION, String.valueOf(renamingOption));
    }

    /** Saves the regex history list to persistence. */
    void saveRegexHistory(MontoyaApi api, java.util.List<String> items) {
        api.persistence().preferences().setString(KEY_REGEX_COUNT, String.valueOf(items.size()));
        for (int i = 0; i < items.size(); i++) {
            api.persistence().preferences().setString(KEY_REGEX_ITEM + i, items.get(i));
        }
    }

    /** Loads the regex history list from persistence. */
    java.util.List<String> loadRegexHistory(MontoyaApi api) {
        java.util.List<String> result = new java.util.ArrayList<>();
        String countStr = api.persistence().preferences().getString(KEY_REGEX_COUNT);
        if (countStr != null && !countStr.isEmpty()) {
            try {
                int count = Integer.parseInt(countStr);
                for (int i = 0; i < count; i++) {
                    String r = api.persistence().preferences().getString(KEY_REGEX_ITEM + i);
                    if (r != null && !r.isEmpty()) {
                        result.add(r);
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }
}
