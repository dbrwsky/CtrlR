package com.ctrlr;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derives a Repeater tab name from an HTTP request based on the current {@link Settings}.
 * Contains no Swing or Burp-registration code — purely logic.
 */
class TabNameBuilder {

    private final Settings settings;
    private final MontoyaApi api;

    TabNameBuilder(MontoyaApi api, Settings settings) {
        this.api      = api;
        this.settings = settings;
    }

    // -------------------------------------------------------------------------

    /** Returns the tab name for the given request, or {@code null} if the request is null. */
    String build(HttpRequest request) {
        if (request == null) return null;

        return switch (settings.renamingOption) {
            case Settings.OPTION_REGEX   -> buildRegexName(request);
            case Settings.OPTION_SMART   -> buildSmartName(request);
            default                      -> buildMaxCharsName(request);
        };
    }

    // -------------------------------------------------------------------------

    private String buildRegexName(HttpRequest request) {
        if (settings.customRegex == null || settings.customRegex.isEmpty()) {
            return buildMaxCharsName(request);
        }
        try {
            Pattern pattern = Pattern.compile(settings.customRegex);
            Matcher matcher = pattern.matcher(request.toString());
            if (matcher.find()) {
                String name = matcher.groupCount() > 0 ? matcher.group(1) : matcher.group();
                if (name != null && !name.isEmpty()) return name;
            }
        } catch (Exception ex) {
            api.logging().logToError("Regex matching failed: " + ex.getMessage());
        }
        return "No Match";
    }

    private String buildSmartName(HttpRequest request) {
        String method = request.method();
        String path   = request.path();
        if (path == null) return method + " /";

        try {
            String basePath = path.contains("?") ? path.substring(0, path.indexOf("?")) : path;
            String[] parts  = basePath.split("/");
            List<String> segments = new ArrayList<>();
            for (String p : parts) {
                if (!p.isEmpty()) segments.add(p);
            }
            path = switch (segments.size()) {
                case 0  -> "/";
                case 1  -> "/" + segments.get(0);
                case 2  -> "/" + segments.get(0) + "/" + segments.get(1);
                default -> "/" + segments.get(0) + "/[...]/" + segments.get(segments.size() - 1);
            };
        } catch (Exception ex) {
            api.logging().logToError("Smart path shortening failed: " + ex.getMessage());
        }
        return method + " " + path;
    }

    private String buildMaxCharsName(HttpRequest request) {
        String method = request.method();
        String path   = request.path();
        if (path == null) return method + " /";

        if (path.length() > settings.maxChars) {
            if (settings.maxChars > 5) {
                int half      = settings.maxChars / 2;
                int keepStart = half - 2;
                int keepEnd   = settings.maxChars - keepStart - 5;
                path = path.substring(0, keepStart) + "[...]" + path.substring(path.length() - keepEnd);
            } else {
                path = path.substring(0, Math.min(path.length(), settings.maxChars));
            }
        }
        return method + " " + path;
    }
}
