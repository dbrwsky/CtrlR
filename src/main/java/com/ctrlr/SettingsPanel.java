package com.ctrlr;

import burp.api.montoya.MontoyaApi;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Builds the settings {@link JPanel} for the Ctrl+R suite tab and wires all
 * interactive logic (auto-save, enable/disable fields) to the provided {@link Settings}.
 */
class SettingsPanel {

    /** Regex patterns that are always available in the drop-down, even on a fresh install. */
    private static final String[] BUILTIN_REGEXES = {
            "(?i)SOAPAction:\\s*(.*)"
    };

    private static final String HELP_TEXT =
            "The default hotkey is Ctrl+Alt+R to avoid conflicting with Burp's native Ctrl+R" +
            " (Send to Repeater) mapping.\n\n" +
            "To use Ctrl+R instead:\n" +
            "  1. Modify the \"Send to Repeater\" shortcut in Burp's global settings to free up the keybind." +
            " (User Interface -> Hotkeys)\n" +
            "  2. Update the hotkey to Ctrl+R in the field above.\n" +
            "  3. Unload and reload the extension to apply the changes.";

    // -------------------------------------------------------------------------

    /**
     * Creates and returns the fully wired settings panel.
     * All changes auto-save to {@code settings} and Montoya persistence immediately.
     */
    static JPanel build(MontoyaApi api, Settings settings) {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill   = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;

        Font descFont = new JLabel().getFont().deriveFont(Font.ITALIC, new JLabel().getFont().getSize() - 1f);

        // --- Radio buttons ---
        JRadioButton smartRadio   = new JRadioButton("Smart Path  [recommended]");
        JRadioButton maxCharsRadio = new JRadioButton("Max Chars");
        JRadioButton regexRadio   = new JRadioButton("Custom Regex");

        ButtonGroup group = new ButtonGroup();
        group.add(smartRadio);
        group.add(maxCharsRadio);
        group.add(regexRadio);

        switch (settings.renamingOption) {
            case Settings.OPTION_SMART   -> smartRadio.setSelected(true);
            case Settings.OPTION_REGEX   -> regexRadio.setSelected(true);
            default                      -> maxCharsRadio.setSelected(true);
        }

        // --- Max Chars field ---
        JTextField maxCharsField = new JTextField(String.valueOf(settings.maxChars), 6);

        // --- Regex combo box ---
        JComboBox<String> regexComboBox = new JComboBox<>();
        regexComboBox.setEditable(true);
        populateRegexComboBox(regexComboBox, api, settings);

        JButton deleteRegexBtn = new JButton("Remove from List");
        deleteRegexBtn.addActionListener(e -> {
            Object item = regexComboBox.getSelectedItem();
            if (item != null) {
                regexComboBox.removeItem(item);
                regexComboBox.setSelectedItem("");
            }
        });

        JPanel regexPanel = new JPanel(new BorderLayout(5, 0));
        regexPanel.add(regexComboBox, BorderLayout.CENTER);
        regexPanel.add(deleteRegexBtn, BorderLayout.EAST);

        // --- Hotkey field ---
        JTextField hotkeyField = new JTextField(settings.hotkeyString, 15);

        // --- Save logic ---
        Runnable saveSettings = () -> persistSettings(api, settings, smartRadio, regexRadio,
                maxCharsField, regexComboBox, hotkeyField, panel, false);

        // --- Enable/disable fields based on active mode ---
        Runnable updateUIState = () -> {
            maxCharsField.setEnabled(maxCharsRadio.isSelected());
            regexComboBox.setEnabled(regexRadio.isSelected());
            deleteRegexBtn.setEnabled(regexRadio.isSelected());
        };

        java.awt.event.ActionListener radioListener = e -> {
            updateUIState.run();
            saveSettings.run();
        };
        smartRadio.addActionListener(radioListener);
        maxCharsRadio.addActionListener(radioListener);
        regexRadio.addActionListener(radioListener);

        regexComboBox.addActionListener(e -> {
            if (regexRadio.isSelected()) saveSettings.run();
        });

        updateUIState.run();

        // --- Layout ---
        addRow(panel, gbc, 0, 2, 1.0, 5, smartRadio);
        addDescLabel(panel, gbc, 1, descFont,
                "Uses the first and last segment of the URL path, joined with [...]" +
                " (e.g. POST /api/[...]/endpoint). Query parameters are stripped. Best for REST APIs.");

        addSplitRow(panel, gbc, 2, maxCharsRadio, maxCharsField);
        addDescLabel(panel, gbc, 3, descFont,
                "Keeps the first N/2 and last N/2 characters of the full path including query parameters," +
                " connecting them with [...] (e.g. POST /api/longpath[...]&param2=value2). Set the total character limit in the field above.");

        addSplitRow(panel, gbc, 4, regexRadio, regexPanel);
        addDescLabel(panel, gbc, 5, descFont,
                "Runs a custom regular expression against the raw HTTP request." +
                " The first capturing group (or the full match if no groups are defined) becomes the tab name.");

        addSplitRow(panel, gbc, 6, new JLabel("Hotkey (Requires Reload):"), hotkeyField);

        // Help text
        gbc.gridx = 0; gbc.gridy = 7; gbc.gridwidth = 2;
        JTextArea helpText = new JTextArea(HELP_TEXT);
        helpText.setEditable(false);
        helpText.setOpaque(false);
        helpText.setWrapStyleWord(true);
        helpText.setLineWrap(true);
        helpText.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        helpText.setFont(new JLabel().getFont().deriveFont(Font.ITALIC));
        panel.add(helpText, gbc);

        // Save button
        JButton saveButton = new JButton("Save Settings");
        saveButton.addActionListener(e ->
                persistSettings(api, settings, smartRadio, regexRadio,
                        maxCharsField, regexComboBox, hotkeyField, panel, true));
        gbc.gridx = 0; gbc.gridy = 8; gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.NONE;
        panel.add(saveButton, gbc);

        // Filler
        gbc.gridy = 9; gbc.weighty = 1.0; gbc.fill = GridBagConstraints.BOTH;
        panel.add(new JPanel(), gbc);

        return panel;
    }

    // -------------------------------------------------------------------------
    // Layout helpers
    // -------------------------------------------------------------------------

    /** Adds a component spanning two columns. */
    private static void addRow(JPanel panel, GridBagConstraints gbc,
                               int row, int gridwidth, double weightx, int topInset,
                               Component comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = gridwidth;
        gbc.weightx = weightx; gbc.insets = new Insets(topInset, 5, 5, 5);
        panel.add(comp, gbc);
        gbc.insets = new Insets(5, 5, 5, 5);
    }

    /** Adds a label in column 0 and a component in column 1. */
    private static void addSplitRow(JPanel panel, GridBagConstraints gbc,
                                    int row, Component label, Component field) {
        gbc.gridwidth = 1;
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0;
        panel.add(label, gbc);
        gbc.gridx = 1; gbc.weightx = 1.0;
        panel.add(field, gbc);
    }

    /** Adds a small italic description label indented beneath its option row. */
    private static void addDescLabel(JPanel panel, GridBagConstraints gbc,
                                     int row, Font font, String text) {
        JLabel desc = new JLabel(text);
        desc.setFont(font);
        desc.setForeground(UIManager.getColor("Label.disabledForeground"));
        gbc.gridx = 0; gbc.gridy = row; gbc.gridwidth = 2; gbc.weightx = 1.0;
        gbc.insets = new Insets(0, 22, 8, 5);
        panel.add(desc, gbc);
        gbc.insets = new Insets(5, 5, 5, 5);
    }

    // -------------------------------------------------------------------------
    // Persistence helpers
    // -------------------------------------------------------------------------

    /** Populates the combo box from saved history, then ensures built-ins are present. */
    private static void populateRegexComboBox(JComboBox<String> box, MontoyaApi api, Settings settings) {
        for (String r : settings.loadRegexHistory(api)) {
            box.addItem(r);
        }
        for (String builtin : BUILTIN_REGEXES) {
            boolean found = false;
            for (int i = 0; i < box.getItemCount(); i++) {
                if (builtin.equals(box.getItemAt(i))) { found = true; break; }
            }
            if (!found) box.addItem(builtin);
        }
        if (settings.customRegex != null && !settings.customRegex.isEmpty()) {
            box.setSelectedItem(settings.customRegex);
        } else {
            box.setSelectedItem("");
        }
    }

    /** Reads the current UI state, updates {@code settings}, and persists everything. */
    private static void persistSettings(MontoyaApi api, Settings settings,
                                        JRadioButton smartRadio, JRadioButton regexRadio,
                                        JTextField maxCharsField, JComboBox<String> regexComboBox,
                                        JTextField hotkeyField, JPanel panel, boolean showDialog) {
        try {
            settings.maxChars = Integer.parseInt(maxCharsField.getText().trim());
        } catch (NumberFormatException ex) {
            if (showDialog) {
                JOptionPane.showMessageDialog(panel, "Max Characters must be a valid integer.",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }

        settings.renamingOption = smartRadio.isSelected() ? Settings.OPTION_SMART
                : regexRadio.isSelected()  ? Settings.OPTION_REGEX
                :                            Settings.OPTION_MAX_CHARS;

        Object selected = regexComboBox.getSelectedItem();
        settings.customRegex = (selected != null) ? selected.toString().trim() : "";

        // Add new regex to history if not already present
        if (!settings.customRegex.isEmpty()) {
            boolean exists = false;
            for (int i = 0; i < regexComboBox.getItemCount(); i++) {
                if (settings.customRegex.equals(regexComboBox.getItemAt(i))) { exists = true; break; }
            }
            if (!exists) regexComboBox.addItem(settings.customRegex);
        }

        settings.hotkeyString = hotkeyField.getText().trim();
        settings.save(api);

        // Persist regex history
        List<String> history = new ArrayList<>();
        for (int i = 0; i < regexComboBox.getItemCount(); i++) history.add(regexComboBox.getItemAt(i));
        settings.saveRegexHistory(api, history);

        if (showDialog) {
            JOptionPane.showMessageDialog(panel,
                    "Settings saved successfully! (Reload extension for new hotkey)",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
