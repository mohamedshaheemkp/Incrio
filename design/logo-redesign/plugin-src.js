// Source for Incrio Figma Bridge (`code.js`).
// Bundled with concepts.js by `node build.js` into self-contained `code.js`.

const PAGE_NAME = '05 · Logo Redesign';

const PALETTE = {
  pageBg: { r: 0.039, g: 0.039, b: 0.047 },        // #0A0A0C
  cardBg: { r: 0.067, g: 0.067, b: 0.075 },        // #111113
  cardBorder: { r: 0.165, g: 0.165, b: 0.188 },    // #2A2A30
  divider: { r: 0.125, g: 0.125, b: 0.141 },       // #202024
  oled: { r: 0, g: 0, b: 0 },                      // #000000
  sizeTile: { r: 0.094, g: 0.094, b: 0.106 },      // #18181B
  lightCanvas: { r: 0.961, g: 0.961, b: 0.969 },   // #F5F5F7
  lightCard: { r: 1, g: 1, b: 1 },                 // #FFFFFF
  lightBorder: { r: 0.855, g: 0.855, b: 0.875 },   // #DADADF
  inkDark: { r: 0.043, g: 0.043, b: 0.051 },       // #0B0B0D
  inkLight: { r: 0.961, g: 0.961, b: 0.969 },      // #F5F5F7
  bodyText: { r: 0.722, g: 0.722, b: 0.753 },      // #B8B8C0 (high contrast)
  labelText: { r: 0.557, g: 0.557, b: 0.588 },     // #8E8E96 (readable micro-labels)
  noteText: { r: 0.596, g: 0.596, b: 0.627 },      // #9898A0
  mint: { r: 0.604, g: 0.941, b: 0.796 },          // #9AF0CB
  safeZone: { r: 0.204, g: 0.780, b: 0.349 },      // #34C759
  themedBg: { r: 0.898, g: 0.949, b: 0.918 },      // #E5F2EA (Material You light green surface)
  themedFg: { r: 0.086, g: 0.298, b: 0.180 }       // #164C2E
};

const CARD_W = 468;
const CARD_PAD = 24;
const INNER_W = CARD_W - CARD_PAD * 2; // 420
const CARD_GAP = 28;

function solid(color, opacity) {
  const paint = { type: 'SOLID', color };
  if (typeof opacity === 'number') paint.opacity = opacity;
  return paint;
}

function resolveAccentHex(concept, accentMode) {
  if (accentMode === 'none') return '#F5F5F7';
  if (accentMode === 'mint') return '#9AF0CB';
  return concept.iconAccentHex || '#F5F5F7';
}

function fillSvg(svgTemplate, opts) {
  let out = svgTemplate;
  const fill = opts.fill || '#F5F5F7';
  const accent = opts.accent || fill;
  const ghost = opts.ghost || 'rgba(255,255,255,0.14)';
  out = out.replace(/\{\{FILL\}\}/g, fill);
  out = out.replace(/\{\{ACCENT\}\}/g, accent);
  out = out.replace(/\{\{GHOST\}\}/g, ghost);
  if (!/width=/.test(out)) out = out.replace('<svg ', '<svg width="100" height="100" ');
  if (!/xmlns=/.test(out)) out = out.replace('<svg ', '<svg xmlns="http://www.w3.org/2000/svg" ');
  return out;
}

function pickSvgSource(concept, useGhosts) {
  return (useGhosts && concept.svgWithGhosts) ? concept.svgWithGhosts : concept.svg;
}

async function resolveFonts() {
  const available = await figma.listAvailableFontsAsync();
  const has = (fam, style) => available.some(f => f.fontName.family === fam && f.fontName.style === style);
  const pick = (preferredStyle) => {
    if (has('Inter', preferredStyle)) return { family: 'Inter', style: preferredStyle };
    if (has('Inter', 'Regular')) return { family: 'Inter', style: 'Regular' };
    if (has('Roboto', preferredStyle)) return { family: 'Roboto', style: preferredStyle };
    return available[0].fontName;
  };
  const fonts = {
    regular: pick('Regular'),
    medium: pick('Medium'),
    semiBold: pick('Semi Bold'),
    bold: pick('Bold')
  };
  const loaded = new Set();
  for (const key of Object.keys(fonts)) {
    const f = fonts[key];
    const id = f.family + '::' + f.style;
    if (!loaded.has(id)) {
      await figma.loadFontAsync(f);
      loaded.add(id);
    }
  }
  return fonts;
}

function makeText(str, size, font, color, tracking) {
  const t = figma.createText();
  t.fontName = font;
  t.fontSize = size;
  t.characters = str;
  t.fills = [solid(color)];
  if (typeof tracking === 'number') t.letterSpacing = { unit: 'PIXELS', value: tracking };
  return t;
}

function makeAuto(dir, props) {
  const f = figma.createFrame();
  f.layoutMode = dir;
  f.primaryAxisSizingMode = 'AUTO';
  f.counterAxisSizingMode = 'AUTO';
  f.fills = [];
  if (props) {
    for (const k of Object.keys(props)) f[k] = props[k];
  }
  return f;
}

function makeDivider() {
  const d = figma.createRectangle();
  d.name = 'divider';
  d.resize(INNER_W, 1);
  d.fills = [solid(PALETTE.divider)];
  return d;
}

function createMarkNode(svgString, size, name) {
  const node = figma.createNodeFromSvg(svgString);
  node.name = name || 'mark';
  node.fills = [];
  node.resize(size, size);
  return node;
}

function buildAdaptivePreview(concept, opts, fonts) {
  const row = makeAuto('HORIZONTAL', {
    name: 'adaptive-masks',
    itemSpacing: 16
  });
  row.resize(INNER_W, 100);
  row.primaryAxisSizingMode = 'FIXED';
  row.counterAxisSizingMode = 'AUTO';
  row.primaryAxisAlignItems = 'SPACE_BETWEEN';

  const masks = [
    { label: 'Circle', radius: 54, mode: 'dark' },
    { label: 'Squircle', radius: 26, mode: 'dark' },
    { label: 'Rounded', radius: 18, mode: 'dark' },
    { label: 'Themed', radius: 54, mode: 'themed' }
  ];

  const src = pickSvgSource(concept, opts.showGhosts);
  const accent = resolveAccentHex(concept, opts.accentMode);
  const scale = concept.adaptiveScale || 0.7;
  const tileSize = 82;
  const markSize = Math.round(tileSize * (100 / 108) * scale);

  for (const m of masks) {
    const col = makeAuto('VERTICAL', { name: 'mask-' + m.label.toLowerCase(), itemSpacing: 6, counterAxisAlignItems: 'CENTER' });
    const tile = figma.createFrame();
    tile.name = m.label + ' 108dp';
    tile.resize(tileSize, tileSize);
    tile.cornerRadius = Math.round(m.radius * (tileSize / 108));
    tile.clipsContent = true;

    if (m.mode === 'themed') {
      tile.fills = [solid(PALETTE.themedBg)];
      const themedMark = createMarkNode(
        fillSvg(concept.svg, { fill: '#164C2E', accent: '#164C2E' }),
        markSize,
        'themed-mark'
      );
      themedMark.x = Math.round((tileSize - markSize) / 2);
      themedMark.y = Math.round((tileSize - markSize) / 2) + (concept.adaptiveOffsetY || 0);
      tile.appendChild(themedMark);
    } else {
      tile.fills = concept.glowStyle === 'flat'
        ? [solid({ r: 0.055, g: 0.055, b: 0.063 })] // #0E0E10 solid matte obsidian
        : concept.glowStyle === 'liquid-glass'
        ? [{
            type: 'GRADIENT_LINEAR',
            gradientTransform: [[0.85, 0.85, 0.0], [-0.85, 0.85, 0.5]],
            gradientStops: [
              { position: 0, color: { r: 0.118, g: 0.129, b: 0.149, a: 1 } },
              { position: 0.52, color: { r: 0.067, g: 0.075, b: 0.086, a: 1 } },
              { position: 1, color: { r: 0.035, g: 0.039, b: 0.047, a: 1 } }
            ]
          }]
        : [{
            type: 'GRADIENT_LINEAR',
            gradientTransform: [[0.85, 0.85, 0.0], [-0.85, 0.85, 0.5]],
            gradientStops: [
              { position: 0, color: { r: 0.145, g: 0.157, b: 0.173, a: 1 } },
              { position: 0.55, color: { r: 0.094, g: 0.102, b: 0.114, a: 1 } },
              { position: 1, color: { r: 0.055, g: 0.059, b: 0.067, a: 1 } }
            ]
          }];

      if (concept.glowStyle === 'liquid-glass') {
        // Subtle radial ambient sheen matching ic_launcher_background.xml
        const sheen = figma.createEllipse();
        sheen.name = 'ambient-sheen';
        const sheenSize = Math.round(tileSize * 0.85);
        sheen.resize(sheenSize, sheenSize);
        sheen.x = Math.round(tileSize * 0.63 - sheenSize / 2);
        sheen.y = Math.round(tileSize * 0.59 - sheenSize / 2);
        sheen.fills = [{
          type: 'GRADIENT_RADIAL',
          gradientTransform: [[1, 0, 0], [0, 1, 0]],
          gradientStops: [
            { position: 0, color: { r: 0.525, g: 0.722, b: 0.659, a: 0.18 } },
            { position: 0.48, color: { r: 0.314, g: 0.416, b: 0.388, a: 0.07 } },
            { position: 1, color: { r: 0.035, g: 0.039, b: 0.047, a: 0 } }
          ]
        }];
        tile.appendChild(sheen);

        // Outer concentric iOS Liquid Glass squircle bezel (58/108)
        const outerBezel = figma.createRectangle();
        outerBezel.name = 'glass-outer-bezel';
        const obSize = Math.round(tileSize * (58 / 108));
        outerBezel.resize(obSize, obSize);
        outerBezel.x = Math.round((tileSize - obSize) / 2);
        outerBezel.y = Math.round((tileSize - obSize) / 2);
        outerBezel.cornerRadius = Math.round(obSize * 0.30);
        outerBezel.cornerSmoothing = 0.6;
        outerBezel.fills = [];
        outerBezel.strokes = [{
          type: 'GRADIENT_LINEAR',
          gradientTransform: [[0.85, 0.85, 0], [-0.85, 0.85, 0.5]],
          gradientStops: [
            { position: 0, color: { r: 1, g: 1, b: 1, a: 0.8 } },
            { position: 0.28, color: { r: 1, g: 1, b: 1, a: 0.15 } },
            { position: 0.72, color: { r: 1, g: 1, b: 1, a: 0.1 } },
            { position: 1, color: { r: 0.894, g: 1, b: 0.953, a: 0.7 } }
          ]
        }];
        outerBezel.strokeWeight = 0.9;
        tile.appendChild(outerBezel);

        // Inner frosted glass card (54/108, inside 66dp safe zone)
        const innerCard = figma.createRectangle();
        innerCard.name = 'glass-inner-card';
        const icSize = Math.round(tileSize * (54 / 108));
        innerCard.resize(icSize, icSize);
        innerCard.x = Math.round((tileSize - icSize) / 2);
        innerCard.y = Math.round((tileSize - icSize) / 2);
        innerCard.cornerRadius = Math.round(icSize * 0.28);
        innerCard.cornerSmoothing = 0.6;
        innerCard.fills = [{
          type: 'GRADIENT_LINEAR',
          gradientTransform: [[0.85, 0.85, 0], [-0.85, 0.85, 0.5]],
          gradientStops: [
            { position: 0, color: { r: 1, g: 1, b: 1, a: 0.09 } },
            { position: 0.48, color: { r: 1, g: 1, b: 1, a: 0.02 } },
            { position: 1, color: { r: 0.604, g: 0.941, b: 0.796, a: 0.06 } }
          ]
        }];
        innerCard.strokes = [{
          type: 'GRADIENT_LINEAR',
          gradientTransform: [[0.85, 0.85, 0], [-0.85, 0.85, 0.5]],
          gradientStops: [
            { position: 0, color: { r: 1, g: 1, b: 1, a: 0.28 } },
            { position: 0.5, color: { r: 1, g: 1, b: 1, a: 0.07 } },
            { position: 1, color: { r: 0.902, g: 1, b: 0.953, a: 0.3 } }
          ]
        }];
        innerCard.strokeWeight = 0.6;
        tile.appendChild(innerCard);

        // Soft diffused backlit halo behind hero bar 3 + dot
        const halo = createMarkNode(
          fillSvg(concept.svg, { fill: 'rgba(154,240,203,0)', accent: '#9AF0CB' }),
          markSize,
          'hero-mint-halo'
        );
        halo.x = Math.round((tileSize - markSize) / 2);
        halo.y = Math.round((tileSize - markSize) / 2) + (concept.adaptiveOffsetY || 0);
        halo.effects = [{ type: 'LAYER_BLUR', radius: 4, visible: true }];
        halo.opacity = 0.32;
        tile.appendChild(halo);
      }

      if (concept.glowStyle === 'mint' || concept.glowStyle === 'subtle-rim') {
        const glow = createMarkNode(
          fillSvg(concept.svg, { fill: '#9AF0CB', accent: '#9AF0CB', ghost: 'rgba(154,240,203,0)' }),
          markSize,
          'mint-glow'
        );
        glow.x = Math.round((tileSize - markSize) / 2) + 2;
        glow.y = Math.round((tileSize - markSize) / 2) + 2 + (concept.adaptiveOffsetY || 0);
        glow.effects = [{
          type: 'LAYER_BLUR',
          radius: concept.glowStyle === 'mint' ? 6 : 3.5,
          visible: true
        }];
        glow.opacity = concept.glowStyle === 'mint' ? 0.55 : 0.3;
        tile.appendChild(glow);
      }

      const mark = createMarkNode(
        concept.glowStyle === 'flat'
          ? fillSvg(src, { fill: '#7E8088', accent: '#F5F5F7', ghost: 'rgba(255,255,255,0.14)' })
          : concept.glowStyle === 'liquid-glass'
          ? fillSvg(src, { fill: '#2B3038', accent: '#E8F4F0', ghost: 'rgba(255,255,255,0.14)' })
          : fillSvg(src, { fill: '#F5F5F7', accent: accent, ghost: 'rgba(255,255,255,0.14)' }),
        markSize,
        'fg-mark'
      );
      mark.x = Math.round((tileSize - markSize) / 2);
      mark.y = Math.round((tileSize - markSize) / 2) + (concept.adaptiveOffsetY || 0);
      tile.appendChild(mark);
    }

    if (opts.showSafeZone && m.mode === 'dark') {
      const ring = figma.createEllipse();
      ring.name = 'safe-zone-66dp';
      const rz = Math.round(tileSize * (66 / 108));
      ring.resize(rz, rz);
      ring.x = Math.round((tileSize - rz) / 2);
      ring.y = Math.round((tileSize - rz) / 2);
      ring.fills = [];
      ring.strokes = [solid(PALETTE.safeZone, 0.55)];
      ring.strokeWeight = 1;
      ring.dashPattern = [3, 3];
      tile.appendChild(ring);
    }

    col.appendChild(tile);
    col.appendChild(makeText(m.label, 10, fonts.medium, PALETTE.labelText));
    row.appendChild(col);
  }

  return row;
}

function buildLockup(svgStr, dark, fonts, width) {
  const pill = makeAuto('HORIZONTAL', {
    name: dark ? 'lockup-dark' : 'lockup-light',
    itemSpacing: 10,
    counterAxisAlignItems: 'CENTER',
    primaryAxisAlignItems: 'CENTER',
    paddingTop: 13,
    paddingBottom: 13,
    cornerRadius: 14
  });
  pill.resize(width, 50);
  pill.primaryAxisSizingMode = 'FIXED';
  pill.counterAxisSizingMode = 'FIXED';
  pill.fills = [solid(dark ? PALETTE.oled : PALETTE.lightCanvas)];
  pill.strokes = [solid(dark ? PALETTE.cardBorder : PALETTE.lightBorder)];
  pill.strokeWeight = 1;
  pill.appendChild(createMarkNode(svgStr, 24, 'lockup-symbol'));
  pill.appendChild(makeText('Incrio.', 21, fonts.medium, dark ? PALETTE.inkLight : PALETTE.inkDark, -0.6));
  return pill;
}

function buildCard(concept, opts, fonts) {
  const card = makeAuto('VERTICAL', {
    name: 'logo-card::' + concept.id,
    itemSpacing: 18,
    paddingLeft: CARD_PAD,
    paddingRight: CARD_PAD,
    paddingTop: 22,
    paddingBottom: 24,
    cornerRadius: 24
  });
  card.resize(CARD_W, 100);
  card.primaryAxisSizingMode = 'AUTO';
  card.counterAxisSizingMode = 'FIXED';
  card.fills = [solid(PALETTE.cardBg)];
  card.strokes = [solid(PALETTE.cardBorder)];
  card.strokeWeight = 1;

  // Header with crisp right-aligned status tag
  const header = makeAuto('VERTICAL', { name: 'header', itemSpacing: 6 });
  const topRow = makeAuto('HORIZONTAL', { name: 'meta-row', counterAxisAlignItems: 'CENTER' });
  topRow.resize(INNER_W, 20);
  topRow.primaryAxisSizingMode = 'FIXED';
  topRow.counterAxisSizingMode = 'AUTO';
  topRow.primaryAxisAlignItems = 'SPACE_BETWEEN';

  const leftMeta = makeAuto('HORIZONTAL', { name: 'id-row', itemSpacing: 6, counterAxisAlignItems: 'CENTER' });
  leftMeta.appendChild(makeText(concept.label || 'CONCEPT', 10, fonts.semiBold, concept.id === 'current' ? PALETTE.labelText : PALETTE.mint, 1.2));
  leftMeta.appendChild(makeText('· ' + concept.id, 10, fonts.regular, PALETTE.labelText));
  topRow.appendChild(leftMeta);

  if (concept.tag) {
    const badge = makeAuto('HORIZONTAL', {
      name: 'tag-pill',
      paddingLeft: 8,
      paddingRight: 8,
      paddingTop: 3,
      paddingBottom: 3,
      cornerRadius: 999
    });
    badge.fills = [solid(concept.id === 'current' ? PALETTE.sizeTile : PALETTE.mint, concept.id === 'current' ? 1 : 0.14)];
    badge.appendChild(makeText(concept.tag, 9, fonts.semiBold, concept.id === 'current' ? PALETTE.labelText : PALETTE.mint, 0.8));
    topRow.appendChild(badge);
  }
  header.appendChild(topRow);

  header.appendChild(makeText(concept.name, 22, fonts.semiBold, PALETTE.inkLight, -0.5));
  const tag = makeText(concept.tagline || '', 12.5, fonts.regular, PALETTE.bodyText);
  tag.resize(INNER_W, 20);
  tag.textAutoResize = 'HEIGHT';
  header.appendChild(tag);
  card.appendChild(header);

  // Hero tiles (3 × 132 + 2 × 12 = 420)
  const heroRow = makeAuto('HORIZONTAL', { name: 'hero-tiles', itemSpacing: 12 });
  const src = pickSvgSource(concept, opts.showGhosts);
  const darkAccent = resolveAccentHex(concept, opts.accentMode);
  const tileConfigs = [
    { name: 'OLED', bg: PALETTE.oled, fill: '#F5F5F7', accent: darkAccent, ghost: 'rgba(255,255,255,0.14)', border: PALETTE.cardBorder },
    { name: 'Light', bg: PALETTE.lightCanvas, fill: '#0B0B0D', accent: '#0B0B0D', ghost: 'rgba(11,11,13,0.11)', border: PALETTE.lightBorder },
    { name: 'Mono', bg: PALETTE.lightCard, fill: '#000000', accent: '#000000', ghost: 'rgba(0,0,0,0.08)', border: PALETTE.lightBorder }
  ];

  for (const tc of tileConfigs) {
    const t = makeAuto('VERTICAL', {
      name: 'tile-' + tc.name.toLowerCase(),
      itemSpacing: 8,
      counterAxisAlignItems: 'CENTER',
      primaryAxisAlignItems: 'CENTER',
      paddingTop: 18,
      paddingBottom: 14,
      cornerRadius: 20
    });
    t.resize(132, 132);
    t.primaryAxisSizingMode = 'FIXED';
    t.counterAxisSizingMode = 'FIXED';
    t.fills = [solid(tc.bg)];
    t.strokes = [solid(tc.border)];
    t.strokeWeight = 1;
    t.appendChild(createMarkNode(
      fillSvg(tc.name === 'Mono' ? concept.svg : src, { fill: tc.fill, accent: tc.accent, ghost: tc.ghost }),
      72,
      'mark-' + tc.name.toLowerCase()
    ));
    t.appendChild(makeText(tc.name, 10, fonts.medium, PALETTE.labelText));
    heroRow.appendChild(t);
  }
  card.appendChild(heroRow);

  // Equal-width lockups (2 × 204 + 12 = 420)
  const lockRow = makeAuto('HORIZONTAL', { name: 'lockups', itemSpacing: 12 });
  lockRow.appendChild(buildLockup(fillSvg(concept.svg, { fill: '#F5F5F7', accent: darkAccent }), true, fonts, 204));
  lockRow.appendChild(buildLockup(fillSvg(concept.svg, { fill: '#0B0B0D', accent: '#0B0B0D' }), false, fonts, 204));
  card.appendChild(lockRow);

  card.appendChild(makeDivider());

  // Adaptive icon section
  const adaptiveSec = makeAuto('VERTICAL', { name: 'adaptive-section', itemSpacing: 10 });
  adaptiveSec.appendChild(makeText('ADAPTIVE ICON MASKS · 108dp + 66dp SAFE ZONE', 9.5, fonts.semiBold, PALETTE.labelText, 0.9));
  adaptiveSec.appendChild(buildAdaptivePreview(concept, opts, fonts));
  card.appendChild(adaptiveSec);

  // Framed optical legibility strip
  const sizeSec = makeAuto('VERTICAL', { name: 'optical-section', itemSpacing: 10 });
  sizeSec.appendChild(makeText('OPTICAL LEGIBILITY CHECK · 48 / 32 / 24 / 16 px', 9.5, fonts.semiBold, PALETTE.labelText, 0.9));
  const sizes = makeAuto('HORIZONTAL', { name: 'size-strip', itemSpacing: 14, counterAxisAlignItems: 'MAX' });
  for (const spec of [{ px: 48, box: 64 }, { px: 32, box: 50 }, { px: 24, box: 42 }, { px: 16, box: 34 }]) {
    const sc = makeAuto('VERTICAL', { name: 'sz-' + spec.px, itemSpacing: 5, counterAxisAlignItems: 'CENTER' });
    const box = makeAuto('HORIZONTAL', {
      name: 'frame-' + spec.px,
      primaryAxisAlignItems: 'CENTER',
      counterAxisAlignItems: 'CENTER',
      cornerRadius: 10
    });
    box.resize(spec.box, spec.box);
    box.primaryAxisSizingMode = 'FIXED';
    box.counterAxisSizingMode = 'FIXED';
    box.fills = [solid(PALETTE.sizeTile)];
    box.strokes = [solid(PALETTE.divider)];
    box.strokeWeight = 1;
    box.appendChild(createMarkNode(
      fillSvg(concept.svg, { fill: '#F5F5F7', accent: darkAccent }),
      spec.px,
      'mark-' + spec.px
    ));
    sc.appendChild(box);
    sc.appendChild(makeText(spec.px + 'px', 10, fonts.regular, PALETTE.labelText));
    sizes.appendChild(sc);
  }
  sizeSec.appendChild(sizes);
  card.appendChild(sizeSec);

  if (concept.notes) {
    const note = makeText(concept.notes, 11, fonts.regular, PALETTE.noteText);
    note.resize(INNER_W, 18);
    note.textAutoResize = 'HEIGHT';
    card.appendChild(note);
  }

  return card;
}

async function getOrCreatePage() {
  let page = figma.root.children.find(p => p.name === PAGE_NAME);
  if (!page) {
    page = figma.createPage();
    page.name = PAGE_NAME;
  }
  await figma.setCurrentPageAsync(page);
  page.backgrounds = [solid(PALETTE.pageBg)];
  return page;
}

function getOrCreateBoard(page, fonts) {
  let board = page.children.find(n => n.type === 'FRAME' && n.name === 'Incrio Logo Redesign Board');
  if (board) {
    const grid = board.children.find(n => n.name === 'concepts-grid');
    if (grid && Math.round(grid.width) !== CARD_W * 3 + CARD_GAP * 2) {
      grid.resize(CARD_W * 3 + CARD_GAP * 2, grid.height);
    }
    return board;
  }

  board = figma.createFrame();
  board.name = 'Incrio Logo Redesign Board';
  board.layoutMode = 'VERTICAL';
  board.primaryAxisSizingMode = 'AUTO';
  board.counterAxisSizingMode = 'AUTO';
  board.itemSpacing = 36;
  board.paddingLeft = 56;
  board.paddingRight = 56;
  board.paddingTop = 52;
  board.paddingBottom = 64;
  board.fills = [solid(PALETTE.pageBg)];
  board.x = 0;
  board.y = 0;

  const head = makeAuto('VERTICAL', { name: 'board-header', itemSpacing: 8 });
  head.appendChild(makeText('INCRIO · BRAND EXPLORATION · BRIDGE V2', 11, fonts.semiBold, PALETTE.mint, 1.4));
  head.appendChild(makeText('Logo Redesign Studio', 40, fonts.semiBold, PALETTE.inkLight, -1.1));
  const sub = makeText(
    'Generated locally via Incrio Figma Bridge (zero MCP calls). Every mark is an editable vector on a 100×100 grid with light, OLED, monochrome, Android 108dp adaptive masks, Material You themed preview, and framed optical size checks.',
    14, fonts.regular, PALETTE.bodyText
  );
  sub.resize(900, 20);
  sub.textAutoResize = 'HEIGHT';
  head.appendChild(sub);
  board.appendChild(head);

  const grid = figma.createFrame();
  grid.name = 'concepts-grid';
  grid.layoutMode = 'HORIZONTAL';
  grid.layoutWrap = 'WRAP';
  grid.primaryAxisSizingMode = 'FIXED';
  grid.counterAxisSizingMode = 'AUTO';
  grid.itemSpacing = CARD_GAP;
  grid.counterAxisSpacing = CARD_GAP;
  const gridCols = Math.max(1, Math.min(3, CONCEPTS.length));
  grid.resize(CARD_W * gridCols + CARD_GAP * (gridCols - 1), 100);
  grid.fills = [];
  board.appendChild(grid);

  page.appendChild(board);
  return board;
}

function upsertCard(grid, concept, opts, fonts) {
  const targetName = 'logo-card::' + concept.id;
  const existingIdx = grid.children.findIndex(n => n.name === targetName);
  const newCard = buildCard(concept, opts, fonts);
  if (existingIdx >= 0) {
    const old = grid.children[existingIdx];
    grid.insertChild(existingIdx, newCard);
    old.remove();
    return 'updated';
  }
  grid.appendChild(newCard);
  return 'created';
}

function parseBridgePayload(raw, fallbackSlot) {
  const trimmed = String(raw || '').trim();
  if (!trimmed) throw new Error('Paste an SVG or JSON spec first.');

  if (trimmed.startsWith('<svg')) {
    const id = fallbackSlot || 'custom-1';
    return {
      id,
      label: 'BRIDGE · CUSTOM',
      tag: 'CUSTOM',
      name: 'Custom Iteration (' + id + ')',
      tagline: 'Applied directly via Incrio Figma Bridge.',
      notes: 'Tweak in Figma or push an updated SVG/JSON spec.',
      svg: trimmed
        .replace(/fill="(?!none)[^"]*"/gi, 'fill="{{FILL}}"')
        .replace(/stroke="(?!none)[^"]*"/gi, 'stroke="{{FILL}}"'),
      iconAccentHex: '#34C759',
      adaptiveScale: 0.7,
      adaptiveOffsetY: 0,
      glowStyle: 'none'
    };
  }

  const obj = JSON.parse(trimmed);
  if (!obj.svg || typeof obj.svg !== 'string') {
    throw new Error('JSON spec must include an "svg" string field.');
  }
  const id = fallbackSlot || obj.id || 'custom-1';
  return Object.assign({
    id,
    label: 'BRIDGE · UPDATE',
    tag: obj.tag || 'ITERATION',
    name: obj.name || id,
    tagline: obj.tagline || 'Updated via Incrio Figma Bridge.',
    notes: obj.notes || '',
    iconAccentHex: obj.iconAccentHex || '#34C759',
    adaptiveScale: obj.adaptiveScale || 0.7,
    adaptiveOffsetY: obj.adaptiveOffsetY || 0,
    glowStyle: obj.glowStyle || 'none',
    hasGhostDots: Boolean(obj.svgWithGhosts)
  }, obj, { id });
}

function bytesToBase64(bytes) {
  const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/';
  let out = '';
  for (let i = 0; i < bytes.length; i += 3) {
    const b1 = bytes[i];
    const b2 = i + 1 < bytes.length ? bytes[i + 1] : 0;
    const b3 = i + 2 < bytes.length ? bytes[i + 2] : 0;
    out += chars[b1 >> 2];
    out += chars[((b1 & 3) << 4) | (b2 >> 4)];
    out += i + 1 < bytes.length ? chars[((b2 & 15) << 2) | (b3 >> 6)] : '=';
    out += i + 2 < bytes.length ? chars[b3 & 63] : '=';
  }
  return out;
}

figma.showUI(__html__, { width: 380, height: 560, themeColors: false });

figma.ui.postMessage({
  type: 'init',
  concepts: CONCEPTS.map(c => ({ id: c.id, label: c.label, name: c.name })),
  message: 'Ready. ' + CONCEPTS.length + ' concepts loaded (' + figma.root.children.length + ' pages in file).'
});

figma.ui.onmessage = async (msg) => {
  const _bridgeId = msg._bridgeId || null;
  const reply = (payload) => figma.ui.postMessage(Object.assign({}, payload, _bridgeId ? { _bridgeId } : {}));

  try {
    if (msg.type === 'inspect') {
      const pages = figma.root.children.map(p => ({ id: p.id, name: p.name }));
      const logoPage = figma.root.children.find(p => p.name === PAGE_NAME);
      const cards = logoPage
        ? logoPage.findAll(n => n.name.startsWith('logo-card::')).map(n => n.name.replace('logo-card::', ''))
        : [];
      reply({
        type: 'status',
        pages,
        cards,
        message: 'Pages: ' + pages.map(p => p.name).join(', ') + '\nCards: ' + (cards.length ? cards.join(', ') : 'none yet')
      });
      return;
    }

    if (msg.type === 'inspect-selection') {
      const sel = figma.currentPage.selection;
      if (!sel.length) {
        reply({ type: 'status', message: 'Nothing selected on "' + figma.currentPage.name + '".' });
        return;
      }
      const n = sel[0];
      const info = {
        id: n.id,
        name: n.name,
        type: n.type,
        w: Math.round(n.width),
        h: Math.round(n.height),
        x: Math.round(n.x),
        y: Math.round(n.y),
        children: 'children' in n ? n.children.length : 0
      };
      reply({
        type: 'status',
        selection: info,
        message: n.type + ' "' + n.name + '" (' + info.w + '×' + info.h + ' at ' + info.x + ',' + info.y + ', children: ' + info.children + ')'
      });
      return;
    }

    if (msg.type === 'build') {
      const fonts = await resolveFonts();
      const page = await getOrCreatePage();
      const board = getOrCreateBoard(page, fonts);
      const grid = board.children.find(n => n.name === 'concepts-grid');

      const targets = (!msg.target || msg.target === 'all')
        ? CONCEPTS
        : CONCEPTS.filter(c => c.id === msg.target);

      if (!targets.length) throw new Error('Unknown concept target: ' + msg.target);

      const opts = {
        accentMode: msg.accentMode || 'default',
        showGhosts: msg.showGhosts !== false,
        showSafeZone: msg.showSafeZone !== false
      };

      let created = 0, updated = 0, removed = 0;
      if (!msg.target || msg.target === 'all') {
        const keepNames = new Set(targets.map(c => 'logo-card::' + c.id));
        for (const child of [...grid.children]) {
          if (!keepNames.has(child.name)) {
            child.remove();
            removed++;
          }
        }
        const gridCols = Math.max(1, Math.min(3, targets.length));
        grid.resize(CARD_W * gridCols + CARD_GAP * (gridCols - 1), Math.max(100, Math.round(grid.height)));
      }
      for (const c of targets) {
        const res = upsertCard(grid, c, opts, fonts);
        if (res === 'created') created++; else updated++;
      }

      figma.viewport.scrollAndZoomIntoView([board]);
      reply({
        type: 'status',
        created,
        updated,
        removed,
        pageId: page.id,
        boardId: board.id,
        message: 'Board synced on "' + PAGE_NAME + '" (created ' + created + ', updated ' + updated + ', removed ' + removed + ').'
      });
      return;
    }

    if (msg.type === 'bridge-apply') {
      const spec = msg.concept ? msg.concept : parseBridgePayload(msg.payload, msg.slot);
      const fonts = await resolveFonts();
      const page = await getOrCreatePage();
      const board = getOrCreateBoard(page, fonts);
      const grid = board.children.find(n => n.name === 'concepts-grid');

      const opts = {
        accentMode: msg.accentMode || 'default',
        showGhosts: msg.showGhosts !== false,
        showSafeZone: msg.showSafeZone !== false
      };

      const res = upsertCard(grid, spec, opts, fonts);
      const card = grid.children.find(n => n.name === 'logo-card::' + spec.id);
      if (card) figma.viewport.scrollAndZoomIntoView([card]);
      reply({
        type: 'status',
        action: res,
        id: spec.id,
        message: 'Bridge ' + res + ' "' + spec.id + '" (' + spec.name + ').'
      });
      return;
    }

    if (msg.type === 'run-js') {
      const code = String(msg.code || '').trim();
      if (!code) throw new Error('No JS code provided.');
      const AsyncFunction = Object.getPrototypeOf(async function () {}).constructor;
      const fn = new AsyncFunction('figma', 'CONCEPTS', 'resolveFonts', code);
      const result = await fn(figma, CONCEPTS, resolveFonts);
      reply({
        type: 'status',
        result: result === undefined ? null : result,
        message: 'JS executed: ' + (result === undefined ? 'ok' : JSON.stringify(result).slice(0, 220))
      });
      return;
    }

    if (msg.type === 'export-selection') {
      const sel = figma.currentPage.selection;
      if (!sel.length) {
        reply({ type: 'status', error: 'No selection', message: 'Select a vector or frame first.' });
        return;
      }
      const node = sel[0];
      const svg = await node.exportAsync({ format: 'SVG_STRING' });
      reply({
        type: 'export',
        name: node.name,
        svg,
        message: 'Exported "' + node.name + '" (' + svg.length + ' chars SVG).'
      });
      return;
    }

    if (msg.type === 'snapshot') {
      let node = null;
      if (msg.nodeId) node = await figma.getNodeByIdAsync(msg.nodeId);
      else if (msg.nodeName) node = figma.currentPage.findOne(n => n.name === msg.nodeName);
      else if (figma.currentPage.selection.length) node = figma.currentPage.selection[0];
      else node = figma.currentPage.findOne(n => n.name === 'Incrio Logo Redesign Board') || figma.currentPage.children[0];

      if (!node) throw new Error('No target node found for snapshot.');
      const maxDim = msg.maxDimension || 1200;
      const scale = Math.min(2, maxDim / Math.max(node.width || 1, node.height || 1));
      const pngBytes = await node.exportAsync({ format: 'PNG', constraint: { type: 'SCALE', value: scale } });
      reply({
        type: 'snapshot',
        name: node.name,
        width: Math.round(node.width),
        height: Math.round(node.height),
        pngBase64: bytesToBase64(pngBytes),
        message: 'Snapshot captured for "' + node.name + '" (' + Math.round(pngBytes.length / 1024) + ' KB PNG).'
      });
      return;
    }

    throw new Error('Unknown message type: ' + msg.type);
  } catch (err) {
    reply({
      type: 'status',
      error: err && err.message ? err.message : String(err),
      message: 'Error: ' + (err && err.message ? err.message : String(err))
    });
  }
};
