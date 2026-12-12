import { getInitialsMonogram } from "./avatar-fetcher";
import type { DeveloperTitleOption } from "./developer-titles";
import { formatLocaleNumber, type Locale } from "./i18n";
import { getSkillLogoSvgNested } from "./skill-icons";
import type { CharacterRankCode, GitUpskillSnapshotResponse } from "./gitupskill-types";

interface CardSvgStyle {
  fallbackBg: string;
  primaryText: string;
  accentText: string;
  mutedText: string;
  levelChipBg: string;
  levelChipBorder: string;
  levelChipText: string;
  cellFrontier: string;
  socketRingSecondary: string;
  logoBg: string;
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
    cellFrontier: "#FFE3C4",
    socketRingSecondary: "#B87A4E",
    logoBg: "#120C09",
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
    cellFrontier: "#FFFFFF",
    socketRingSecondary: "#CBD5E1",
    logoBg: "#0F172A",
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
    cellFrontier: "#FEF9C3",
    socketRingSecondary: "#F59E0B",
    logoBg: "#120E06",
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
    cellFrontier: "#CCFBF1",
    socketRingSecondary: "#2DD4BF",
    logoBg: "#071519",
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
    cellFrontier: "#E0F2FE",
    socketRingSecondary: "#60A5FA",
    logoBg: "#081226",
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
    cellFrontier: "#FEF08A",
    socketRingSecondary: "#A855F7",
    logoBg: "#11091F",
    logoOverflowText: "#E9D5FF",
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

/**
 * Generates a refined 960x595 SVG matching the 3D sculpted square-socket CPU chassis PNGs:
 * - Embeds the local pixel-aligned CPU chassis PNG
 * - Seats the GitHub avatar millimeter-flush inside the 3D socket die cavity at (711, 298.5), 156x156
 * - Laser-etched GITUPSKILL brand mark centered above the 3D socket at (711, 149)
 * - Clean identity, enlarged <Title /> nameplate, compact summary stats, and bottom framework logos
 */
export function generateDeveloperCardSvg(
  snapshot: GitUpskillSnapshotResponse,
  avatarDataUri?: string | null,
  chassisDataUri?: string | null,
  selectedTitle?: DeveloperTitleOption | null,
  locale: Locale = "tr"
): string {
  const rankCode = snapshot.characterRank.code;
  const s = CARD_SVG_STYLES[rankCode];
  const isEn = locale === "en";
  const username = escapeXml(snapshot.githubUsername);
  const rawRankTitle = (
    isEn ? snapshot.characterRank.titleEn : snapshot.characterRank.titleTr
  ).toUpperCase();
  const rankTitle = escapeXml(rawRankTitle);
  const monogram = escapeXml(getInitialsMonogram(snapshot.githubUsername));
  const levelLabel = `Lv. ${snapshot.level}`;
  const xpLabel = `${formatLocaleNumber(snapshot.totalXp, locale)} XP`;
  const skillsLabel = isEn ? "Skills" : "Yetkinlik";
  const breadthLabel = isEn ? "BRD" : "YET";
  const depthLabel = isEn ? "DEP" : "DER";
  const reposLabel = isEn ? "Repos" : "Depo";
  const reposCount =
    (snapshot.publicReposCount ?? 0) > snapshot.scannedRepositories.length
      ? `${snapshot.scannedRepositories.length}/${snapshot.publicReposCount}`
      : `${snapshot.scannedRepositories.length}`;
  const statsPrefix = `${snapshot.unlockedNodesCount}/${snapshot.totalNodesCount} ${skillsLabel} · ${breadthLabel} ${snapshot.breadthScore ?? 0} · ${depthLabel} ${snapshot.depthScore ?? 0} · ${reposCount} ${reposLabel} · `;
  const statsFullLength = statsPrefix.length + xpLabel.length;
  const statsFontSize = Math.max(
    9.5,
    Math.min(13.5, Math.floor((422 / (statsFullLength * 0.61)) * 10) / 10)
  );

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
  const rankTextApproxWidth = rawRankTitle.length * 12.2;
  const levelChipX = Math.min(490, Math.round(140 + rankTextApproxWidth + 14));

  // Enlarged developer-syntax personal title nameplate (<Title />) in the center of the left IHS zone
  let titleNameplateSvg = "";
  if (selectedTitle) {
    const safeTitle = escapeXml(selectedTitle.label);
    const pillWidth = Math.min(426, Math.max(200, Math.round((selectedTitle.label.length + 4) * 10.6 + 38)));
    titleNameplateSvg = `
      <g>
        <rect x="140" y="266" width="${pillWidth}" height="44" rx="8" fill="${s.levelChipBg}" fill-opacity="0.9" stroke="${s.levelChipBorder}" stroke-opacity="0.78" stroke-width="1.4"/>
        <text x="158" y="294" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="17" font-weight="700" letter-spacing="0.25"><tspan fill="${s.cellFrontier}" fill-opacity="0.88">&lt;</tspan><tspan fill="${s.levelChipText}">${safeTitle}</tspan><tspan fill="${s.cellFrontier}" fill-opacity="0.88"> /&gt;</tspan></text>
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
<svg xmlns="http://www.w3.org/2000/svg" width="960" height="595" viewBox="0 0 960 595" role="img" aria-label="GitUpskill ${rankTitle} Card for ${username}">
  <defs>
    <clipPath id="cpuDieCavityClip">
      <rect x="633" y="220" width="156" height="156" rx="10"/>
    </clipPath>
  </defs>

  <!-- 1. Pixel-Aligned Symmetric CPU Chassis PNG with 3D Sculpted Square CPU Socket -->
  ${backgroundLayer}

  <!-- 2. Clean Hairline Rim around 3D Square Socket + Seated GitHub Avatar -->
  <rect x="590" y="178" width="242" height="242" rx="5" fill="none" stroke="${s.socketRingSecondary}" stroke-opacity="0.24" stroke-width="1.2"/>
  ${avatarGraphic}
  <rect x="633" y="220" width="156" height="156" rx="10" fill="none" stroke="#000000" stroke-opacity="0.55" stroke-width="2"/>

  <!-- 3. Laser-Etched GITUPSKILL Brand Mark Centered Above 3D Square Socket (x=711, y=148) -->
  <g transform="translate(656, 138)" opacity="0.68">
    <svg x="0" y="2" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round">
      <line x1="6" x2="6" y1="3" y2="15"/>
      <circle cx="18" cy="6" r="3"/>
      <circle cx="6" cy="18" r="3"/>
      <path d="M18 9a9 9 0 0 1-9 9"/>
    </svg>
    <text x="21" y="13.5" fill="#FFFFFF" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12.5" font-weight="700" letter-spacing="3.2">GITUPSKILL</text>
  </g>

  <!-- 4. Left Identity & Integrated Level -->
  <text x="140" y="182" fill="${s.primaryText}" font-family="DejaVu Sans, Segoe UI, Arial, sans-serif" font-size="43" font-weight="800">@${username}</text>
  <text x="140" y="218" fill="${s.accentText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="18" font-weight="700" letter-spacing="1.2">${rankTitle}</text>
  <rect x="${levelChipX}" y="199" width="70" height="24" rx="5" fill="${s.levelChipBg}" fill-opacity="0.88" stroke="${s.levelChipBorder}" stroke-width="1.1"/>
  <text x="${levelChipX + 35}" y="215" text-anchor="middle" fill="${s.levelChipText}" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="12.5" font-weight="700">${levelLabel}</text>

  <!-- 5. Prominent Enlarged Personal Developer Title Nameplate -->
  ${titleNameplateSvg}

  <!-- 6. Compact Single-Line Summary Stats -->
  <circle cx="144" cy="371" r="3.2" fill="${s.cellFrontier}"/>
  <text x="155" y="375.5" font-family="DejaVu Sans Mono, Consolas, monospace" font-size="${statsFontSize}" font-weight="600"><tspan fill="${s.mutedText}">${escapeXml(statsPrefix)}</tspan><tspan fill="${s.primaryText}" font-weight="700">${escapeXml(xpLabel)}</tspan></text>

  <!-- 7. Full-Width Bottom Framework Logo Corridor -->
  ${logosSvg}
  ${extraBadgeSvg}
</svg>`;
}
