package com.ctrlr;

import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import burp.api.montoya.ui.contextmenu.MessageEditorHttpRequestResponse;
import burp.api.montoya.ui.hotkey.HotKey;
import burp.api.montoya.ui.hotkey.HotKeyEvent;
import burp.api.montoya.ui.hotkey.HotKeyHandler;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Entry point for the Ctrl+R Burp Suite extension.
 * Wires together {@link Settings}, {@link TabNameBuilder}, and
 * {@link SettingsPanel}.
 */
public class CtrlR implements BurpExtension {

    private Settings settings;
    private TabNameBuilder tabNameBuilder;

    // -------------------------------------------------------------------------

    @Override
    public void initialize(MontoyaApi api) {
        api.extension().setName("Ctrl+R");

        settings = new Settings();
        settings.load(api);
        tabNameBuilder = new TabNameBuilder(api, settings);

        api.userInterface().registerSuiteTab("Ctrl+R", SettingsPanel.build(api, settings));
        api.userInterface().registerContextMenuItemsProvider(new ContextMenuProvider(api));

        try {
            api.userInterface().registerHotKeyHandler(
                    HotKey.hotKey("CtrlR", settings.hotkeyString), new HotkeyHandler(api));
            api.logging().logToOutput(
                    "Use '" + settings.hotkeyString + "' to send the request to Repeater with a renamed tab.");
        } catch (Exception ex) {
            api.logging().logToError("Failed to register native hotkey: " + ex.getMessage());
        }

        api.logging().logToOutput("Ctrl+R extension loaded successfully.");
    }

    // -------------------------------------------------------------------------

    /** Sends the request to Repeater with a derived tab name. */
    private void processRequest(MontoyaApi api, HttpRequestResponse reqRes) {
        if (reqRes == null || reqRes.request() == null)
            return;
        String tabName = tabNameBuilder.build(reqRes.request());
        api.repeater().sendToRepeater(reqRes.request(), tabName);
        api.logging().logToOutput("Sent to Repeater with tab name: " + tabName);
    }

    // =========================================================================
    // Inner handlers
    // =========================================================================

    private class ContextMenuProvider implements ContextMenuItemsProvider {

        private final MontoyaApi api;

        ContextMenuProvider(MontoyaApi api) {
            this.api = api;
        }

        @Override
        public List<Component> provideMenuItems(ContextMenuEvent event) {
            JMenuItem item = new JMenuItem("Send to Repeater (" + settings.hotkeyString + ")");
            item.addActionListener(e -> {
                Optional<MessageEditorHttpRequestResponse> editorReqRes = event.messageEditorRequestResponse();
                if (editorReqRes.isPresent()) {
                    processRequest(api, editorReqRes.get().requestResponse());
                    return;
                }
                for (HttpRequestResponse reqRes : event.selectedRequestResponses()) {
                    processRequest(api, reqRes);
                }
            });
            List<Component> menuItems = new ArrayList<>();
            menuItems.add(item);
            return menuItems;
        }
    }

    private class HotkeyHandler implements HotKeyHandler {

        private final MontoyaApi api;

        HotkeyHandler(MontoyaApi api) {
            this.api = api;
        }

        @Override
        public void handle(HotKeyEvent event) {
            api.logging().logToOutput("=> Hotkey pressed!");

            Optional<MessageEditorHttpRequestResponse> editorReqRes = event.messageEditorRequestResponse();
            if (editorReqRes.isPresent()) {
                api.logging().logToOutput("=> Source: MessageEditor");
                processRequest(api, editorReqRes.get().requestResponse());
                return;
            }

            List<HttpRequestResponse> selected = event.selectedRequestResponses();
            if (selected != null && !selected.isEmpty()) {
                api.logging().logToOutput("=> Source: Selected elements (" + selected.size() + " items)");
                for (HttpRequestResponse reqRes : selected) {
                    processRequest(api, reqRes);
                }
            } else {
                api.logging().logToError(
                        "=> Hotkey triggered, but no request/response could be extracted from this context.");
            }
        }
    }
}
