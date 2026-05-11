# Ctrl+R — Burp Suite Repeater Tab Renamer

Auto-renames Burp Repeater tabs on send (e.g. POST /api/[...]/login). No more 1 2 3 ... 1337

---

## Features

- **Three naming modes** — pick the one that fits your workflow:
  - **Smart Path** *(default)* — strips query parameters and keeps only the first and last URL path segments, e.g. `POST /api/[...]/endpoint`
  - **Max Chars** — keeps the first and last N/2 characters of the full path *including* query parameters, joined with `[...]`
  - **Custom Regex** — run any regex against the raw HTTP request; the first capturing group (or full match) becomes the tab name
- **Context-menu entry** — right-click any request → *Send to Repeater (Ctrl+Alt+R)*
- **Configurable hotkey** — default `Ctrl+Alt+R`, changeable in the settings tab
- **Regex history** — previously used patterns are remembered in a drop-down for quick reuse
- **Settings persist** across Burp restarts via the Montoya preferences API

---

## Installation

### Option A — Download the pre-built JAR

1. Go to the [Releases](../../releases) page and download the latest `ctrlr-*.jar`.
2. In Burp Suite, open **Extensions → Add**.
3. Set *Extension type* to **Java** and select the downloaded JAR.
4. Click **Next** — the *Ctrl+R* tab will appear in the Suite tab bar.

### Option B — Build from source

```bash
git clone https://github.com/dbrwsky/CtrlR.git
cd CtrlR
mvn clean package
```
The JAR is produced at `target/ctrlr-2026.5.11.jar`.  
Load it into Burp as described in Option A.

---

## Usage

### Context menu

Right-click any request in Burp (Proxy, Repeater, Target, etc.) and choose:

> **Send to Repeater (Ctrl+Alt+R)**

The request is sent to a new Repeater tab whose name is derived from the active naming mode.

### Hotkey

The default hotkey is **Ctrl+Alt+R** so it doesn't conflict with Burp's own **Ctrl+R** (*Send to Repeater*).

Press it while any request is focused to send it to a new, auto-named Repeater tab without touching the mouse.

> **Tip:** Want to use **Ctrl+R** instead? Follow these steps:
> 1. Go to **User Interface → Hotkeys** in Burp's settings and clear the *Send to Repeater* binding.
> 2. Enter `Ctrl+R` in the hotkey field in the **Ctrl+R** settings tab and save.
> 3. Unload and reload the extension for the change to take effect.

---

## Configuration

Open the **Ctrl+R** tab in the Burp Suite tab bar.

| Option | Description |
|---|---|
| **Smart Path** *(default)* | Keeps the first and last path segment separated by `[...]`. Query parameters are stripped. Great for REST APIs (e.g. `GET /users/[...]/profile`). |
| **Max Chars** | Truncates the full path + query string to N total characters, keeping the first N/2 and last N/2 joined by `[...]`. Set N in the adjacent field. |
| **Custom Regex** | Matches the raw HTTP request text with your regex. The **first capturing group** is used as the name; if there are no groups, the full match is used. Previously entered patterns are saved in the drop-down. |
| **Hotkey** | The keyboard shortcut registered with Burp. Reload the extension after changing this. |

Settings are saved automatically when you switch between radio buttons. Use **Save Settings** to persist the hotkey.

---

## Building & Development

```bash
# Compile and package
mvn clean package

# The output JAR is at:
target/ctrlr-2026.5.11.jar
```

---

## License

MIT License — see [LICENSE](LICENSE) for details.
