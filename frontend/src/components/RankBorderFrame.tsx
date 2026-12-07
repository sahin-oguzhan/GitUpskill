"use client";

import type { CharacterRankCode } from "@/lib/gitupskill-types";

interface FrameProps {
  rank: CharacterRankCode;
}

const MICRO_PCB_THEME: Record<
  CharacterRankCode,
  { signal: string; signalAlt: string; flowClass: string; showSecondary: boolean }
> = {
  BRONZE: {
    signal: "#B87A4E",
    signalAlt: "#9A623C",
    flowClass: "micro-pcb-flow-slow",
    showSecondary: false,
  },
  SILVER: {
    signal: "#64748B",
    signalAlt: "#94A3B8",
    flowClass: "micro-pcb-flow-med",
    showSecondary: false,
  },
  GOLD: {
    signal: "#D97706",
    signalAlt: "#F59E0B",
    flowClass: "micro-pcb-flow-med",
    showSecondary: true,
  },
  PLATINUM: {
    signal: "#0D9488",
    signalAlt: "#14B8A6",
    flowClass: "micro-pcb-flow-fast",
    showSecondary: true,
  },
  DIAMOND: {
    signal: "#2563EB",
    signalAlt: "#3B82F6",
    flowClass: "micro-pcb-flow-fast",
    showSecondary: true,
  },
  GRAND_ARCHITECT: {
    signal: "#9333EA",
    signalAlt: "#D97706",
    flowClass: "micro-pcb-flow-fast",
    showSecondary: true,
  },
};

/**
 * Hardware-grade CAD micro-PCB backdrop for the light container around the CPU card:
 * - Ultra-fine 0.75px hairlines at subtle opacity
 * - Precision 45-degree mitered differential-pair routing (4px pitch)
 * - Tiny circular micro-vias (r=1.6) — zero loud text or chunky arrows
 */
export function MotherboardBackdrop({ rank }: FrameProps) {
  const t = MICRO_PCB_THEME[rank];

  const primaryTraces = [
    // Top differential pairs
    "M120,38 V18 L104,4 H54",
    "M125,38 V20 L108,8 H68",
    "M240,38 V16 L228,4 H182",
    "M245,38 V18 L232,8 H196",
    "M440,38 V18 L452,6 H508",
    "M445,38 V20 L456,10 H522",
    "M552,38 V20 L568,4 H628",
    "M557,38 V22 L572,8 H640",
    // Bottom differential pairs
    "M112,382 V402 L96,416 H46",
    "M117,382 V400 L100,412 H60",
    "M268,382 V404 L280,416 H334",
    "M273,382 V402 L284,412 H348",
    "M434,382 V402 L448,416 H502",
    "M439,382 V400 L452,412 H516",
    "M544,382 V400 L560,416 H624",
    "M549,382 V398 L564,412 H638",
    // Left bus pairs
    "M34,116 H18 L6,104 V56",
    "M34,121 H20 L10,109 V70",
    "M34,208 H12 L4,216 V248",
    "M34,296 H18 L6,308 V356",
    "M34,301 H20 L10,312 V370",
    // Right bus pairs
    "M646,116 H662 L674,104 V56",
    "M646,121 H660 L670,109 V70",
    "M646,208 H668 L676,216 V248",
    "M646,296 H662 L674,308 V356",
    "M646,301 H660 L670,312 V370",
  ];

  const microVias: Array<[number, number]> = [
    [54, 4],
    [68, 8],
    [182, 4],
    [196, 8],
    [508, 6],
    [522, 10],
    [628, 4],
    [640, 8],
    [46, 416],
    [60, 412],
    [334, 416],
    [348, 412],
    [502, 416],
    [516, 412],
    [624, 416],
    [638, 412],
    [6, 56],
    [10, 70],
    [4, 248],
    [6, 356],
    [10, 370],
    [674, 56],
    [670, 70],
    [676, 248],
    [674, 356],
    [670, 370],
  ];

  return (
    <svg
      viewBox="0 0 680 420"
      preserveAspectRatio="none"
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 h-full w-full"
    >
      {/* Ultra-fine 0.75px etched copper/drafting traces */}
      <g
        fill="none"
        stroke="#C8C5BC"
        strokeOpacity="0.52"
        strokeWidth="0.8"
        strokeLinecap="round"
        strokeLinejoin="round"
      >
        {primaryTraces.map((d, idx) => (
          <path key={idx} d={d} />
        ))}
      </g>

      {/* Precision tiny micro-vias at trace endpoints */}
      {microVias.map(([cx, cy], idx) => (
        <circle
          key={idx}
          cx={cx}
          cy={cy}
          r="1.7"
          fill="#FAF9F5"
          stroke="#BCB8AE"
          strokeOpacity="0.72"
          strokeWidth="0.75"
        />
      ))}

      {/* Subtle tier-colored micro-signal pulses along primary pairs */}
      <g
        fill="none"
        stroke={t.signal}
        strokeOpacity="0.52"
        strokeWidth="0.95"
        strokeLinecap="round"
        strokeLinejoin="round"
        className={t.flowClass}
      >
        <path d="M120,38 V18 L104,4 H54" />
        <path d="M552,38 V20 L568,4 H628" />
        <path d="M112,382 V402 L96,416 H46" />
        <path d="M544,382 V400 L560,416 H624" />
        <path d="M34,116 H18 L6,104 V56" />
        <path d="M646,296 H662 L674,308 V356" />
      </g>

      {/* Counter-flowing secondary micro-signal pair for Gold+ tiers */}
      {t.showSecondary && (
        <g
          fill="none"
          stroke={t.signalAlt}
          strokeOpacity="0.48"
          strokeWidth="0.9"
          strokeLinecap="round"
          strokeLinejoin="round"
          className="micro-pcb-flow-rev"
        >
          <path d="M245,38 V18 L232,8 H196" />
          <path d="M445,38 V20 L456,10 H522" />
          <path d="M273,382 V402 L284,412 H348" />
          <path d="M439,382 V400 L452,412 H516" />
          <path d="M646,121 H660 L670,109 V70" />
          <path d="M34,301 H20 L10,312 V370" />
        </g>
      )}
    </svg>
  );
}
