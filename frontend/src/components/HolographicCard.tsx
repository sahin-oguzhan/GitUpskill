"use client";

import { useEffect, useRef, useState } from "react";
import { Download, ExternalLink, X } from "lucide-react";
import { getGitHubAvatarUrl, getInitialsMonogram } from "@/lib/avatar-fetcher";
import type { DeveloperTitleOption } from "@/lib/developer-titles";
import { SkillLogo } from "@/lib/skill-icons";
import type { CharacterRankCode, TechTreeSnapshotResponse } from "@/lib/techtree-types";
import { MotherboardBackdrop } from "./RankBorderFrame";

interface HolographicCardProps {
  snapshot: TechTreeSnapshotResponse;
  demoKey?: string | null;
  selectedTitle?: DeveloperTitleOption | null;
  selectedTitleId?: string | null;
}

const RANK_CARD_CONFIG: Record<
  CharacterRankCode,
  {
    imageSrc: string;
    stageLabel: string;
    outerAura: string;
    accentText: string;
    primaryText: string;
    mutedText: string;
    levelChip: string;
    busFrame: string;
    cellStartRgb: [number, number, number];
    cellEndRgb: [number, number, number];
    cellFrontierHex: string;
    cellGlowRgba: string;
    ringSecondary: string;
    reactiveConic: string;
    reactiveHoverGlow: string;
    foilGlow: string;
    monogramBg: string;
    monogramText: string;
  }
> = {
  BRONZE: {
    imageSrc: "/cards/bronze.png",
    stageLabel: "Aşama 1/6 · Bronze (Seviye 1–2)",
    outerAura: "0 12px 32px -10px rgba(154, 98, 60, 0.42)",
    accentText: "text-[#F2CBA8]",
    primaryText: "text-white",
    mutedText: "text-[#E6D3C5]/85",
    levelChip: "border-[#C8885B]/50 bg-[#C8885B]/18 text-[#F2CBA8]",
    busFrame: "border-[#C8885B]/35 bg-black/55",
    cellStartRgb: [148, 86, 46],
    cellEndRgb: [242, 203, 168],
    cellFrontierHex: "#FFE3C4",
    cellGlowRgba: "rgba(242, 203, 168, 0.72)",
    ringSecondary: "#B87A4E",
    reactiveConic:
      "transparent 0deg, rgba(242,203,168,0.88) 38deg, transparent 86deg, transparent 360deg",
    reactiveHoverGlow: "0 0 18px rgba(200, 136, 91, 0.36)",
    foilGlow: "rgba(230, 181, 143, 0.065)",
    monogramBg: "bg-[#24160F]",
    monogramText: "text-[#F2CBA8]",
  },
  SILVER: {
    imageSrc: "/cards/silver.png",
    stageLabel: "Aşama 2/6 · Silver (Seviye 3–4)",
    outerAura: "0 14px 36px -8px rgba(100, 116, 139, 0.5)",
    accentText: "text-slate-200",
    primaryText: "text-white",
    mutedText: "text-slate-200/85",
    levelChip: "border-slate-300/50 bg-slate-200/15 text-white",
    busFrame: "border-slate-300/35 bg-black/58",
    cellStartRgb: [148, 163, 184],
    cellEndRgb: [248, 250, 252],
    cellFrontierHex: "#FFFFFF",
    cellGlowRgba: "rgba(226, 232, 240, 0.85)",
    ringSecondary: "#CBD5E1",
    reactiveConic:
      "transparent 0deg, rgba(255,255,255,0.95) 40deg, transparent 92deg, transparent 360deg",
    reactiveHoverGlow: "0 0 20px rgba(226, 232, 240, 0.42)",
    foilGlow: "rgba(255, 255, 255, 0.075)",
    monogramBg: "bg-slate-900",
    monogramText: "text-slate-100",
  },
  GOLD: {
    imageSrc: "/cards/gold.png",
    stageLabel: "Aşama 3/6 · Gold (Seviye 5–6)",
    outerAura: "0 14px 40px -8px rgba(245, 158, 11, 0.54)",
    accentText: "text-amber-300",
    primaryText: "text-white",
    mutedText: "text-amber-100/85",
    levelChip: "border-amber-300/50 bg-amber-400/18 text-amber-200",
    busFrame: "border-amber-300/35 bg-black/60",
    cellStartRgb: [217, 119, 6],
    cellEndRgb: [254, 240, 138],
    cellFrontierHex: "#FEF9C3",
    cellGlowRgba: "rgba(254, 240, 138, 0.85)",
    ringSecondary: "#F59E0B",
    reactiveConic:
      "transparent 0deg, rgba(254,240,138,0.98) 42deg, rgba(245,158,11,0.7) 75deg, transparent 118deg, transparent 195deg, rgba(254,240,138,0.4) 225deg, transparent 260deg, transparent 360deg",
    reactiveHoverGlow: "0 0 24px rgba(245, 158, 11, 0.5)",
    foilGlow: "rgba(254, 240, 138, 0.075)",
    monogramBg: "bg-amber-950",
    monogramText: "text-amber-200",
  },
  PLATINUM: {
    imageSrc: "/cards/platinum.png",
    stageLabel: "Aşama 4/6 · Platinum (Seviye 7–8)",
    outerAura: "0 14px 42px -8px rgba(45, 212, 191, 0.52)",
    accentText: "text-teal-200",
    primaryText: "text-white",
    mutedText: "text-teal-50/85",
    levelChip: "border-teal-300/50 bg-teal-400/18 text-teal-100",
    busFrame: "border-teal-300/35 bg-black/60",
    cellStartRgb: [8, 145, 178],
    cellEndRgb: [153, 246, 228],
    cellFrontierHex: "#CCFBF1",
    cellGlowRgba: "rgba(153, 246, 228, 0.85)",
    ringSecondary: "#2DD4BF",
    reactiveConic:
      "transparent 0deg, rgba(204,251,241,0.98) 42deg, rgba(45,212,191,0.78) 78deg, transparent 122deg, transparent 195deg, rgba(153,246,228,0.45) 225deg, transparent 265deg, transparent 360deg",
    reactiveHoverGlow: "0 0 26px rgba(45, 212, 191, 0.52)",
    foilGlow: "rgba(153, 246, 228, 0.08)",
    monogramBg: "bg-teal-950",
    monogramText: "text-teal-100",
  },
  DIAMOND: {
    imageSrc: "/cards/diamond.png",
    stageLabel: "Aşama 5/6 · Diamond (Seviye 9–10)",
    outerAura: "0 14px 46px -6px rgba(59, 130, 246, 0.6)",
    accentText: "text-sky-200",
    primaryText: "text-white",
    mutedText: "text-sky-100/85",
    levelChip: "border-sky-300/50 bg-sky-400/18 text-sky-100",
    busFrame: "border-sky-300/38 bg-black/60",
    cellStartRgb: [37, 99, 235],
    cellEndRgb: [186, 230, 253],
    cellFrontierHex: "#E0F2FE",
    cellGlowRgba: "rgba(186, 230, 253, 0.9)",
    ringSecondary: "#60A5FA",
    reactiveConic:
      "transparent 0deg, rgba(255,255,255,0.98) 34deg, rgba(125,211,252,0.92) 64deg, rgba(59,130,246,0.72) 96deg, transparent 136deg, transparent 190deg, rgba(186,230,253,0.6) 225deg, transparent 268deg, transparent 360deg",
    reactiveHoverGlow: "0 0 28px rgba(96, 165, 250, 0.6)",
    foilGlow: "rgba(186, 230, 253, 0.085)",
    monogramBg: "bg-blue-950",
    monogramText: "text-sky-100",
  },
  GRAND_ARCHITECT: {
    imageSrc: "/cards/grand-architect.png",
    stageLabel: "Aşama 6/6 · Grand Architect (Seviye 11+)",
    outerAura:
      "0 14px 52px -6px rgba(168, 85, 247, 0.66), 0 0 26px -6px rgba(192, 132, 252, 0.45)",
    accentText: "text-purple-200",
    primaryText: "text-white",
    mutedText: "text-purple-100/85",
    levelChip: "border-purple-400/55 bg-purple-500/20 text-purple-100",
    busFrame: "border-purple-400/40 bg-black/62",
    cellStartRgb: [147, 51, 234],
    cellEndRgb: [253, 230, 138],
    cellFrontierHex: "#FEF08A",
    cellGlowRgba: "rgba(216, 180, 254, 0.95)",
    ringSecondary: "#A855F7",
    reactiveConic:
      "transparent 0deg, rgba(254,240,138,0.98) 32deg, rgba(216,180,254,0.95) 66deg, rgba(168,85,247,0.85) 104deg, transparent 144deg, transparent 188deg, rgba(253,224,71,0.68) 224deg, rgba(192,132,252,0.55) 256deg, transparent 288deg, transparent 360deg",
    reactiveHoverGlow:
      "0 0 30px rgba(168, 85, 247, 0.68), 0 0 18px rgba(250, 204, 21, 0.35)",
    foilGlow: "rgba(192, 132, 252, 0.095)",
    monogramBg: "bg-[#1A0D2B]",
    monogramText: "text-purple-200",
  },
};

const MAX_INLINE_ICONS = 16;
const XP_BUS_CELLS = 20;

function lerpCellColor(
  start: [number, number, number],
  end: [number, number, number],
  ratio: number
): string {
  const r = Math.round(start[0] + (end[0] - start[0]) * ratio);
  const g = Math.round(start[1] + (end[1] - start[1]) * ratio);
  const b = Math.round(start[2] + (end[2] - start[2]) * ratio);
  return `rgb(${r}, ${g}, ${b})`;
}

export function HolographicCard({
  snapshot,
  demoKey,
  selectedTitle,
  selectedTitleId,
}: HolographicCardProps) {
  const cardRef = useRef<HTMLDivElement>(null);
  const sheenRef = useRef<HTMLDivElement>(null);
  const reactiveRimRef = useRef<HTMLDivElement>(null);
  const reactiveAuraRef = useRef<HTMLDivElement>(null);
  const [avatarFailed, setAvatarFailed] = useState(false);
  const [overflowOpen, setOverflowOpen] = useState(false);

  const rankCode = snapshot.characterRank.code;
  const cfg = RANK_CARD_CONFIG[rankCode];
  const avatarUrl = getGitHubAvatarUrl(snapshot.githubUsername, 240);
  const monogram = getInitialsMonogram(snapshot.githubUsername);

  useEffect(() => {
    setAvatarFailed(false);
    setOverflowOpen(false);
  }, [snapshot.githubUsername, snapshot.snapshotId]);

  useEffect(() => {
    if (!overflowOpen) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOverflowOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [overflowOpen]);

  const unlockedSkills = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp);
  const hasOverflow = unlockedSkills.length > MAX_INLINE_ICONS;
  const visibleLogos = hasOverflow
    ? unlockedSkills.slice(0, MAX_INLINE_ICONS - 1)
    : unlockedSkills;
  const overflowSkills = hasOverflow
    ? unlockedSkills.slice(MAX_INLINE_ICONS - 1)
    : [];

  const querySuffix = `${demoKey ? `&demo=${encodeURIComponent(demoKey)}` : ""}&title=${encodeURIComponent(selectedTitleId ?? "none")}`;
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
    const rotateY = (px - 0.5) * 7.5;
    const rotateX = (0.5 - py) * 5.5;

    cardRef.current.style.transform = `perspective(1100px) rotateX(${rotateX.toFixed(2)}deg) rotateY(${rotateY.toFixed(2)}deg)`;
    // Subtle restrained brushed-metal hover sheen (no bright spotlight glare)
    sheenRef.current.style.opacity = "1";
    sheenRef.current.style.background = `radial-gradient(circle at ${(px * 100).toFixed(1)}% ${(py * 100).toFixed(1)}%, ${cfg.foilGlow}, transparent 42%)`;

    // Pointer-reactive directional specular rim around the 3D square CPU socket
    if (reactiveRimRef.current && reactiveAuraRef.current) {
      const sockX = rect.left + rect.width * 0.7406;
      const sockY = rect.top + rect.height * 0.5017;
      const angleRad = Math.atan2(e.clientY - sockY, e.clientX - sockX);
      const angleDeg = (angleRad * 180) / Math.PI + 55;
      reactiveRimRef.current.style.opacity = "1";
      reactiveRimRef.current.style.background = `conic-gradient(from ${angleDeg.toFixed(1)}deg, ${cfg.reactiveConic})`;
      reactiveAuraRef.current.style.opacity = "1";
    }
  };

  const handlePointerLeave = () => {
    if (!cardRef.current || !sheenRef.current) return;
    cardRef.current.style.transform = "perspective(1100px) rotateX(0deg) rotateY(0deg)";
    sheenRef.current.style.opacity = "0";
    if (reactiveRimRef.current) reactiveRimRef.current.style.opacity = "0";
    if (reactiveAuraRef.current) reactiveAuraRef.current.style.opacity = "0";
  };

  const textShadow = "0 1px 3px rgba(0, 0, 0, 0.88)";
  const clampedPct = Math.max(0, Math.min(100, snapshot.progressPercent));
  const litCellCount =
    clampedPct <= 0
      ? 0
      : Math.min(XP_BUS_CELLS, Math.max(1, Math.round((clampedPct / 100) * XP_BUS_CELLS)));

  return (
    <section
      aria-labelledby="holo-card-heading"
      className="surface-paper rounded-2xl bg-white p-5 space-y-4"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2
            id="holo-card-heading"
            className="font-display text-sm font-semibold tracking-tight text-foreground"
          >
            Paylaşılabilir İşlemci Kartı
          </h2>
          <p className="text-xs text-muted-foreground">{cfg.stageLabel}</p>
        </div>

        <div className="flex items-center gap-2">
          <a
            href={pngDownloadHref}
            className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1.5 rounded-lg bg-[#16181D] px-3 py-1.5 text-xs font-medium text-white hover:bg-[#2A2E37]"
          >
            <Download className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            <span>PNG İndir</span>
          </a>
          <a
            href={svgPreviewHref}
            target="_blank"
            rel="noopener noreferrer"
            className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1.5 rounded-lg border border-border bg-[#FAFAF7] px-3 py-1.5 text-xs font-medium text-foreground hover:bg-secondary"
          >
            <ExternalLink className="h-3.5 w-3.5 text-muted-foreground" strokeWidth={1.75} aria-hidden="true" />
            <span>SVG</span>
          </a>
        </div>
      </div>

      {/* Hardware Micro-PCB Socket Bay */}
      <div className="relative rounded-xl border border-[#E7E5DE] bg-[#FAF9F5] p-4 sm:p-6">
        <div className="pointer-events-none absolute inset-0 overflow-hidden rounded-xl">
          <MotherboardBackdrop rank={rankCode} />
        </div>

        {/* Real 960x595 Cropped CPU Chassis Card with 3D Sculpted Square CPU Socket */}
        <div className="relative z-10">
          <div
            ref={cardRef}
            onPointerMove={handlePointerMove}
            onPointerLeave={handlePointerLeave}
            style={{
              aspectRatio: "960 / 595",
              boxShadow: cfg.outerAura,
              transitionProperty: "transform, box-shadow",
              transitionDuration: "220ms",
              transitionTimingFunction: "var(--ease-out)",
              transformStyle: "preserve-3d",
            }}
            className="relative w-full overflow-hidden rounded-[8px] bg-[#111216] select-none"
          >
            {/* 1. Clean Symmetric CPU Chassis Artwork with Sculpted 3D Square Socket */}
            {/* eslint-disable-next-line @next/next/no-img-element -- local cropped CPU chassis PNG */}
            <img
              src={cfg.imageSrc}
              alt={`${snapshot.characterRank.titleTr} CPU işlemci şasisi`}
              className="pointer-events-none absolute inset-0 h-full w-full object-cover"
            />

            {/* 2. Ultra-Subtle Brushed-Metal Glint Sweep */}
            <div
              aria-hidden="true"
              className="cpu-metal-sweep pointer-events-none absolute inset-y-0 left-0 w-1/3 bg-gradient-to-r from-transparent via-white/[0.04] to-transparent"
            />

            {/* 3. Restrained Pointer-Interactive Anodized Sheen */}
            <div
              ref={sheenRef}
              aria-hidden="true"
              style={{
                transitionProperty: "opacity",
                transitionDuration: "220ms",
                transitionTimingFunction: "var(--ease-out)",
              }}
              className="pointer-events-none absolute inset-0 opacity-0"
            />

            {/* 4. POINTER-REACTIVE DIRECTIONAL SPECULAR RIM ON THE 3D SQUARE SOCKET */}
            <div
              style={{
                left: "74.06%",
                top: "50.17%",
                width: "25.4%",
                transform: "translate(-50%, -50%)",
              }}
              className="pointer-events-none absolute aspect-square"
            >
              {/* Calm static hairline rim at rest */}
              <div
                aria-hidden="true"
                style={{ borderColor: `${cfg.ringSecondary}35` }}
                className="absolute inset-0 rounded-[6px] border"
              />
              {/* Ambient hover halo waking up gently on hover */}
              <div
                ref={reactiveAuraRef}
                aria-hidden="true"
                style={{
                  boxShadow: cfg.reactiveHoverGlow,
                  transitionProperty: "opacity",
                  transitionDuration: "260ms",
                  transitionTimingFunction: "var(--ease-out)",
                }}
                className="absolute inset-0 rounded-[6px] opacity-0"
              />
              {/* Pointer-angled metallic specular rim masked strictly to the 2.5px outer socket bezel */}
              <div
                ref={reactiveRimRef}
                aria-hidden="true"
                style={{
                  padding: "2.5px",
                  WebkitMask:
                    "linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0)",
                  WebkitMaskComposite: "xor",
                  mask: "linear-gradient(#fff 0 0) content-box, linear-gradient(#fff 0 0)",
                  maskComposite: "exclude",
                  transitionProperty: "opacity",
                  transitionDuration: "220ms",
                  transitionTimingFunction: "var(--ease-out)",
                }}
                className="absolute inset-0 rounded-[6px] opacity-0"
              />
            </div>

            {/* 5. REAL GITHUB AVATAR SEATED MILLIMETER-FLUSH INSIDE THE 3D SOCKET DIE CAVITY */}
            <div
              style={{
                left: "74.06%",
                top: "50.17%",
                width: "16.2%",
                transform: "translate(-50%, -50%)",
              }}
              className="absolute aspect-square overflow-hidden rounded-[8px] shadow-[inset_0_2px_10px_rgba(0,0,0,0.75)] ring-1 ring-black/60"
            >
              {!avatarFailed ? (
                /* eslint-disable-next-line @next/next/no-img-element -- dynamic GitHub avatar seated inside 3D square CPU socket */
                <img
                  src={avatarUrl}
                  alt={`${snapshot.githubUsername} GitHub profil fotoğrafı`}
                  referrerPolicy="no-referrer"
                  onError={() => setAvatarFailed(true)}
                  className="h-full w-full object-cover"
                />
              ) : (
                <div
                  role="img"
                  aria-label={`${snapshot.githubUsername} baş harf monogramı`}
                  className={`flex h-full w-full items-center justify-center font-display text-xl font-bold tracking-wider sm:text-2xl ${cfg.monogramBg} ${cfg.monogramText}`}
                >
                  {monogram}
                </div>
              )}
            </div>

            {/* 6. LEFT BRUSHED-METAL IHS CONTENT ZONE (Identity + XP Core-Bus + Personal Title Slot) */}
            <div
              style={{
                left: "14.5%",
                top: "19.5%",
                width: "44.5%",
                height: "49.5%",
              }}
              className="absolute flex flex-col justify-between"
            >
              {/* Identity + Naturally Integrated Level Indicator */}
              <div className="space-y-1">
                <p
                  style={{ textShadow }}
                  className={`truncate font-display text-lg font-bold leading-tight tracking-tight sm:text-[26px] ${cfg.primaryText}`}
                >
                  @{snapshot.githubUsername}
                </p>
                <div className="flex flex-wrap items-center gap-2">
                  <span
                    style={{ textShadow }}
                    className={`font-mono text-[11px] font-bold uppercase tracking-[0.1em] sm:text-xs ${cfg.accentText}`}
                  >
                    {snapshot.characterRank.titleTr}
                  </span>
                  <span
                    className={`tabular-nums inline-flex items-center rounded border px-1.5 py-0.5 font-mono text-[10px] font-semibold leading-none ${cfg.levelChip}`}
                  >
                    Lv. {snapshot.level}
                  </span>
                </div>
              </div>

              {/* Silicon Core-Bus Segmented XP Telemetry Gauge & Core Stats */}
              <div className="space-y-1.5">
                <div
                  style={{ textShadow }}
                  className={`flex items-baseline justify-between font-mono text-[10px] sm:text-[11px] ${cfg.primaryText}`}
                >
                  <span className="inline-flex items-center gap-1.5">
                    <span
                      aria-hidden="true"
                      style={{
                        backgroundColor: cfg.cellFrontierHex,
                        boxShadow: `0 0 6px ${cfg.cellGlowRgba}`,
                      }}
                      className="h-1.5 w-1.5 shrink-0 rounded-full"
                    />
                    <span className="tabular-nums font-bold">
                      {snapshot.totalXp.toLocaleString("tr-TR")} XP
                    </span>
                  </span>
                  <span className={`tabular-nums font-semibold ${cfg.accentText}`}>
                    %{clampedPct}
                  </span>
                </div>

                {/* Recessed 20-Cell Hardware Die-Bus Channel */}
                <div
                  role="progressbar"
                  aria-valuenow={clampedPct}
                  aria-valuemin={0}
                  aria-valuemax={100}
                  aria-label="Seviye ilerleme yüzdesi"
                  className={`relative grid grid-cols-[repeat(20,minmax(0,1fr))] gap-[2px] rounded-[4px] border p-[3px] shadow-[inset_0_1px_4px_rgba(0,0,0,0.9)] sm:gap-[2.5px] ${cfg.busFrame}`}
                >
                  {Array.from({ length: XP_BUS_CELLS }, (_, idx) => {
                    const isLit = idx < litCellCount;
                    const isFrontier = isLit && idx === litCellCount - 1 && clampedPct < 100;
                    const cellRatio = idx / (XP_BUS_CELLS - 1);
                    const cellBg = isFrontier
                      ? cfg.cellFrontierHex
                      : isLit
                        ? lerpCellColor(cfg.cellStartRgb, cfg.cellEndRgb, cellRatio)
                        : undefined;

                    return (
                      <span
                        key={idx}
                        aria-hidden="true"
                        style={
                          isLit
                            ? {
                                backgroundColor: cellBg,
                                boxShadow: isFrontier
                                  ? `0 0 7px ${cfg.cellGlowRgba}, inset 0 1px 0 rgba(255,255,255,0.65)`
                                  : "inset 0 1px 0 rgba(255,255,255,0.35)",
                              }
                            : undefined
                        }
                        className={`block h-[7px] rounded-[1.5px] transition-opacity duration-200 sm:h-[9px] ${
                          isLit
                            ? isFrontier
                              ? "xp-frontier-pulse"
                              : ""
                            : "bg-white/[0.07] ring-1 ring-inset ring-white/[0.04]"
                        }`}
                      />
                    );
                  })}
                </div>

                <p
                  style={{ textShadow }}
                  className={`tabular-nums font-mono text-[9.5px] font-medium tracking-wide sm:text-[10.5px] ${cfg.mutedText}`}
                >
                  {snapshot.unlockedNodesCount}/{snapshot.totalNodesCount} Yetkinlik ·{" "}
                  {snapshot.scannedRepositories.length} Depo
                </p>
              </div>

              {/* Dedicated Personal Developer-Syntax Title Nameplate (<Title />) */}
              <div className="min-h-[26px] flex items-center">
                {selectedTitle ? (
                  <div
                    className={`inline-flex max-w-full items-center rounded-md border px-2.5 py-1 backdrop-blur-[2px] shadow-[inset_0_1px_0_rgba(255,255,255,0.12)] ${cfg.levelChip}`}
                  >
                    <span
                      style={{ textShadow }}
                      className="truncate font-mono text-[10px] font-semibold tracking-[0.02em] sm:text-[11.5px]"
                    >
                      <span
                        style={{ color: cfg.cellFrontierHex }}
                        className="opacity-80"
                      >
                        &lt;
                      </span>
                      {selectedTitle.label}
                      <span
                        style={{ color: cfg.cellFrontierHex }}
                        className="opacity-80"
                      >
                        {" "}/&gt;
                      </span>
                    </span>
                  </div>
                ) : null}
              </div>
            </div>

            {/* 7. FULL-WIDTH BOTTOM FRAMEWORK LOGO CORRIDOR (Borderless High-Clarity Vector Logos) */}
            <div
              style={{
                left: "14.5%",
                right: "14.2%",
                top: "72%",
              }}
              className="absolute flex items-center"
            >
              {visibleLogos.length === 0 ? (
                <p style={{ textShadow }} className={`font-mono text-[10px] ${cfg.mutedText}`}>
                  Henüz açılmış teknoloji rozeti yok.
                </p>
              ) : (
                <ul
                  aria-label="Açılan teknoloji rozetleri"
                  className="flex w-full flex-nowrap items-center gap-[1.35%]"
                >
                  {visibleLogos.map((skill) => (
                    <li key={skill.id} className="w-[4.95%] shrink-0">
                      <span
                        title={`${skill.name} · ${skill.xp} XP`}
                        aria-label={`${skill.name} (${skill.xp} XP)`}
                        className="flex aspect-square w-full cursor-default items-center justify-center drop-shadow-[0_2px_4px_rgba(0,0,0,0.85)]"
                      >
                        <SkillLogo
                          skillId={skill.id}
                          size={28}
                          className="h-full w-full"
                        />
                      </span>
                    </li>
                  ))}
                  {overflowSkills.length > 0 && (
                    <li className="w-[4.95%] shrink-0">
                      <button
                        type="button"
                        aria-expanded={overflowOpen}
                        aria-label={`Diğer ${overflowSkills.length} teknolojiyi göster`}
                        onClick={() => setOverflowOpen((prev) => !prev)}
                        className={`tactile-press focus-ring flex aspect-square w-full items-center justify-center rounded-full bg-black/55 font-mono text-[9px] font-bold shadow-[0_2px_6px_rgba(0,0,0,0.7)] ring-1 ring-inset ring-white/25 transition-colors hover:bg-black/80 hover:ring-white/60 sm:text-[10px] ${cfg.accentText}`}
                      >
                        +{overflowSkills.length}
                      </button>
                    </li>
                  )}
                </ul>
              )}
            </div>
          </div>

          {/* Interactive Popover for Remaining Unlocked Technologies (+N) */}
          {overflowOpen && overflowSkills.length > 0 && (
            <div
              role="dialog"
              aria-label="Diğer açılan teknolojiler"
              className="surface-paper mt-3 rounded-xl bg-white p-3.5 shadow-lg"
            >
              <div className="mb-2.5 flex items-center justify-between gap-2">
                <p className="text-xs font-semibold text-foreground">
                  Diğer Açılan Teknolojiler ({overflowSkills.length})
                </p>
                <button
                  type="button"
                  onClick={() => setOverflowOpen(false)}
                  aria-label="Listeyi kapat"
                  className="tactile-press focus-ring inline-flex h-6 w-6 items-center justify-center rounded-md text-muted-foreground hover:bg-secondary hover:text-foreground"
                >
                  <X className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                </button>
              </div>
              <ul className="grid grid-cols-2 gap-1.5 sm:grid-cols-3">
                {overflowSkills.map((skill) => (
                  <li
                    key={skill.id}
                    className="flex items-center justify-between gap-2 rounded-lg border border-border bg-[#FAFAF7] px-2.5 py-1.5 text-xs"
                  >
                    <span className="inline-flex min-w-0 items-center gap-2">
                      <span className="flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#0B0F19] ring-1 ring-black/15">
                        <SkillLogo skillId={skill.id} size={15} className="h-[15px] w-[15px]" />
                      </span>
                      <span className="truncate font-medium text-foreground">
                        {skill.name}
                      </span>
                    </span>
                    <span className="tabular-nums shrink-0 font-mono text-[10px] text-muted-foreground">
                      {skill.xp} XP
                    </span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
