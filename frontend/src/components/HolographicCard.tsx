"use client";

import { useRef } from "react";
import { Download, ExternalLink, Layers, Sparkles } from "lucide-react";
import type { CharacterRankCode, TechTreeSnapshotResponse } from "@/lib/techtree-types";
import { CharacterArtwork } from "./CharacterArtwork";

interface HolographicCardProps {
  snapshot: TechTreeSnapshotResponse;
  demoKey?: string | null;
}

const RANK_THEME: Record<
  CharacterRankCode,
  {
    shellBg: string;
    border: string;
    accentText: string;
    badge: string;
    barFill: string;
    foilGlow: string;
    stageLabel: string;
  }
> = {
  APPRENTICE: {
    shellBg: "bg-gradient-to-br from-[#091513] via-[#0C1C19] to-[#0E201D]",
    border: "border-emerald-500/30",
    accentText: "text-emerald-300",
    badge: "bg-emerald-950/80 text-emerald-200 border-emerald-500/35",
    barFill: "bg-gradient-to-r from-emerald-500 to-teal-300",
    foilGlow: "rgba(52, 211, 153, 0.22)",
    stageLabel: "Aşama 1/3 • Çırak",
  },
  BATTLEMAGE: {
    shellBg: "bg-gradient-to-br from-[#0A1326] via-[#0F1B36] to-[#132145]",
    border: "border-sky-400/35",
    accentText: "text-sky-300",
    badge: "bg-sky-950/80 text-sky-200 border-sky-400/35",
    barFill: "bg-gradient-to-r from-indigo-400 to-sky-300",
    foilGlow: "rgba(56, 189, 248, 0.24)",
    stageLabel: "Aşama 2/3 • Battlemage",
  },
  GRAND_ARCHITECT: {
    shellBg: "bg-gradient-to-br from-[#171109] via-[#21170B] to-[#2B1D0D]",
    border: "border-amber-400/40",
    accentText: "text-amber-300",
    badge: "bg-amber-950/80 text-amber-200 border-amber-400/40",
    barFill: "bg-gradient-to-r from-amber-500 to-yellow-200",
    foilGlow: "rgba(245, 158, 11, 0.26)",
    stageLabel: "Aşama 3/3 • Grand Architect",
  },
};

export function HolographicCard({ snapshot, demoKey }: HolographicCardProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const sheenRef = useRef<HTMLDivElement>(null);

  const rankCode = snapshot.characterRank.code;
  const theme = RANK_THEME[rankCode];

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
    sheenRef.current.style.background = `radial-gradient(circle at ${(px * 100).toFixed(1)}% ${(py * 100).toFixed(1)}%, ${theme.foilGlow}, transparent 62%)`;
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
            3D Holografik Geliştirici Kartı
          </h2>
          <p className="text-xs text-muted-foreground">
            {theme.stageLabel} • Seviye atladıkça merkezdeki RPG karakteri evrimleşir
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

      {/* Concentric outer (22px) -> p-2 (8px) -> inner (14px) */}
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
        className={`relative rounded-[22px] border p-2 shadow-2xl ${theme.shellBg} ${theme.border}`}
      >
        {/* Specular Holographic Sheen — purely decorative, never intercepts clicks */}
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

        <div className="relative rounded-[14px] border border-white/10 bg-black/25 p-5">
          {/* Top Bar */}
          <div className="flex items-center justify-between gap-3">
            <span className="inline-flex items-center gap-1.5 font-mono text-[11px] font-semibold uppercase tracking-widest text-muted-foreground">
              <Sparkles className={`h-3.5 w-3.5 ${theme.accentText}`} strokeWidth={1.75} aria-hidden="true" />
              TechTree // Skill Relic
            </span>
            <span
              className={`tabular-nums rounded-full border px-2.5 py-0.5 font-mono text-xs font-semibold ${theme.badge}`}
            >
              LVL {snapshot.level}
            </span>
          </div>

          {/* Center Grid: Identity + Evolving RPG Character */}
          <div className="mt-4 grid grid-cols-1 items-center gap-4 sm:grid-cols-[1fr_144px]">
            <div className="space-y-3">
              <div>
                <p className="font-display text-2xl font-bold tracking-tight text-foreground">
                  @{snapshot.githubUsername}
                </p>
                <p className={`mt-0.5 text-sm font-semibold ${theme.accentText}`}>
                  {snapshot.characterRank.titleTr}
                </p>
              </div>

              {/* XP Bar */}
              <div className="space-y-1.5">
                <div className="flex items-baseline justify-between font-mono text-xs">
                  <span className="tabular-nums font-semibold text-foreground">
                    {snapshot.totalXp.toLocaleString("tr-TR")} XP
                  </span>
                  <span className="tabular-nums text-muted-foreground">
                    Sonraki seviye: {snapshot.nextLevelXp.toLocaleString("tr-TR")} XP ({snapshot.progressPercent}%)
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

            {/* Evolving RPG Character Centerpiece */}
            <div className="mx-auto flex h-36 w-36 items-center justify-center rounded-2xl border border-white/10 bg-black/30 p-2">
              <CharacterArtwork rank={rankCode} className="h-32 w-32" />
            </div>
          </div>

          {/* Top Unlocked Skills */}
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
