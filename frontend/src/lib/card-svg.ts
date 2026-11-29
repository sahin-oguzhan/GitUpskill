import type { CharacterRankCode, TechTreeSnapshotResponse } from "./techtree-types";

interface RankPalette {
  bgStart: string;
  bgEnd: string;
  accent: string;
  accentSoft: string;
  foilA: string;
  foilB: string;
  border: string;
  badgeBg: string;
  badgeText: string;
}

const RANK_PALETTES: Record<CharacterRankCode, RankPalette> = {
  APPRENTICE: {
    bgStart: "#091513",
    bgEnd: "#0E1D1B",
    accent: "#34D399",
    accentSoft: "#10B981",
    foilA: "#6EE7B7",
    foilB: "#2DD4BF",
    border: "#1F4B43",
    badgeBg: "#0F2924",
    badgeText: "#A7F3D0",
  },
  BATTLEMAGE: {
    bgStart: "#0A1224",
    bgEnd: "#111C38",
    accent: "#38BDF8",
    accentSoft: "#6366F1",
    foilA: "#7DD3FC",
    foilB: "#A5B4FC",
    border: "#263C6B",
    badgeBg: "#132245",
    badgeText: "#BAE6FD",
  },
  GRAND_ARCHITECT: {
    bgStart: "#171109",
    bgEnd: "#24190B",
    accent: "#F59E0B",
    accentSoft: "#FBBF24",
    foilA: "#FDE68A",
    foilB: "#FB923C",
    border: "#5E4218",
    badgeBg: "#2E200C",
    badgeText: "#FDE68A",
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

function renderCharacterEmblemSvg(rank: CharacterRankCode, p: RankPalette): string {
  if (rank === "GRAND_ARCHITECT") {
    return `
      <g transform="translate(300, 152)">
        <circle cx="0" cy="0" r="68" fill="none" stroke="${p.accent}" stroke-opacity="0.22" stroke-width="1.5" stroke-dasharray="4 5"/>
        <circle cx="0" cy="0" r="54" fill="none" stroke="${p.foilA}" stroke-opacity="0.45" stroke-width="1.5"/>
        <polygon points="0,-60 12,-42 -12,-42" fill="${p.foilA}"/>
        <polygon points="-22,-50 -10,-36 -28,-34" fill="${p.accent}"/>
        <polygon points="22,-50 28,-34 10,-36" fill="${p.accent}"/>
        <!-- Cloak & Shoulders -->
        <path d="M-38,44 L-26,4 L0,-6 L26,4 L38,44 Z" fill="${p.badgeBg}" stroke="${p.accent}" stroke-width="2"/>
        <path d="M-18,44 L-12,12 L0,22 L12,12 L18,44 Z" fill="${p.accent}" fill-opacity="0.28"/>
        <!-- Sovereign Hood & Visor -->
        <path d="M-20,-4 C-20,-24 -12,-34 0,-36 C12,-34 20,-24 20,-4 L14,10 L0,16 L-14,10 Z" fill="#1C140A" stroke="${p.foilA}" stroke-width="2"/>
        <polygon points="-8,-8 8,-8 4,-2 -4,-2" fill="${p.foilA}"/>
        <!-- Orbital DAG Nodes -->
        <circle cx="-54" cy="-6" r="5" fill="${p.foilA}"/>
        <circle cx="54" cy="-6" r="5" fill="${p.foilA}"/>
        <circle cx="0" cy="54" r="5" fill="${p.accent}"/>
        <line x1="-49" y1="-4" x2="-24" y2="10" stroke="${p.accent}" stroke-opacity="0.6" stroke-width="1.5"/>
        <line x1="49" y1="-4" x2="24" y2="10" stroke="${p.accent}" stroke-opacity="0.6" stroke-width="1.5"/>
      </g>
    `;
  }

  if (rank === "BATTLEMAGE") {
    return `
      <g transform="translate(300, 152)">
        <circle cx="0" cy="0" r="64" fill="none" stroke="${p.accent}" stroke-opacity="0.25" stroke-width="1.5" stroke-dasharray="6 4"/>
        <polygon points="0,-58 46,-28 46,28 0,58 -46,28 -46,-28" fill="none" stroke="${p.foilA}" stroke-opacity="0.4" stroke-width="1.5"/>
        <!-- Arcane Pauldrons & Tunic -->
        <path d="M-36,44 L-28,6 L0,-4 L28,6 L36,44 Z" fill="${p.badgeBg}" stroke="${p.accent}" stroke-width="2"/>
        <polygon points="-38,6 -20,0 -24,18" fill="${p.accent}" fill-opacity="0.5"/>
        <polygon points="38,6 20,0 24,18" fill="${p.accent}" fill-opacity="0.5"/>
        <!-- Battlemage Helm & Glowing Eyes -->
        <path d="M-18,-4 C-18,-22 -10,-32 0,-34 C10,-32 18,-22 18,-4 L12,10 L0,14 L-12,10 Z" fill="#0B1428" stroke="${p.foilA}" stroke-width="2"/>
        <rect x="-9" y="-9" width="6" height="3" rx="1.5" fill="${p.foilA}"/>
        <rect x="3" y="-9" width="6" height="3" rx="1.5" fill="${p.foilA}"/>
        <!-- Runic Core Crystal -->
        <polygon points="0,12 10,24 0,36 -10,24" fill="${p.accent}" stroke="${p.foilA}" stroke-width="1.5"/>
      </g>
    `;
  }

  // APPRENTICE (Çırak)
  return `
    <g transform="translate(300, 152)">
      <circle cx="0" cy="0" r="56" fill="none" stroke="${p.accent}" stroke-opacity="0.26" stroke-width="1.5"/>
      <!-- Apprentice Robe -->
      <path d="M-30,44 L-22,8 L0,0 L22,8 L30,44 Z" fill="${p.badgeBg}" stroke="${p.accent}" stroke-width="2"/>
      <!-- Hood -->
      <path d="M-18,-2 C-18,-20 -10,-30 0,-34 C10,-30 18,-20 18,-2 L12,10 L-12,10 Z" fill="#081310" stroke="${p.foilA}" stroke-width="2"/>
      <circle cx="-5" cy="-6" r="2.2" fill="${p.foilA}"/>
      <circle cx="5" cy="-6" r="2.2" fill="${p.foilA}"/>
      <!-- Novice Lantern Staff -->
      <line x1="34" y1="-26" x2="34" y2="44" stroke="${p.accent}" stroke-width="2.5" stroke-linecap="round"/>
      <polygon points="34,-36 42,-26 34,-16 26,-26" fill="${p.foilA}" fill-opacity="0.85"/>
    </g>
  `;
}

/**
 * Generates a deterministic, XML-escaped 600x340 SVG holographic TechTree card
 * suitable for browser display, GitHub README embeds, and @resvg/resvg-js PNG rendering.
 */
export function generateDeveloperCardSvg(snapshot: TechTreeSnapshotResponse): string {
  const rankCode = snapshot.characterRank.code;
  const p = RANK_PALETTES[rankCode];
  const username = escapeXml(snapshot.githubUsername);
  const rankTitle = escapeXml(snapshot.characterRank.titleTr);
  const levelLabel = `LVL ${snapshot.level}`;
  const xpLabel = `${snapshot.totalXp.toLocaleString("en-US")} XP`;
  const skillsLabel = `${snapshot.unlockedNodesCount}/${snapshot.totalNodesCount} SKILL`;
  const progressWidth = Math.max(8, Math.round((snapshot.progressPercent / 100) * 196));

  const topSkills = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp)
    .slice(0, 4);

  const skillPillsSvg = topSkills
    .map((skill, idx) => {
      const x = 32 + idx * 136;
      const label = escapeXml(skill.name.length > 15 ? skill.name.slice(0, 14) + "…" : skill.name);
      return `
        <g transform="translate(${x}, 272)">
          <rect width="128" height="28" rx="8" fill="${p.badgeBg}" stroke="${p.border}" stroke-width="1"/>
          <circle cx="14" cy="14" r="3.5" fill="${p.accent}"/>
          <text x="24" y="18" fill="${p.badgeText}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="11" font-weight="600">${label}</text>
        </g>
      `;
    })
    .join("");

  const emblemSvg = renderCharacterEmblemSvg(rankCode, p);

  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="600" height="340" viewBox="0 0 600 340" role="img" aria-label="TechTree Developer Card for ${username}">
  <defs>
    <linearGradient id="cardBg" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${p.bgStart}"/>
      <stop offset="100%" stop-color="${p.bgEnd}"/>
    </linearGradient>
    <linearGradient id="holoSheen" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="${p.foilA}" stop-opacity="0.16"/>
      <stop offset="45%" stop-color="#FFFFFF" stop-opacity="0.02"/>
      <stop offset="100%" stop-color="${p.foilB}" stop-opacity="0.18"/>
    </linearGradient>
    <linearGradient id="xpFill" x1="0%" y1="0%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="${p.accentSoft}"/>
      <stop offset="100%" stop-color="${p.foilA}"/>
    </linearGradient>
    <radialGradient id="centerGlow" cx="50%" cy="46%" r="36%">
      <stop offset="0%" stop-color="${p.accent}" stop-opacity="0.22"/>
      <stop offset="100%" stop-color="${p.accent}" stop-opacity="0"/>
    </radialGradient>
  </defs>

  <!-- Outer Card Shell -->
  <rect x="1" y="1" width="598" height="338" rx="22" fill="url(#cardBg)" stroke="${p.border}" stroke-width="2"/>
  <rect x="8" y="8" width="584" height="324" rx="16" fill="url(#holoSheen)" stroke="${p.accent}" stroke-opacity="0.22" stroke-width="1"/>
  <rect x="8" y="8" width="584" height="324" rx="16" fill="url(#centerGlow)"/>

  <!-- Header Row -->
  <text x="32" y="42" fill="${p.badgeText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11" font-weight="700" letter-spacing="1.8">TECHTREE // SKILL RELIC</text>
  <rect x="478" y="24" width="90" height="26" rx="13" fill="${p.badgeBg}" stroke="${p.accent}" stroke-opacity="0.65" stroke-width="1"/>
  <text x="523" y="41" text-anchor="middle" fill="${p.foilA}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12" font-weight="700">${levelLabel}</text>

  <!-- Left Identity Column -->
  <text x="32" y="92" fill="#F8FAFC" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="22" font-weight="700">@${username}</text>
  <text x="32" y="116" fill="${p.accent}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="14" font-weight="700">${rankTitle}</text>

  <!-- XP Progress Bar -->
  <text x="32" y="158" fill="#CBD5E1" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12" font-weight="700">${xpLabel}</text>
  <text x="228" y="158" text-anchor="end" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11">${snapshot.progressPercent}%</text>
  <rect x="32" y="168" width="196" height="8" rx="4" fill="#1E293B"/>
  <rect x="32" y="168" width="${progressWidth}" height="8" rx="4" fill="url(#xpFill)"/>

  <!-- Stats Pills -->
  <text x="32" y="206" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11">${skillsLabel}</text>
  <text x="32" y="226" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="11">${snapshot.scannedRepositories.length} REPO SCANNED</text>

  <!-- Centerpiece Evolving RPG Character -->
  <g transform="translate(115, 0)">
    ${emblemSvg}
  </g>

  <!-- Top Unlocked Skills -->
  <text x="32" y="260" fill="#94A3B8" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10" letter-spacing="1.2">TOP UNLOCKED SKILLS</text>
  ${skillPillsSvg}

  <!-- Footer -->
  <text x="32" y="320" fill="#64748B" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10">techtree.dev • open-source skill graph</text>
  <text x="568" y="320" text-anchor="end" fill="#64748B" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="10">${escapeXml(snapshot.characterRank.code)}</text>
</svg>`;
}
