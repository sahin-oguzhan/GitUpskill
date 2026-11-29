"use client";

import { useEffect, useRef, useState } from "react";
import { Download, ExternalLink, Layers, Sparkles } from "lucide-react";
import { getGitHubAvatarUrl, getInitialsMonogram } from "@/lib/avatar-fetcher";
import type { CharacterRankCode, TechTreeSnapshotResponse } from "@/lib/techtree-types";
import { AvatarFrameRing, CardFrameOverlay } from "./RankBorderFrame";

interface HolographicCardProps {
  snapshot: TechTreeSnapshotResponse;
  demoKey?: string | null;
}

const RANK_THEME: Record<
  CharacterRankCode,
  {
    tierCode: string;
    stageLabel: string;
    shellBg: string;
    accentText: string;
    badge: string;
    barFill: string;
    foilGlow: string;
    monogramBg: string;
    monogramText: string;
  }
> = {
  BRONZE: {
    tierCode: "TIER I",
    stageLabel: "Aşama 1/6 • Bronze (Seviye 1–2)",
    shellBg: "bg-gradient-to-br from-[#140E0A] via-[#1A120D] to-[#211610]",
    accentText: "text-[#E6B58F]",
    badge: "bg-[#26170F]/90 text-[#E7BE9C] border-[#9A623C]/50",
    barFill: "bg-gradient-to-r from-[#8C5430] to-[#D4966A]",
    foilGlow: "rgba(205, 138, 92, 0.16)",
    monogramBg: "bg-[#26170F]",
    monogramText: "text-[#E6B58F]",
  },
  SILVER: {
    tierCode: "TIER II",
    stageLabel: "Aşama 2/6 • Silver (Seviye 3–4)",
    shellBg: "bg-gradient-to-br from-[#0E131B] via-[#141B26] to-[#1A2330]",
    accentText: "text-slate-200",
    badge: "bg-slate-900/90 text-slate-200 border-slate-400/45",
    barFill: "bg-gradient-to-r from-slate-500 to-slate-200",
    foilGlow: "rgba(226, 232, 240, 0.22)",
    monogramBg: "bg-slate-900",
    monogramText: "text-slate-100",
  },
  GOLD: {
    tierCode: "TIER III",
    stageLabel: "Aşama 3/6 • Gold (Seviye 5–6)",
    shellBg: "bg-gradient-to-br from-[#171108] via-[#21180A] to-[#2B1F0D]",
    accentText: "text-amber-300",
    badge: "bg-amber-950/90 text-amber-200 border-amber-400/45",
    barFill: "bg-gradient-to-r from-amber-600 to-yellow-200",
    foilGlow: "rgba(251, 191, 36, 0.25)",
    monogramBg: "bg-amber-950",
    monogramText: "text-amber-200",
  },
  PLATINUM: {
    tierCode: "TIER IV",
    stageLabel: "Aşama 4/6 • Platinum (Seviye 7–8)",
    shellBg: "bg-gradient-to-br from-[#07161A] via-[#0C2128] to-[#112C35]",
    accentText: "text-teal-200",
    badge: "bg-teal-950/90 text-cyan-200 border-teal-400/45",
    barFill: "bg-gradient-to-r from-cyan-600 to-teal-200",
    foilGlow: "rgba(94, 234, 212, 0.28)",
    monogramBg: "bg-teal-950",
    monogramText: "text-teal-100",
  },
  DIAMOND: {
    tierCode: "TIER V",
    stageLabel: "Aşama 5/6 • Diamond (Seviye 9–10)",
    shellBg: "bg-gradient-to-br from-[#081024] via-[#0F1B3B] to-[#162452]",
    accentText: "text-sky-200",
    badge: "bg-indigo-950/90 text-sky-100 border-sky-400/50",
    barFill: "bg-gradient-to-r from-blue-500 via-sky-300 to-indigo-300",
    foilGlow: "rgba(125, 211, 252, 0.34)",
    monogramBg: "bg-indigo-950",
    monogramText: "text-sky-100",
  },
  GRAND_ARCHITECT: {
    tierCode: "APEX TIER",
    stageLabel: "Aşama 6/6 • Grand Architect (Seviye 11+)",
    shellBg: "bg-gradient-to-br from-[#0C0814] via-[#150E22] to-[#1F132E]",
    accentText: "text-amber-200",
    badge: "bg-[#241430]/90 text-amber-200 border-purple-400/55",
    barFill: "bg-gradient-to-r from-purple-500 via-amber-400 to-yellow-200",
    foilGlow: "rgba(216, 180, 254, 0.36)",
    monogramBg: "bg-[#241430]",
    monogramText: "text-amber-200",
  },
};

export function HolographicCard({ snapshot, demoKey }: HolographicCardProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const sheenRef = useRef<HTMLDivElement>(null);
  const [avatarFailed, setAvatarFailed] = useState(false);

  const rankCode = snapshot.characterRank.code;
  const theme = RANK_THEME[rankCode];
  const avatarUrl = getGitHubAvatarUrl(snapshot.githubUsername, 240);
  const monogram = getInitialsMonogram(snapshot.githubUsername);

  useEffect(() => {
    setAvatarFailed(false);
  }, [snapshot.githubUsername]);

  const topSkills = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp)
    .slice(0, 4);

  const querySuffix = demoKey ? `&demo=${encodeURIComponent(demoKey)}` : "";
  const pngDownloadHref = `/api/card/${encodeURIComponent(snapshot.githubUsername)}?format=png&download=1${querySuffix}`;
  const svgPreviewHref = `/api/card/${encodeURIComponent(snapshot.githubUsername)}?format=svg${querySuffix}`;

  const canTilt = () => {
    if (typeof window === "undefined") return false;
    const finePointer = window.matchMedia("(hover: hover) and (pointer: fine)").matches;
    const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    return finePointer && !reducedMotion;
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!canTilt() || !cardRef.current || !sheenRef.current) return;
    const rect = cardRef.current.getBoundingClientRect();
    const px = (e.clientX - rect.left) / rect.width;
    const py = (e.clientY - rect.top) / rect.height;
    const rotateY = (px - 0.5) * 14;
    const rotateX = (0.5 - py) * 12;

    // Direct transform update on element (no inherited parent CSS vars per emil-design-eng)
    cardRef.current.style.transform = `perspective(1000px) rotateX(${rotateX.toFixed(2)}deg) rotateY(${rotateY.toFixed(2)}deg)`;
    sheenRef.current.style.opacity = "1";
    sheenRef.current.style.background = `radial-gradient(circle at ${(px * 100).toFixed(1)}% ${(py * 100).toFixed(1)}%, ${theme.foilGlow}, transparent 60%)`;
  };

  const handlePointerLeave = () => {
    if (!cardRef.current || !sheenRef.current) return;
    cardRef.current.style.transform = "perspective(1000px) rotateX(0deg) rotateY(0deg)";
    sheenRef.current.style.opacity = "0";
  };

  return (
    <section aria-labelledby="holo-card-heading" className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 id="holo-card-heading" className="font-display text-lg font-semibold tracking-tight">
            Koleksiyon Geliştirici Kartı
          </h2>
          <p className="text-xs text-muted-foreground">
            {theme.stageLabel} • Seviye atladıkça avatar ve kart çerçevesi evrimleşir
          </p>
        </div>
        <div className="flex items-center gap-2">
          <a
            href={pngDownloadHref}
            className="tactile-press focus-ring inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-border bg-secondary px-3 py-2 text-xs font-medium text-secondary-foreground hover:bg-accent"
          >
            <Download className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            <span>PNG İndir</span>
          </a>
          <a
            href={svgPreviewHref}
            target="_blank"
            rel="noopener noreferrer"
            className="tactile-press focus-ring inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border border-border bg-card px-3 py-2 text-xs font-medium text-muted-foreground hover:text-foreground"
          >
            <ExternalLink className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            <span>SVG</span>
          </a>
        </div>
      </div>

      {/* Unified Collectible Card Layout — concentric outer (22px) -> p-2.5 (10px) -> inner (12px) */}
      <div
        ref={cardRef}
        onPointerMove={handlePointerMove}
        onPointerLeave={handlePointerLeave}
        style={{
          transitionProperty: "transform",
          transitionDuration: "200ms",
          transitionTimingFunction: "var(--ease-out)",
          transformStyle: "preserve-3d",
        }}
        className={`relative rounded-[22px] border border-transparent p-2.5 shadow-2xl ${theme.shellBg}`}
      >
        {/* Specular Holographic Foil Overlay — purely decorative */}
        <div
          ref={sheenRef}
          aria-hidden="true"
          style={{
            transitionProperty: "opacity",
            transitionDuration: "200ms",
            transitionTimingFunction: "var(--ease-out)",
          }}
          className="pointer-events-none absolute inset-0 rounded-[22px] opacity-0"
        />

        {/* Bespoke 6-Tier Rank Border Frame */}
        <CardFrameOverlay rank={rankCode} />

        <div className="relative rounded-[12px] bg-black/25 p-5">
          {/* Header Row */}
          <div className="flex items-center justify-between gap-3">
            <span className="inline-flex items-center gap-1.5 font-mono text-[11px] font-semibold uppercase tracking-widest text-muted-foreground">
              <Sparkles className={`h-3.5 w-3.5 ${theme.accentText}`} strokeWidth={1.75} aria-hidden="true" />
              TechTree // {theme.tierCode}
            </span>
            <span
              className={`tabular-nums rounded-full border px-2.5 py-0.5 font-mono text-xs font-semibold ${theme.badge}`}
            >
              LVL {snapshot.level}
            </span>
          </div>

          {/* Unified Core Grid: Developer Identity + Real GitHub Avatar inside Rank Bezel */}
          <div className="mt-4 grid grid-cols-1 items-center gap-5 sm:grid-cols-[1fr_144px]">
            <div className="space-y-3">
              <div>
                <p className="font-display text-2xl font-bold tracking-tight text-foreground">
                  @{snapshot.githubUsername}
                </p>
                <p className={`mt-0.5 text-sm font-semibold ${theme.accentText}`}>
                  {snapshot.characterRank.titleTr}
                </p>
              </div>

              {/* XP Progress Bar */}
              <div className="space-y-1.5">
                <div className="flex items-baseline justify-between font-mono text-xs">
                  <span className="tabular-nums font-semibold text-foreground">
                    {snapshot.totalXp.toLocaleString("tr-TR")} XP
                  </span>
                  <span className="tabular-nums text-muted-foreground">
                    Sonraki: {snapshot.nextLevelXp.toLocaleString("tr-TR")} XP ({snapshot.progressPercent}%)
                  </span>
                </div>
                <div
                  className="h-2 w-full overflow-hidden rounded-full bg-white/10"
                  role="progressbar"
                  aria-valuenow={snapshot.progressPercent}
                  aria-valuemin={0}
                  aria-valuemax={100}
                  aria-label="Seviye ilerleme yüzdesi"
                >
                  <div
                    className={`h-full rounded-full ${theme.barFill}`}
                    style={{
                      width: `${Math.max(4, snapshot.progressPercent)}%`,
                      transitionProperty: "width",
                      transitionDuration: "240ms",
                      transitionTimingFunction: "var(--ease-out)",
                    }}
                  />
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-3 font-mono text-xs text-muted-foreground">
                <span className="tabular-nums inline-flex items-center gap-1.5">
                  <Layers className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                  {snapshot.unlockedNodesCount}/{snapshot.totalNodesCount} Yetkinlik
                </span>
                <span aria-hidden="true">•</span>
                <span className="tabular-nums">{snapshot.scannedRepositories.length} Depo</span>
              </div>
            </div>

            {/* Real GitHub Avatar Framed by Evolving Rank Bezel */}
            <div className="relative mx-auto flex h-36 w-36 items-center justify-center">
              {!avatarFailed ? (
                /* eslint-disable-next-line @next/next/no-img-element -- dynamic GitHub avatar with safe monogram fallback */
                <img
                  src={avatarUrl}
                  alt={`${snapshot.githubUsername} GitHub profil fotoğrafı`}
                  width={108}
                  height={108}
                  referrerPolicy="no-referrer"
                  onError={() => setAvatarFailed(true)}
                  className="h-[108px] w-[108px] rounded-full object-cover outline outline-1 -outline-offset-1 outline-white/10"
                />
              ) : (
                <div
                  role="img"
                  aria-label={`${snapshot.githubUsername} baş harf monogramı`}
                  className={`flex h-[108px] w-[108px] items-center justify-center rounded-full font-display text-3xl font-bold tracking-wider outline outline-1 -outline-offset-1 outline-white/10 ${theme.monogramBg} ${theme.monogramText}`}
                >
                  {monogram}
                </div>
              )}
              <AvatarFrameRing rank={rankCode} />
            </div>
          </div>

          {/* Top Unlocked Skills — Uniform 2x2 Grid */}
          <div className="mt-5 border-t border-white/10 pt-3.5">
            <p className="font-mono text-[10px] font-semibold uppercase tracking-widest text-muted-foreground">
              Öne Çıkan Yetkinlikler
            </p>
            {topSkills.length === 0 ? (
              <p className="mt-2 text-xs text-muted-foreground">
                Henüz açılmış yetkinlik yok — Boss Quest görevleriyle ilk düğümleri açabilirsiniz.
              </p>
            ) : (
              <ul className="mt-2 grid grid-cols-2 gap-2">
                {topSkills.map((skill) => (
                  <li
                    key={skill.id}
                    className="flex items-center justify-between gap-2 rounded-lg border border-white/10 bg-white/[0.03] px-2.5 py-1.5 text-xs"
                  >
                    <span className="truncate font-medium text-foreground">{skill.name}</span>
                    <span className={`tabular-nums shrink-0 font-mono text-[11px] ${theme.accentText}`}>
                      {skill.xp}
                    </span>
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
