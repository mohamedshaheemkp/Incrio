# Incrio Figma Bridge

Reusable local Figma Desktop bridge plugin for **zero-MCP** design work across Incrio — logos, icons, screens, tokens, and live snapshots. Keeps the same plugin ID so it works in Drafts and any editable file with zero rate limits.

## Two ways to use it

### 1. Live Auto-Bridge (zero copy-paste, MCP replacement)
1. Start the local zero-dependency server:
   ```powershell
   node design/logo-redesign/bridge-server.js
   ```
2. Open **Figma Desktop** → **Plugins → Development → Incrio Figma Bridge** (leave **Live Auto-Bridge** ON — pill turns green **`Live`**).
3. Push commands or capture PNG snapshots straight from the terminal:
   ```powershell
   node design/logo-redesign/bridge-cli.js status
   node design/logo-redesign/bridge-cli.js build all
   node design/logo-redesign/bridge-cli.js snapshot
   node design/logo-redesign/bridge-cli.js push path/to/spec.json
   node design/logo-redesign/bridge-cli.js js "return figma.root.children.map(p => p.name)"
   ```
   Snapshots are saved locally to `design/logo-redesign/.bridge/snapshots/` so they can be inspected visually without MCP.

### 2. Offline / Manual mode (no server needed)
- **Studio tab:** Build/refresh all 6 concepts or a single card, switch dark accent (**Mono / Concept / Mint**), toggle unlit dot sockets & `66dp` safe-zone ring, inspect file/selection, or capture PNG.
- **Bridge tab:** Paste any JSON logo spec, raw `<svg>`, or Figma Plugin JS snippet and apply immediately, or click **Pull SVG** to export a selected Figma node back to chat.
- **Log tab:** Timestamped action history with copy/clear.

## Safety
- `manifest.json` keeps `"allowedDomains": ["none"]` and restricts local bridge access strictly to `devAllowedDomains` (`http://127.0.0.1:4182` and `http://localhost:4182`).
- `bridge-server.js` binds strictly to `127.0.0.1` — zero external network traffic, zero npm packages.

## Editing logo concepts
Edit `concepts.js` and run `node design/logo-redesign/build.js` to regenerate `code.js`, offline `preview.html`, and standalone SVGs under `svg/`.
