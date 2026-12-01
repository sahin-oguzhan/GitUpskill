import { getInitialsMonogram } from "./avatar-fetcher";
import type { DeveloperTitleOption } from "./developer-titles";
import { getSkillLogoSvgNested } from "./skill-icons";
import type { CharacterRankCode, TechTreeSnapshotResponse } from "./techtree-types";

interface CardSvgStyle {
  fallbackBg: string;
  primaryText: string;
  accentText: string;
  mutedText: string;
  levelChipBg: string;
  levelChipBorder: string;
  levelChipText: string;
  busBg: string;
  busBorder: string;
  cellStartRgb: [number, number, number];
  cellEndRgb: [number, number, number];
  cellFrontier: string;
  socketRingPrimary: string;
  socketRingSecondary: string;
  logoBg: string;
  logoBorder: string;
  logoOverflowText: string;
}

const CARD_SVG_STYLES: Record<CharacterRankCode, CardSvgStyle> = {
  BRONZE: {
    fallbackBg: "#21150E",
    primaryText: "#FFFFFF",
    accentText: "#F2CBA8",
    mutedText: "#E6D3C5",
    levelChipBg: "#332014",
    levelChipBorder: "#C8885B",
    levelChipText: "#F2CBA8",
    busBg: "#120B07",
    busBorder: "#C8885B",
    cellStartRgb: [148, 86, 46],
    cellEndRgb: [242, 203, 168],
    cellFrontier: "#FFE3C4",
    socketRingPrimary: "#F2CBA8",
    socketRingSecondary: "#B87A4E",
    logoBg: "#120C09",
    logoBorder: "#C8885B",
    logoOverflowText: "#F2CBA8",
  },
  SILVER: {
    fallbackBg: "#1E2530",
    primaryText: "#FFFFFF",
    accentText: "#E2E8F0",
    mutedText: "#CBD5E1",
    levelChipBg: "#1E293B",
    levelChipBorder: "#CBD5E1",
    levelChipText: "#FFFFFF",
    busBg: "#0B1018",
    busBorder: "#CBD5E1",
    cellStartRgb: [148, 163, 184],
    cellEndRgb: [248, 250, 252],
    cellFrontier: "#FFFFFF",
    socketRingPrimary: "#FFFFFF",
    socketRingSecondary: "#CBD5E1",
    logoBg: "#0F172A",
    logoBorder: "#CBD5E1",
    logoOverflowText: "#F8FAFC",
  },
  GOLD: {
    fallbackBg: "#181207",
    primaryText: "#FFFFFF",
    accentText: "#FCD34D",
    mutedText: "#FEF3C7",
    levelChipBg: "#2D2109",
    levelChipBorder: "#F59E0B",
    levelChipText: "#FEF08A",
    busBg: "#120D05",
    busBorder: "#F59E0B",
    cellStartRgb: [217, 119, 6],
    cellEndRgb: [254, 240, 138],
    cellFrontier: "#FEF9C3",
    socketRingPrimary: "#FEF08A",
    socketRingSecondary: "#F59E0B",
    logoBg: "#120E06",
    logoBorder: "#F59E0B",
    logoOverflowText: "#FEF08A",
  },
  PLATINUM: {
    fallbackBg: "#071D22",
    primaryText: "#FFFFFF",
    accentText: "#99F6E4",
    mutedText: "#CCFBF1",
    levelChipBg: "#0C2B31",
    levelChipBorder: "#2DD4BF",
    levelChipText: "#CCFBF1",
    busBg: "#061519",
    busBorder: "#2DD4BF",
    cellStartRgb: [8, 145, 178],
    cellEndRgb: [153, 246, 228],
    cellFrontier: "#CCFBF1",
    socketRingPrimary: "#CCFBF1",
    socketRingSecondary: "#2DD4BF",
    logoBg: "#071519",
    logoBorder: "#2DD4BF",
    logoOverflowText: "#CCFBF1",
  },
  DIAMOND: {
    fallbackBg: "#08132B",
    primaryText: "#FFFFFF",
    accentText: "#BAE6FD",
    mutedText: "#E0F2FE",
    levelChipBg: "#0F234D",
    levelChipBorder: "#60A5FA",
    levelChipText: "#E0F2FE",
    busBg: "#071024",
    busBorder: "#60A5FA",
    cellStartRgb: [37, 99, 235],
    cellEndRgb: [186, 230, 253],
    cellFrontier: "#E0F2FE",
    socketRingPrimary: "#E0F2FE",
    socketRingSecondary: "#60A5FA",
    logoBg: "#081226",
    logoBorder: "#60A5FA",
    logoOverflowText: "#E0F2FE",
  },
  GRAND_ARCHITECT: {
    fallbackBg: "#0E071B",
    primaryText: "#FFFFFF",
    accentText: "#E9D5FF",
    mutedText: "#DDD6FE",
    levelChipBg: "#271242",
    levelChipBorder: "#A855F7",
    levelChipText: "#E9D5FF",
    busBg: "#0E071A",
    busBorder: "#A855F7",
    cellStartRgb: [147, 51, 234],
    cellEndRgb: [253, 230, 138],
    cellFrontier: "#FEF08A",
    socketRingPrimary: "#E9D5FF",
    socketRingSecondary: "#A855F7",
    logoBg: "#11091F",
    logoBorder: "#A855F7",
    logoOverflowText: "#E9D5FF",
  },
};

function lerpHex(
  start: [number, number, number],
  end: [number, number, number],
  ratio: number
): string {
  const r = Math.round(start[0] + (end[0] - start[0]) * ratio);
  const g = Math.round(start[1] + (end[1] - start[1]) * ratio);
  const b = Math.round(start[2] + (end[2] - start[2]) * ratio);
  return `rgb(${r},${g},${b})`;
}

function escapeXml(value: string): string {
  return value
    .replaceAll("&", "&amp;")
    .replaceAll("<", "&lt;")
    .replaceAll(">", "&gt;")
    .replaceAll('"', "&quot;")
    .replaceAll("'", "&#39;");
}

/**
 * Generates a refined 960x595 SVG matching the 3D sculpted square-socket CPU chassis PNGs:
 * - Embeds the local cropped CPU chassis PNG (with color-matched 3D square CPU socket)
 * - Seats the GitHub avatar millimeter-flush inside the 3D socket die cavity at (711, 298.5), 156x156
 * - Clean integrated rank & level identity (`Gold · Lv. 6`) + compact 38px framework logos
 */
export function generateDeveloperCardSvg(
  snapshot: TechTreeSnapshotResponse,
  avatarDataUri?: string | null,
  chassisDataUri?: string | null,
  selectedTitle?: DeveloperTitleOption | null
): string {
  const rankCode = snapshot.characterRank.code;
  const s = CARD_SVG_STYLES[rankCode];
  const username = escapeXml(snapshot.githubUsername);
  const rankTitle = escapeXml(snapshot.characterRank.titleTr.toUpperCase());
  const monogram = escapeXml(getInitialsMonogram(snapshot.githubUsername));
  const levelLabel = `Lv. ${snapshot.level}`;
  const xpLabel = `${snapshot.totalXp.toLocaleString("en-US")} XP`;
  const statsLabel = `${snapshot.unlockedNodesCount}/${snapshot.totalNodesCount} Yetkinlik  ·  ${snapshot.scannedRepositories.length} Depo`;
  const clampedPct = Math.max(0, Math.min(100, snapshot.progressPercent));
  const totalCells = 20;
  const litCells =
    clampedPct <= 0 ? 0 : Math.min(totalCells, Math.max(1, Math.round((clampedPct / 100) * totalCells)));

  // 20-cell recessed Silicon Core-Bus XP telemetry gauge (x=140..564, y=274, h=22)
  const cellW = 17.1;
  const cellGap = 3.8;
  const xpCellsSvg = Array.from({ length: totalCells }, (_, idx) => {
    const cx = (145 + idx * (cellW + cellGap)).toFixed(1);
    const isLit = idx < litCells;
    const isFrontier = isLit && idx === litCells - 1 && clampedPct < 100;
    const fill = isFrontier
      ? s.cellFrontier
      : isLit
        ? lerpHex(s.cellStartRgb, s.cellEndRgb, idx / (totalCells - 1))
        : "#FFFFFF";
    const opacity = isLit ? "1" : "0.08";
    return `<rect x="${cx}" y="279" width="${cellW}" height="12" rx="2" fill="${fill}" fill-opacity="${opacity}"/>`;
  }).join("");

  const safeChassisDataUri =
    chassisDataUri && /^data:image\/png;base64,[A-Za-z0-9+/=]+$/.test(chassisDataUri)
      ? chassisDataUri
      : null;

  const safeAvatarDataUri =
    avatarDataUri && /^data:image\/(png|jpeg|webp);base64,[A-Za-z0-9+/=]+$/.test(avatarDataUri)
      ? avatarDataUri
      : null;

  const backgroundLayer = safeChassisDataUri
    ? `<image href="${safeChassisDataUri}" x="0" y="0" width="960" height="595" preserveAspectRatio="none"/>`
    : `<rect x="0" y="0" width="960" height="595" rx="12" fill="${s.fallbackBg}"/>`;

  // Exact 3D square socket die cavity: center (711, 298.5), inner 156x156 (x=633..789, y=220..376)
  const avatarGraphic = safeAvatarDataUri
    ? `<image href="${safeAvatarDataUri}" x="633" y="220" width="156" height="156" preserveAspectRatio="xMidYMid slice" clip-path="url(#cpuDieCavityClip)"/>`
    : `<rect x="633" y="220" width="156" height="156" rx="10" fill="${s.logoBg}"/>
       <text x="711" y="317" text-anchor="middle" fill="${s.logoOverflowText}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="48" font-weight="800" letter-spacing="2">${monogram}</text>`;

  // Integrated inline level chip positioned directly after rank title
  const rankTextApproxWidth = snapshot.characterRank.titleTr.length * 12.2;
  const levelChipX = Math.min(490, Math.round(140 + rankTextApproxWidth + 14));

  // Optional developer-syntax personal title nameplate (<Title />) in the left IHS slot
  let titleNameplateSvg = "";
  if (selectedTitle) {
    const safeTitle = escapeXml(selectedTitle.label);
    const pillWidth = Math.min(424, Math.max(168, Math.round((selectedTitle.label.length + 4) * 9.0 + 30)));
    titleNameplateSvg = `
      <g>
        <rect x="140" y="352" width="${pillWidth}" height="34" rx="7" fill="${s.levelChipBg}" fill-opacity="0.88" stroke="${s.levelChipBorder}" stroke-opacity="0.72" stroke-width="1.2"/>
        <text x="155" y="374" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="14" font-weight="700" letter-spacing="0.2"><tspan fill="${s.cellFrontier}" fill-opacity="0.85">&lt;</tspan><tspan fill="${s.levelChipText}">${safeTitle}</tspan><tspan fill="${s.cellFrontier}" fill-opacity="0.85"> /&gt;</tspan></text>
      </g>
    `;
  }

  // Full-width bottom corridor of borderless high-clarity vector framework logos (up to 16 across x=140..826)
  const unlockedSkills = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp);
  const maxInline = 16;
  const hasOverflow = unlockedSkills.length > maxInline;
  const visibleLogos = hasOverflow
    ? unlockedSkills.slice(0, maxInline - 1)
    : unlockedSkills;
  const extraCount = hasOverflow ? unlockedSkills.length - visibleLogos.length : 0;

  const iconSize = 31;
  const iconGap = 11;
  const bottomY = 432;

  const logosSvg = visibleLogos
    .map((skill, idx) => {
      const x = 140 + idx * (iconSize + iconGap);
      return `<g>${getSkillLogoSvgNested(skill.id, x, bottomY, iconSize)}</g>`;
    })
    .join("");

  let extraBadgeSvg = "";
  if (extraCount > 0) {
    const idx = visibleLogos.length;
    const x = 140 + idx * (iconSize + iconGap);
    const r = iconSize / 2;
    const cx = x + r;
    const cy = bottomY + r;
    extraBadgeSvg = `
      <g>
        <circle cx="${cx}" cy="${cy}" r="${r}" fill="#0B0F19" fill-opacity="0.82" stroke="#FFFFFF" stroke-opacity="0.26" stroke-width="1"/>
        <text x="${cx}" y="${cy + 4.5}" text-anchor="middle" fill="${s.logoOverflowText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12" font-weight="700">+${extraCount}</text>
      </g>
    `;
  }

  return `<?xml version="1.0" encoding="UTF-8"?>
<svg xmlns="http://www.w3.org/2000/svg" width="960" height="595" viewBox="0 0 960 595" role="img" aria-label="TechTree ${rankTitle} Card for ${username}">
  <defs>
    <clipPath id="cpuDieCavityClip">
      <rect x="633" y="220" width="156" height="156" rx="10"/>
    </clipPath>
  </defs>

  <!-- 1. Cleaned Symmetric CPU Chassis PNG with 3D Sculpted Square CPU Socket -->
  ${backgroundLayer}

  <!-- 2. Clean Hairline Rim around 3D Square Socket + Seated GitHub Avatar -->
  <rect x="590" y="178" width="242" height="242" rx="5" fill="none" stroke="${s.socketRingSecondary}" stroke-opacity="0.24" stroke-width="1.2"/>
  ${avatarGraphic}
  <rect x="633" y="220" width="156" height="156" rx="10" fill="none" stroke="#000000" stroke-opacity="0.55" stroke-width="2"/>

  <!-- 3. Left Identity & Integrated Level -->
  <text x="140" y="176" fill="${s.primaryText}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="42" font-weight="800">@${username}</text>
  <text x="140" y="210" fill="${s.accentText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="18" font-weight="700" letter-spacing="1.2">${rankTitle}</text>
  <rect x="${levelChipX}" y="191" width="70" height="24" rx="5" fill="${s.levelChipBg}" fill-opacity="0.88" stroke="${s.levelChipBorder}" stroke-width="1.1"/>
  <text x="${levelChipX + 35}" y="207" text-anchor="middle" fill="${s.levelChipText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12.5" font-weight="700">${levelLabel}</text>

  <!-- 4. Silicon Core-Bus Segmented XP Telemetry Gauge & Stats -->
  <circle cx="144" cy="259" r="3.2" fill="${s.cellFrontier}"/>
  <text x="154" y="264" fill="${s.primaryText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="16" font-weight="700">${xpLabel}</text>
  <text x="564" y="264" text-anchor="end" fill="${s.accentText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="15" font-weight="700">%${clampedPct}</text>
  <rect x="140" y="274" width="424" height="22" rx="5" fill="${s.busBg}" fill-opacity="0.82" stroke="${s.busBorder}" stroke-opacity="0.45" stroke-width="1.1"/>
  ${xpCellsSvg}
  <text x="140" y="322" fill="${s.mutedText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="14" font-weight="600">${statsLabel}</text>

  <!-- 5. Dedicated Personal Engraved Developer Title Nameplate -->
  ${titleNameplateSvg}

  <!-- 6. Full-Width Bottom Framework Logo Corridor -->
  ${logosSvg}
  ${extraBadgeSvg}
</svg>`;
}
