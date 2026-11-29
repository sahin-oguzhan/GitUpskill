"use client";

import type { CharacterRankCode } from "@/lib/techtree-types";

interface CharacterArtworkProps {
  rank: CharacterRankCode;
  className?: string;
}

/**
 * Vector RPG character emblem that visibly evolves with developer rank:
 * APPRENTICE (Çırak) -> BATTLEMAGE -> GRAND_ARCHITECT
 */
export function CharacterArtwork({ rank, className }: CharacterArtworkProps) {
  if (rank === "GRAND_ARCHITECT") {
    return (
      <svg
        viewBox="0 0 180 180"
        className={className}
        role="img"
        aria-label="Grand Architect karakter amblemi"
      >
        <defs>
          <radialGradient id="ga-aura" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#F59E0B" stopOpacity="0.34" />
            <stop offset="100%" stopColor="#F59E0B" stopOpacity="0" />
          </radialGradient>
        </defs>
        <circle cx="90" cy="90" r="82" fill="url(#ga-aura)" />
        <circle
          cx="90"
          cy="90"
          r="70"
          fill="none"
          stroke="#F59E0B"
          strokeOpacity="0.28"
          strokeWidth="1.5"
          strokeDasharray="4 6"
        />
        <circle
          cx="90"
          cy="90"
          r="56"
          fill="none"
          stroke="#FDE68A"
          strokeOpacity="0.5"
          strokeWidth="1.5"
        />
        {/* Crown Halo */}
        <polygon points="90,22 103,44 77,44" fill="#FDE68A" />
        <polygon points="64,34 78,49 58,52" fill="#F59E0B" />
        <polygon points="116,34 122,52 102,49" fill="#F59E0B" />
        {/* Cloak & Sovereign Shoulders */}
        <path
          d="M46,144 L60,96 L90,84 L120,96 L134,144 Z"
          fill="#2B1D0B"
          stroke="#F59E0B"
          strokeWidth="2"
        />
        <path
          d="M68,144 L76,104 L90,116 L104,104 L112,144 Z"
          fill="#F59E0B"
          fillOpacity="0.28"
        />
        {/* Hood & Luminous Visor */}
        <path
          d="M67,86 C67,63 76,52 90,49 C104,52 113,63 113,86 L105,102 L90,108 L75,102 Z"
          fill="#171007"
          stroke="#FDE68A"
          strokeWidth="2"
        />
        <polygon points="80,80 100,80 95,86 85,86" fill="#FDE68A" />
        {/* Orbital DAG Constellation */}
        <circle cx="34" cy="84" r="5.5" fill="#FDE68A" />
        <circle cx="146" cy="84" r="5.5" fill="#FDE68A" />
        <circle cx="90" cy="146" r="5.5" fill="#F59E0B" />
        <line x1="40" y1="86" x2="64" y2="100" stroke="#F59E0B" strokeOpacity="0.6" strokeWidth="1.5" />
        <line x1="140" y1="86" x2="116" y2="100" stroke="#F59E0B" strokeOpacity="0.6" strokeWidth="1.5" />
      </svg>
    );
  }

  if (rank === "BATTLEMAGE") {
    return (
      <svg
        viewBox="0 0 180 180"
        className={className}
        role="img"
        aria-label="Battlemage karakter amblemi"
      >
        <defs>
          <radialGradient id="bm-aura" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#38BDF8" stopOpacity="0.32" />
            <stop offset="100%" stopColor="#38BDF8" stopOpacity="0" />
          </radialGradient>
        </defs>
        <circle cx="90" cy="90" r="80" fill="url(#bm-aura)" />
        <circle
          cx="90"
          cy="90"
          r="66"
          fill="none"
          stroke="#38BDF8"
          strokeOpacity="0.3"
          strokeWidth="1.5"
          strokeDasharray="6 4"
        />
        <polygon
          points="90,28 140,58 140,122 90,152 40,122 40,58"
          fill="none"
          stroke="#7DD3FC"
          strokeOpacity="0.45"
          strokeWidth="1.5"
        />
        {/* Armored Tunic & Crystalline Pauldrons */}
        <path
          d="M48,144 L58,98 L90,86 L122,98 L132,144 Z"
          fill="#112040"
          stroke="#38BDF8"
          strokeWidth="2"
        />
        <polygon points="46,98 67,91 62,112" fill="#38BDF8" fillOpacity="0.52" />
        <polygon points="134,98 113,91 118,112" fill="#38BDF8" fillOpacity="0.52" />
        {/* Arcane Helm & Eyes */}
        <path
          d="M69,86 C69,66 78,55 90,52 C102,55 111,66 111,86 L104,102 L90,106 L76,102 Z"
          fill="#091326"
          stroke="#7DD3FC"
          strokeWidth="2"
        />
        <rect x="79" y="79" width="7" height="3.5" rx="1.5" fill="#7DD3FC" />
        <rect x="94" y="79" width="7" height="3.5" rx="1.5" fill="#7DD3FC" />
        {/* Runic Core Crystal */}
        <polygon points="90,105 102,119 90,133 78,119" fill="#38BDF8" stroke="#BAE6FD" strokeWidth="1.5" />
      </svg>
    );
  }

  return (
    <svg
      viewBox="0 0 180 180"
      className={className}
      role="img"
      aria-label="Çırak karakter amblemi"
    >
      <defs>
        <radialGradient id="ap-aura" cx="50%" cy="50%" r="50%">
          <stop offset="0%" stopColor="#34D399" stopOpacity="0.28" />
          <stop offset="100%" stopColor="#34D399" stopOpacity="0" />
        </radialGradient>
      </defs>
      <circle cx="90" cy="90" r="76" fill="url(#ap-aura)" />
      <circle
        cx="90"
        cy="90"
        r="58"
        fill="none"
        stroke="#34D399"
        strokeOpacity="0.3"
        strokeWidth="1.5"
      />
      {/* Apprentice Cloak */}
      <path
        d="M54,144 L64,100 L90,90 L116,100 L126,144 Z"
        fill="#0D2420"
        stroke="#34D399"
        strokeWidth="2"
      />
      {/* Hood */}
      <path
        d="M70,88 C70,68 79,57 90,54 C101,57 110,68 110,88 L103,102 L77,102 Z"
        fill="#071311"
        stroke="#6EE7B7"
        strokeWidth="2"
      />
      <circle cx="84" cy="82" r="2.5" fill="#6EE7B7" />
      <circle cx="96" cy="82" r="2.5" fill="#6EE7B7" />
      {/* Lantern Staff */}
      <line x1="128" y1="62" x2="128" y2="144" stroke="#34D399" strokeWidth="2.5" strokeLinecap="round" />
      <polygon points="128,49 138,62 128,75 118,62" fill="#6EE7B7" fillOpacity="0.9" />
    </svg>
  );
}
