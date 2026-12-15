# Incrio Design Manager

Use the local Figma Desktop plugin for routine work. No network, MCP or package install is required. The existing color plugin manifest and ID are reused. Earlier layout and brand study manifests are retired. The logo stays outside plugin management.

## Workflow

1. Edit tokens.json (sRGB hex, ordered semantic references and component aliases), type.json (role, size, line height, weight and tracking), or ../layout-foundations/tokens.json (dp). Keep existing names and mode order stable.
2. Run `node build.js` in this folder. It runs verify.js, regenerates index.html and contrast.csv, and bundles manager.js, board.js and token data into code.js. Review the generated diff. Run `node ../layout-foundations/preview.js` from this folder for layout changes.
3. In Figma Desktop import this manifest once under Plugins → Development. Open Incrio-UI and run Incrio Design Manager. The initial check reads local styles, proof IDs, variables and alias targets. No file writes occur during inspection.
4. Choose one operation, inspect, then apply only approved changes. Color sync uses modes where supported. Starter in this file accepts one mode per collection, so each appearance uses its own collection of aliases to shared primitives. Switch proofs or rebind the chosen appearance explicitly. Native multi-mode files inherit the parent mode.
5. Verify the read-only report after sync. Review any differences manually before publishing. There is no automatic publishing or Android export.

## Scope and safeguards

- Color and layout sync add missing variables and update values only when the stored baseline still matches. Conflicting values are preserved. Typography adds missing styles only. Resolve conflicting names, renames and migrations manually before syncing. Removed tokens are never automatically deleted.
- Generate one appearance, all proofs, or a standalone widget preview. Managed frame metadata and layer slots identify reruns. Manual layer edits and removed slots are skipped. Keep slot order stable when editing board.js. Reordering or adding layers in the middle requires a migration. Legacy unmanaged previews are preserved.
- To update a screen, widget or existing component, select a single solid-fill layer, choose the binding and inspect the exact selection. Applying explicitly changes its fill binding. Do not apply to protected artwork. Only Phase 6.1 icon masters are created. There is no automatic publication, instance detachment or whole-screen replacement.
- Desktop verification on December 15, 2026 covered import, readback, color sync, four native proofs and repeat sync. All 159 color values and references matched, including 124 aliases. Repeat sync wrote zero values. Layout sync was also verified in Desktop. Typography writes, selected-layer binding, standalone widget generation and multi-mode plan behavior were not exercised on the live file.

## Layout review

Run node build.js after changing diagram definitions or numeric tokens. Run node ../layout-foundations/verify.js for spacing, breakpoint, touch and counter checks. Use Sync layout variables for numeric values alone, or Layout + appearance diagrams to update the managed review board after syncing the values. The combined Layout review + approved color labels operation also marks existing managed For review color proofs Approved. Use that option only with explicit approval of all appearances.

Incrio / Layout contains 52 FLOAT variables including unitless column counts. Direct measurements use variable bindings. The scaled grids, calculated counter positions and labels are generated at build time. Inspect and reapply after source changes. Keep the existing frame and its managed layer order to preserve user edits. Desktop verified frame 21:979 and repeat sync with zero added variables or changed values.
The layout operation extends frame 21:979 in place. It accepts the original 1200 × 2540 frame and preserves custom frame sizes by stopping for review. Sections 09 and 10 use four independent semantic mappings. The original 333 slots remain stable. Desktop verified 762 layers and 52 numeric values after a repeat sync. Run node build.js to enforce the 7:1 small-label and counter checks alongside the full contrast report.

## Phase 6.1

Follow the [manual icon workflow](../iconography/README.md). The existing manifest now includes Mark layout approved, selective SVG icon masters and a four-appearance review board. The SVGs are bundled by build.js. No live icon generation has been performed. Test with node ../iconography/test.js.
