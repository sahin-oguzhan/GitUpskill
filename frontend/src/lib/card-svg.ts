import { getInitialsMonogram } from "./avatar-fetcher";
import type { CharacterRankCode, TechTreeSnapshotResponse } from "./techtree-types";

interface RankSvgTheme {
  tierStep: string;
  bgStart: string;
  bgEnd: string;
  borderOuterA: string;
  borderOuterB: string;
  borderInner: string;
  accent: string;
  accentBright: string;
  foilA: string;
  foilB: string;
  foilOpacity: number;
  badgeBg: string;
  badgeText: string;
  barStart: string;
  barEnd: string;
}

const RANK_SVG_THEMES: Record<CharacterRankCode, RankSvgTheme> = {
  BRONZE: {
    tierStep: "TIER I",
    bgStart: "#120D0A",
    bgEnd: "#1A120E",
    borderOuterA: "#9A623C",
    borderOuterB: "#5C361E",
    borderInner: "#6E4226",
    accent: "#CD8A5C",
    accentBright: "#E6B58F",
    foilA: "#C07C4F",
    foilB: "#7A4524",
    foilOpacity: 0.08,
    badgeBg: "#24160F",
    badgeText: "#E7BE9C",
    barStart: "#8C5430",
    barEnd: "#D4966A",
  },
  SILVER: {
    tierStep: "TIER II",
    bgStart: "#0D1117",
    bgEnd: "#161D27",
    borderOuterA: "#E2E8F0",
    borderOuterB: "#64748B",
    borderInner: "#94A3B8",
    accent: "#CBD5E1",
    accentBright: "#F8FAFC",
    foilA: "#F1F5F9",
    foilB: "#94A3B8",
    foilOpacity: 0.13,
    badgeBg: "#1B2432",
    badgeText: "#E2E8F0",
    barStart: "#64748B",
    barEnd: "#E2E8F0",
  },
  GOLD: {
    tierStep: "TIER III",
    bgStart: "#151008",
    bgEnd: "#22190B",
    borderOuterA: "#FDE68A",
    borderOuterB: "#B45309",
    borderInner: "#F59E0B",
    accent: "#FBBF24",
    accentBright: "#FEF08A",
    foilA: "#FDE68A",
    foilB: "#D97706",
    foilOpacity: 0.16,
    badgeBg: "#2B1E0B",
    badgeText: "#FDE68A",
    barStart: "#D97706",
    barEnd: "#FDE68A",
  },
  PLATINUM: {
    tierStep: "TIER IV",
    bgStart: "#071519",
    bgEnd: "#0D2329",
    borderOuterA: "#99F6E4",
    borderOuterB: "#0E7490",
    borderInner: "#2DD4BF",
    accent: "#5EEAD4",
    accentBright: "#CCFBF1",
    foilA: "#67E8F9",
    foilB: "#2DD4BF",
    foilOpacity: 0.19,
    badgeBg: "#0D2B31",
    badgeText: "#A5F3FC",
    barStart: "#0891B2",
    barEnd: "#5EEAD4",
  },
  DIAMOND: {
    tierStep: "TIER V",
    bgStart: "#081024",
    bgEnd: "#121E42",
    borderOuterA: "#BAE6FD",
    borderOuterB: "#4338CA",
    borderInner: "#60A5FA",
    accent: "#7DD3FC",
    accentBright: "#E0F2FE",
    foilA: "#93C5FD",
    foilB: "#A5B4FC",
    foilOpacity: 0.24,
    badgeBg: "#13234D",
    badgeText: "#DBEAFE",
    barStart: "#3B82F6",
    barEnd: "#C4B5FD",
  },
  GRAND_ARCHITECT: {
    tierStep: "APEX TIER",
    bgStart: "#0C0814",
    bgEnd: "#191026",
    borderOuterA: "#FDE68A",
    borderOuterB: "#A855F7",
    borderInner: "#F59E0B",
    accent: "#FBBF24",
    accentBright: "#FEF3C7",
    foilA: "#F59E0B",
    foilB: "#C084FC",
    foilOpacity: 0.28,
    badgeBg: "#241430",
    badgeText: "#FDE68A",
    barStart: "#A855F7",
    barEnd: "#FDE68A",
  },
};

function escapeXml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

function renderCardFrameOrnaments(rank: CharacterRankCode, t: RankSvgTheme): string {
  switch (rank) {
    case "BRONZE":
      // Brushed matte bronze double frame + 4 corner rivets
      return `
        <rect x="2" y="2" width="596" height="336" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="4"/>
        <rect x="9" y="9" width="582" height="322" rx="15" fill="none" stroke="${t.borderInner}" stroke-opacity="0.65" stroke-width="1"/>
        <circle cx="19" cy="19" r="3.5" fill="${t.accent}" stroke="#3D2212" stroke-width="1"/>
        <circle cx="581" cy="19" r="3.5" fill="${t.accent}" stroke="#3D2212" stroke-width="1"/>
        <circle cx="19" cy="321" r="3.5" fill="${t.accent}" stroke="#3D2212" stroke-width="1"/>
        <circle cx="581" cy="321" r="3.5" fill="${t.accent}" stroke="#3D2212" stroke-width="1"/>
      `;
    case "SILVER":
      // Polished steel/chrome chamfered corner brackets + metallic specular line
      return `
        <rect x="2" y="2" width="596" height="336" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="4"/>
        <rect x="9" y="9" width="582" height="322" rx="15" fill="none" stroke="${t.accentBright}" stroke-opacity="0.32" stroke-width="1"/>
        <line x1="80" y1="3" x2="520" y2="3" stroke="#FFFFFF" stroke-opacity="0.55" stroke-width="1.5"/>
        <path d="M12,34 L12,18 Q12,12 18,12 L34,12" fill="none" stroke="${t.accentBright}" stroke-width="2.5" stroke-linecap="round"/>
        <path d="M588,34 L588,18 Q588,12 582,12 L566,12" fill="none" stroke="${t.accentBright}" stroke-width="2.5" stroke-linecap="round"/>
        <path d="M12,306 L12,322 Q12,328 18,328 L34,328" fill="none" stroke="${t.accent}" stroke-width="2.5" stroke-linecap="round"/>
        <path d="M588,306 L588,322 Q588,328 582,328 L566,328" fill="none" stroke="${t.accent}" stroke-width="2.5" stroke-linecap="round"/>
      `;
    case "GOLD":
      // Sculpted gold corner wings + warm amber top crest notch
      return `
        <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="5"/>
        <rect x="10" y="10" width="580" height="320" rx="14" fill="none" stroke="${t.accentBright}" stroke-opacity="0.4" stroke-width="1.2"/>
        <!-- Top Gold Crest -->
        <polygon points="266,2 334,2 322,12 278,12" fill="url(#frameGrad)"/>
        <!-- Corner Gold Wings -->
        <path d="M6,44 L6,18 Q6,6 18,6 L52,6 L42,14 L18,14 L14,18 L14,38 Z" fill="url(#frameGrad)"/>
        <path d="M594,44 L594,18 Q594,6 582,6 L548,6 L558,14 L582,14 L586,18 L586,38 Z" fill="url(#frameGrad)"/>
        <path d="M6,296 L6,322 Q6,334 18,334 L52,334 L42,326 L18,326 L14,322 L14,302 Z" fill="url(#frameGrad)"/>
        <path d="M594,296 L594,322 Q594,334 582,334 L548,334 L558,326 L582,326 L586,322 L586,302 Z" fill="url(#frameGrad)"/>
      `;
    case "PLATINUM":
      // Ice-turquoise crystal-cut beveled frame + diamond crystal corner shards
      return `
        <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="5"/>
        <rect x="10" y="10" width="580" height="320" rx="14" fill="none" stroke="${t.accentBright}" stroke-opacity="0.5" stroke-width="1.4"/>
        <!-- Crystal Corner Facets -->
        <polygon points="10,28 28,10 44,10 10,44" fill="${t.accentBright}" fill-opacity="0.65"/>
        <polygon points="590,28 572,10 556,10 590,44" fill="${t.accentBright}" fill-opacity="0.65"/>
        <polygon points="10,312 28,330 44,330 10,296" fill="${t.accent}" fill-opacity="0.55"/>
        <polygon points="590,312 572,330 556,330 590,296" fill="${t.accent}" fill-opacity="0.55"/>
        <!-- Top & Bottom Crystal Prisms -->
        <polygon points="300,1 312,9 300,17 288,9" fill="${t.accentBright}"/>
        <polygon points="300,323 310,331 300,339 290,331" fill="${t.accent}"/>
      `;
    case "DIAMOND":
      // Multi-layered sapphire diamond faceted frame + crystalline corner spires
      return `
        <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="5.5"/>
        <rect x="10" y="10" width="580" height="320" rx="14" fill="none" stroke="${t.accentBright}" stroke-opacity="0.6" stroke-width="1.5"/>
        <rect x="14" y="14" width="572" height="312" rx="11" fill="none" stroke="${t.foilB}" stroke-opacity="0.35" stroke-width="1" stroke-dasharray="10 6"/>
        <!-- Sapphire Faceted Spires -->
        <polygon points="282,1 300,14 318,1 300,6" fill="${t.accentBright}"/>
        <polygon points="274,11 286,6 286,15" fill="${t.accent}"/>
        <polygon points="326,11 314,6 314,15" fill="${t.accent}"/>
        <polygon points="8,18 22,8 38,8 8,38" fill="${t.accentBright}" fill-opacity="0.8"/>
        <polygon points="592,18 578,8 562,8 592,38" fill="${t.accentBright}" fill-opacity="0.8"/>
        <polygon points="8,322 22,332 38,332 8,302" fill="${t.foilB}" fill-opacity="0.75"/>
        <polygon points="592,322 578,332 562,332 592,302" fill="${t.foilB}" fill-opacity="0.75"/>
      `;
    case "GRAND_ARCHITECT":
      // Deep obsidian + molten gold/violet plasma dual-channel frame + crown runes
      return `
        <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke="url(#frameGrad)" stroke-width="6"/>
        <rect x="10" y="10" width="580" height="320" rx="14" fill="none" stroke="#C084FC" stroke-opacity="0.65" stroke-width="1.6"/>
        <rect x="15" y="15" width="570" height="310" rx="10" fill="none" stroke="#FDE68A" stroke-opacity="0.38" stroke-width="1"/>
        <!-- Sovereign Crown Runes at Top Crest -->
        <polygon points="300,0 310,16 290,16" fill="#FDE68A"/>
        <polygon points="278,3 287,16 271,14" fill="#F59E0B"/>
        <polygon points="322,3 329,14 313,16" fill="#F59E0B"/>
        <polygon points="258,8 267,13 258,18 249,13" fill="#C084FC"/>
        <polygon points="342,8 351,13 342,18 333,13" fill="#C084FC"/>
        <!-- Molten Corner Blades -->
        <path d="M5,48 L5,18 Q5,5 18,5 L58,5 L46,14 L18,14 L14,18 L14,42 Z" fill="url(#frameGrad)"/>
        <path d="M595,48 L595,18 Q595,5 582,5 L542,5 L554,14 L582,14 L586,18 L586,42 Z" fill="url(#frameGrad)"/>
        <path d="M5,292 L5,322 Q5,335 18,335 L58,335 L46,326 L18,326 L14,322 L14,298 Z" fill="url(#frameGrad)"/>
        <path d="M595,292 L595,322 Q595,335 582,335 L542,335 L554,326 L582,326 L586,322 L586,298 Z" fill="url(#frameGrad)"/>
      `;
  }
}

function renderAvatarBezel(rank: CharacterRankCode, t: RankSvgTheme): string {
  // Centered around avatar at (482, 146), radius 56
  if (rank === "GRAND_ARCHITECT") {
    return `
      <circle cx="482" cy="146" r="68" fill="none" stroke="#C084FC" stroke-opacity="0.45" stroke-width="1.5" stroke-dasharray="5 5"/>
      <circle cx="482" cy="146" r="61" fill="none" stroke="url(#frameGrad)" stroke-width="4.5"/>
      <polygon points="482,74 491,87 473,87" fill="#FDE68A"/>
      <polygon points="464,80 472,90 459,90" fill="#F59E0B"/>
      <polygon points="500,80 505,90 492,90" fill="#F59E0B"/>
      <circle cx="421" cy="146" r="4" fill="#C084FC"/>
      <circle cx="543" cy="146" r="4" fill="#C084FC"/>
    `;
  }
  if (rank === "DIAMOND") {
    return `
      <polygon points="482,78 548,112 548,180 482,214 416,180 416,112" fill="none" stroke="${t.accentBright}" stroke-opacity="0.55" stroke-width="1.5"/>
      <circle cx="482" cy="146" r="60" fill="none" stroke="url(#frameGrad)" stroke-width="4"/>
      <polygon points="482,76 489,86 482,94 475,86" fill="${t.accentBright}"/>
      <polygon points="482,198 489,206 482,216 475,206" fill="${t.foilB}"/>
    `;
  }
  if (rank === "PLATINUM") {
    return `
      <circle cx="482" cy="146" r="64" fill="none" stroke="${t.accent}" stroke-opacity="0.35" stroke-width="1.5" stroke-dasharray="8 4"/>
      <circle cx="482" cy="146" r="59" fill="none" stroke="url(#frameGrad)" stroke-width="3.5"/>
      <polygon points="482,81 488,88 482,95 476,88" fill="${t.accentBright}"/>
    `;
  }
  if (rank === "GOLD") {
    return `
      <circle cx="482" cy="146" r="60" fill="none" stroke="url(#frameGrad)" stroke-width="4"/>
      <polygon points="414,146 424,138 424,154" fill="${t.accentBright}"/>
      <polygon points="550,146 540,138 540,154" fill="${t.accentBright}"/>
    `;
  }
  if (rank === "SILVER") {
    return `
      <circle cx="482" cy="146" r="62" fill="none" stroke="${t.accentBright}" stroke-opacity="0.3" stroke-width="1"/>
      <circle cx="482" cy="146" r="58" fill="none" stroke="url(#frameGrad)" stroke-width="3"/>
    `;
  }
  // BRONZE
  return `
    <circle cx="482" cy="146" r="58" fill="none" stroke="url(#frameGrad)" stroke-width="3"/>
    <circle cx="482" cy="88" r="2.8" fill="${t.accentBright}"/>
    <circle cx="482" cy="204" r="2.8" fill="${t.accentBright}"/>
  `;
}

/**
 * Generates a unified 600x340 collectible TechTree card SVG featuring:
 * - Real GitHub avatar (base64 data URI) or clean initials monogram fallback
 * - Six-tier LoL-style evolving rank borders (Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect)
 * - Strictly XML-escaped strings for XSS/SVG-injection safety
 */
export function generateDeveloperCardSvg(
  snapshot: TechTreeSnapshotResponse,
  avatarDataUri?: string | null
): string {
  const rankCode = snapshot.characterRank.code;
  const t = RANK_SVG_THEMES[rankCode];
  const username = escapeXml(snapshot.githubUsername);
  const rankTitle = escapeXml(snapshot.characterRank.titleTr);
  const monogram = escapeXml(getInitialsMonogram(snapshot.githubUsername));
  const levelLabel = `LVL ${snapshot.level}`;
  const xpLabel = `${snapshot.totalXp.toLocaleString("en-US")} XP`;
  const skillsLabel = `${snapshot.unlockedNodesCount}/${snapshot.totalNodesCount} SKILLS`;
  const progressWidth = Math.max(8, Math.round((snapshot.progressPercent / 100) * 326));

  const topSkills = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp)
    .slice(0, 4);

  const skillPillsSvg = topSkills
    .map((skill, idx) => {
      const x = 32 + idx * 136;
      const label = escapeXml(
        skill.name.length > 15 ? skill.name.slice(0, 14) + "…" : skill.name
      );
      return `
        <g transform="translate(${x}, 270)">
          <rect width="128" height="28" rx="8" fill="${t.badgeBg}" stroke="${t.borderInner}" stroke-opacity="0.7" stroke-width="1"/>
          <circle cx="14" cy="14" r="3.5" fill="${t.accent}"/>
          <text x="24" y="18" fill="${t.badgeText}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="11" font-weight="600">${label}</text>
        </g>
      `;
    })
    .join("");

  const safeAvatarDataUri =
    avatarDataUri && /^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/.test(avatarDataUri)
      ? avatarDataUri
      : null;

  const avatarGraphic = safeAvatarDataUri
    ? `<image href="${safeAvatarDataUri}" x="428" y="92" width="108" height="108" preserveAspectRatio="xMidYMid slice" clip-path="url(#avatarClip)"/>`
    : `<circle cx="482" cy="146" r="54" fill="${t.badgeBg}"/>
       <text x="482" y="159" text-anchor="middle" fill="${t.accentBright}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="34" font-weight="700" letter-spacing="1.5">${monogram}</text>`;

  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="600" height="340" viewBox="0 0 600 340" role="img" aria-label="TechTree ${rankTitle} Card for ${username}">
  <defs>
    <linearGradient id="cardBg" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${t.bgStart}"/>
      <stop offset="100%" stop-color="${t.bgEnd}"/>
    </linearGradient>
    <linearGradient id="frameGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${t.borderOuterA}"/>
      <stop offset="50%" stop-color="${t.accent}"/>
      <stop offset="100%" stop-color="${t.borderOuterB}"/>
    </linearGradient>
    <linearGradient id="holoSheen" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${t.foilA}" stop-opacity="${t.foilOpacity}"/>
      <stop offset="48%" stop-color="#FFFFFF" stop-opacity="0.02"/>
      <stop offset="100%" stop-color="${t.foilB}" stop-opacity="${t.foilOpacity}"/>
    </linearGradient>
    <linearGradient id="xpFill" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="${t.barStart}"/>
      <stop offset="100%" stop-color="${t.barEnd}"/>
    </linearGradient>
    <radialGradient id="avatarGlow" cx="80%" cy="43%" r="32%">
      <stop offset="0%" stop-color="${t.accent}" stop-opacity="0.28"/>
      <stop offset="100%" stop-color="${t.accent}" stop-opacity="0"/>
    </radialGradient>
    <clipPath id="avatarClip">
      <circle cx="482" cy="146" r="54"/>
    </clipPath>
  </defs>

  <!-- Unified Card Chassis -->
  <rect x="2" y="2" width="596" height="336" rx="22" fill="url(#cardBg)"/>
  <rect x="10" y="10" width="580" height="320" rx="14" fill="url(#holoSheen)"/>
  <rect x="10" y="10" width="580" height="320" rx="14" fill="url(#avatarGlow)"/>

  <!-- Six-Tier Evolving Outer Border -->
  ${renderCardFrameOrnaments(rankCode, t)}

  <!-- Top Header Strip -->
  <text x="32" y="44" fill="${t.badgeText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11" font-weight="700" letter-spacing="1.8">TECHTREE // ${t.tierStep}</text>
  <rect x="478" y="26" width="90" height="24" rx="12" fill="${t.badgeBg}" stroke="${t.accent}" stroke-opacity="0.7" stroke-width="1"/>
  <text x="523" y="42" text-anchor="middle" fill="${t.accentBright}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11.5" font-weight="700">${levelLabel}</text>

  <!-- Left Identity & Progression Column -->
  <text x="32" y="96" fill="#F8FAFC" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="24" font-weight="700">@${username}</text>
  <text x="32" y="122" fill="${t.accentBright}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="15" font-weight="700">${rankTitle}</text>

  <!-- XP Bar -->
  <text x="32" y="164" fill="#E2E8F0" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12" font-weight="700">${xpLabel}</text>
  <text x="358" y="164" text-anchor="end" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11">${snapshot.progressPercent}%</text>
  <rect x="32" y="174" width="326" height="8" rx="4" fill="#1E293B"/>
  <rect x="32" y="174" width="${progressWidth}" height="8" rx="4" fill="url(#xpFill)"/>

  <!-- Stats -->
  <text x="32" y="212" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11">${skillsLabel}  •  ${snapshot.scannedRepositories.length} REPOS</text>

  <!-- Right GitHub Avatar Medallion + Evolving Rank Bezel -->
  ${avatarGraphic}
  <circle cx="482" cy="146" r="54" fill="none" stroke="#FFFFFF" stroke-opacity="0.14" stroke-width="1"/>
  ${renderAvatarBezel(rankCode, t)}

  <!-- Top Unlocked Skills -->
  <text x="32" y="256" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10" letter-spacing="1.2">TOP UNLOCKED SKILLS</text>
  ${skillPillsSvg}

  <!-- Footer -->
  <text x="32" y="318" fill="#64748B" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10">techtree.dev • open-source skill graph</text>
  <text x="568" y="318" text-anchor="end" fill="${t.accent}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10" font-weight="700">${escapeXml(rankCode)}</text>
</svg>`;
}
