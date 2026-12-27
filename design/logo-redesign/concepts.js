// Single source of truth for the active Incrio logo design.
// All marks use viewBox="0 0 100 100" with {{FILL}}, {{ACCENT}}, and {{GHOST}} tokens.
// Edit this file and run `node build.js` to refresh code.js, svg/*.svg, and preview.html.

const CONCEPTS = [
  {
    id: 'flat-bars',
    label: 'SELECTED · V3',
    tag: 'FLAT 2D',
    name: 'Flat Ascending Bars + Dot',
    tagline: 'Minimal flat 2D adaptive icon: matte obsidian base, muted slate leading bars, and crisp white i bar + dot. Zero glass, gradients, or glows.',
    notes: 'Bars 16×24 / 36 / 48 (rx=8), exact +12 step rhythm, dot r=8. Adaptive scale 0.68 inside 66dp safe zone. Leading bars #7E8088 (~4.9:1), hero i #F5F5F7 (~17.7:1) on #0E0E10.',
    svg: `<svg width="100" height="100" viewBox="0 0 100 100" fill="none" xmlns="http://www.w3.org/2000/svg">
  <rect x="17" y="62" width="16" height="24" rx="8" fill="{{FILL}}"/>
  <rect x="42" y="50" width="16" height="36" rx="8" fill="{{FILL}}"/>
  <rect x="67" y="38" width="16" height="48" rx="8" fill="{{ACCENT}}"/>
  <circle cx="75" cy="22" r="8" fill="{{ACCENT}}"/>
</svg>`,
    iconAccentHex: '#F5F5F7',
    hasGhostDots: false,
    adaptiveScale: 0.68,
    adaptiveOffsetY: 0,
    glowStyle: 'flat'
  }
];

if (typeof module !== 'undefined') module.exports = { CONCEPTS };
