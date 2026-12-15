# Phase 6.1 — Iconography

**For visual review.** Layout is approved. Only icon masters and a review frame are in scope. Buttons, other UI components and Android resources remain on hold.

[Open the offline proof](index.html) · [Action and accessibility catalog](catalog.json) · [Design Manager](../color-foundations/README.md)

## Apply manually in Figma Desktop

1. Open Incrio-UI → Brand Identity with edit access. Close an older running copy of the plugin. Choose Plugins → Development → Incrio Design Manager. If the new operations are missing, use Plugins → Development → Import plugin from manifest and choose the existing design/color-foundations/manifest.json. Do not import the retired manifests.
2. The initial Desktop check is read-only. Expect six text styles, 159 color variables, 124 aliases and zero mismatches on this Starter file. If values are missing, stop and review the report before syncing anything.
3. Select **Mark layout approved** → **Inspect** → **Apply selection**. This changes only the status suffix on the managed layout frame. If it already shows Approved, skip this step.
4. Select **06.1 · Generate selected icons**. Check individual symbol IDs for a subset or **Select all icons** for the complete review. Choose **Inspect**, verify the proposed additions, then **Apply selection**. Expect 13 new masters on the first full run. Inspect again after changing any selection. Existing masters are reused even after renaming or moving them.
5. Select **06.1 · Build icon review** → **Inspect** → **Apply selection**. All 13 masters are required for this board. Generate any IDs reported missing, then repeat. Look for **Incrio / Iconography 06.1 • For review** and **Incrio / Iconography masters** on Brand Identity.
6. At 100% zoom inspect the 16/20/24/32 specimens, check back and undo direction, and compare all four appearance cards with the offline proof. Confirm each review glyph is an instance and each main component contains editable vector geometry. Edit the master to adjust geometry. Check **Generate selected icons** again with all selected. Expected result is zero new masters and 13 preserved. Rebuilding the review focuses the existing frame. It does not overwrite manual edits.

If a name conflict or removed managed node is reported, restore the original or resolve the conflict before rerunning. No icon is published automatically. Keep the approved launcher logo separate.

## Visual language

Use [Google Material Symbols Rounded](https://fonts.google.com/icons) with weight 400, grade 0, optical size 24 and fill 0 by default. Only the selected widget uses fill 1. The [Apple icon guidelines](https://developer.apple.com/design/human-interface-guidelines/icons) inform optical balance, simple silhouettes and consistent weight. The [Material Symbols axes](https://developers.google.com/fonts/docs/material_symbols) define the source style.

| Layout role | Size | Usage |
| --- | ---: | --- |
| Icon/inline | 16 dp | Supporting glyph beside text, never a standalone target |
| Icon/small | 20 dp | Compact metadata and settings |
| Icon/standard | 24 dp | Default master for navigation and actions |
| Icon/feature | 32 dp | Sparse feature or empty-state illustration only |

Center the full 24 × 24 view box on both axes. Preserve built-in side bearings. Align the perceived center to adjacent text, then check asymmetric symbols such as Edit and Undo at actual size. Keep any necessary optical correction within 1 dp inside the master and preserve the target center. Review small sizes for lost counters or merged edges. All specimens scale one optical master. Add a dedicated optical variant only after a legibility problem is confirmed.

## Meaning and accessibility

- Use Add for tracker creation. Keep the counter widget gesture and dot-matrix digits free of decorative plus signs. Pin widget uses the outlined Widgets glyph. The filled example applies only to persistent selection in a widget list. Show label and Hide label describe the next action. Keep Reset distinct from Undo and Sync, with visible text and confirmation.
- Use Text/Primary on ordinary surfaces, Text/Secondary for supplemental context, Action/On on filled actions and Border/Focus for keyboard focus. Selection pairs Text/Link ink with Surface/Selected, a check and a state label. Use Feedback/Error for destructive reset, paired with its label. Disabled pairs Action/On disabled and Action/Disabled plus disabled semantics. Never rely on tint alone or apply blanket opacity. Use the same role across light, dark and both increased-contrast modes.
- Center actionable glyphs in targets of at least 48 × 48 dp, with at least 8 dp clear between adjacent targets. A 24 dp glyph therefore has 12 dp inset on each side. Do not shrink targets when text grows.
- Localize action descriptions using the tracker name. Announce “Undo last Reading increment” for an icon-only action. On a labeled row, let the parent provide the description and suppress the decorative glyph. Expose selected, disabled and toggle state once. For a toggle with a fixed label, announce “Show label” and its checked state. Do not append “button” to spoken names.
- Mirror Back and Undo in RTL once. Preserve the clock direction of History, circular Sync and Reset, check, pencil, eye, close, plus and widget geometry. Mirror container order and start/end padding independently. Verify with TalkBack, keyboard, Arabic or Hebrew, increased contrast and large display settings.

## Assets and validation

The 12 actions and one selected variant come from [Google Material Symbols](https://github.com/google/material-design-icons) under the [Apache 2.0 license](LICENSE). Each original path was downloaded from Google's static service using the pattern https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsrounded/{id}/default/24px.svg. The selected variant uses widgets/fill1/24px.svg. Retain LICENSE with redistribution. No icon font, package, network request at plugin runtime or Android drawable is required.

Run `node design/color-foundations/build.js` and `node design/iconography/test.js` from the repository root. The proof and tests run locally. The test simulates plugin operations and does not establish Desktop compatibility.
