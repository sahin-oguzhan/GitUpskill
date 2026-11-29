"use client";

import type { CharacterRankCode } from "@/lib/techtree-types";

interface FrameProps {
  rank: CharacterRankCode;
}

/**
 * Decorative vector perimeter ornaments for all 6 collectible rank borders.
 * Strictly pointer-events-none and aria-hidden so ornaments never intercept hits.
 */
export function CardFrameOverlay({ rank }: FrameProps) {
  const gradId = `card-frame-grad-${rank.toLowerCase()}`;

  return (
    <svg
      viewBox="0 0 600 340"
      preserveAspectRatio="none"
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 h-full w-full"
    >
      <defs>
        {rank === "BRONZE" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#B87A4E" />
            <stop offset="50%" stopColor="#8C532C" />
            <stop offset="100%" stopColor="#5C3419" />
          </linearGradient>
        )}
        {rank === "SILVER" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#F8FAFC" />
            <stop offset="50%" stopColor="#CBD5E1" />
            <stop offset="100%" stopColor="#64748B" />
          </linearGradient>
        )}
        {rank === "GOLD" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="50%" stopColor="#F59E0B" />
            <stop offset="100%" stopColor="#B45309" />
          </linearGradient>
        )}
        {rank === "PLATINUM" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#CCFBF1" />
            <stop offset="50%" stopColor="#2DD4BF" />
            <stop offset="100%" stopColor="#0E7490" />
          </linearGradient>
        )}
        {rank === "DIAMOND" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#E0F2FE" />
            <stop offset="50%" stopColor="#60A5FA" />
            <stop offset="100%" stopColor="#4338CA" />
          </linearGradient>
        )}
        {rank === "GRAND_ARCHITECT" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="48%" stopColor="#F59E0B" />
            <stop offset="100%" stopColor="#A855F7" />
          </linearGradient>
        )}
      </defs>

      {rank === "BRONZE" && (
        <>
          <rect x="2" y="2" width="596" height="336" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="4" />
          <circle cx="18" cy="18" r="3.5" fill="#CD8A5C" stroke="#3D2212" strokeWidth="1" />
          <circle cx="582" cy="18" r="3.5" fill="#CD8A5C" stroke="#3D2212" strokeWidth="1" />
          <circle cx="18" cy="322" r="3.5" fill="#CD8A5C" stroke="#3D2212" strokeWidth="1" />
          <circle cx="582" cy="322" r="3.5" fill="#CD8A5C" stroke="#3D2212" strokeWidth="1" />
        </>
      )}

      {rank === "SILVER" && (
        <>
          <rect x="2" y="2" width="596" height="336" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="4" />
          <line x1="72" y1="3" x2="528" y2="3" stroke="#FFFFFF" strokeOpacity="0.6" strokeWidth="1.5" />
          <path d="M12,34 L12,18 Q12,12 18,12 L34,12" fill="none" stroke="#F8FAFC" strokeWidth="2.5" strokeLinecap="round" />
          <path d="M588,34 L588,18 Q588,12 582,12 L566,12" fill="none" stroke="#F8FAFC" strokeWidth="2.5" strokeLinecap="round" />
          <path d="M12,306 L12,322 Q12,328 18,328 L34,328" fill="none" stroke="#CBD5E1" strokeWidth="2.5" strokeLinecap="round" />
          <path d="M588,306 L588,322 Q588,328 582,328 L566,328" fill="none" stroke="#CBD5E1" strokeWidth="2.5" strokeLinecap="round" />
        </>
      )}

      {rank === "GOLD" && (
        <>
          <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="5" />
          <polygon points="266,2 334,2 322,12 278,12" fill={`url(#${gradId})`} />
          <path d="M5,44 L5,18 Q5,5 18,5 L52,5 L42,13 L18,13 L13,18 L13,38 Z" fill={`url(#${gradId})`} />
          <path d="M595,44 L595,18 Q595,5 582,5 L548,5 L558,13 L582,13 L587,18 L587,38 Z" fill={`url(#${gradId})`} />
          <path d="M5,296 L5,322 Q5,335 18,335 L52,335 L42,327 L18,327 L13,322 L13,302 Z" fill={`url(#${gradId})`} />
          <path d="M595,296 L595,322 Q595,335 582,335 L548,335 L558,327 L582,327 L587,322 L587,302 Z" fill={`url(#${gradId})`} />
        </>
      )}

      {rank === "PLATINUM" && (
        <>
          <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="5" />
          <polygon points="9,28 28,9 44,9 9,44" fill="#CCFBF1" fillOpacity="0.7" />
          <polygon points="591,28 572,9 556,9 591,44" fill="#CCFBF1" fillOpacity="0.7" />
          <polygon points="9,312 28,331 44,331 9,296" fill="#5EEAD4" fillOpacity="0.55" />
          <polygon points="591,312 572,331 556,331 591,296" fill="#5EEAD4" fillOpacity="0.55" />
          <polygon points="300,1 312,9 300,17 288,9" fill="#CCFBF1" />
          <polygon points="300,323 310,331 300,339 290,331" fill="#5EEAD4" />
        </>
      )}

      {rank === "DIAMOND" && (
        <>
          <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="5.5" />
          <rect x="13" y="13" width="574" height="314" rx="12" fill="none" stroke="#A5B4FC" strokeOpacity="0.4" strokeWidth="1" strokeDasharray="10 6" />
          <polygon points="282,1 300,14 318,1 300,6" fill="#E0F2FE" />
          <polygon points="274,11 286,6 286,15" fill="#7DD3FC" />
          <polygon points="326,11 314,6 314,15" fill="#7DD3FC" />
          <polygon points="7,18 22,7 38,7 7,38" fill="#E0F2FE" fillOpacity="0.82" />
          <polygon points="593,18 578,7 562,7 593,38" fill="#E0F2FE" fillOpacity="0.82" />
          <polygon points="7,322 22,333 38,333 7,302" fill="#818CF8" fillOpacity="0.75" />
          <polygon points="593,322 578,333 562,333 593,302" fill="#818CF8" fillOpacity="0.75" />
        </>
      )}

      {rank === "GRAND_ARCHITECT" && (
        <>
          <rect x="2.5" y="2.5" width="595" height="335" rx="22" fill="none" stroke={`url(#${gradId})`} strokeWidth="6" />
          <rect x="12" y="12" width="576" height="316" rx="13" fill="none" stroke="#C084FC" strokeOpacity="0.65" strokeWidth="1.5" />
          {/* Sovereign Crown Runes */}
          <polygon points="300,0 310,16 290,16" fill="#FDE68A" />
          <polygon points="278,3 287,16 271,14" fill="#F59E0B" />
          <polygon points="322,3 329,14 313,16" fill="#F59E0B" />
          <polygon points="258,8 267,13 258,18 249,13" fill="#C084FC" />
          <polygon points="342,8 351,13 342,18 333,13" fill="#C084FC" />
          {/* Molten Gold/Violet Corner Blades */}
          <path d="M5,48 L5,18 Q5,5 18,5 L58,5 L46,14 L18,14 L14,18 L14,42 Z" fill={`url(#${gradId})`} />
          <path d="M595,48 L595,18 Q595,5 582,5 L542,5 L554,14 L582,14 L586,18 L586,42 Z" fill={`url(#${gradId})`} />
          <path d="M5,292 L5,322 Q5,335 18,335 L58,335 L46,326 L18,326 L14,322 L14,298 Z" fill={`url(#${gradId})`} />
          <path d="M595,292 L595,322 Q595,335 582,335 L542,335 L554,326 L582,326 L586,322 L586,298 Z" fill={`url(#${gradId})`} />
        </>
      )}
    </svg>
  );
}

/**
 * Matching circular/geometric avatar bezel framing the developer's GitHub photo.
 */
export function AvatarFrameRing({ rank }: FrameProps) {
  const gradId = `avatar-ring-grad-${rank.toLowerCase()}`;

  return (
    <svg
      viewBox="0 0 156 156"
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 h-full w-full"
    >
      <defs>
        {rank === "BRONZE" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#E6B58F" />
            <stop offset="100%" stopColor="#784323" />
          </linearGradient>
        )}
        {rank === "SILVER" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FFFFFF" />
            <stop offset="100%" stopColor="#64748B" />
          </linearGradient>
        )}
        {rank === "GOLD" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="100%" stopColor="#B45309" />
          </linearGradient>
        )}
        {rank === "PLATINUM" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#CCFBF1" />
            <stop offset="100%" stopColor="#0E7490" />
          </linearGradient>
        )}
        {rank === "DIAMOND" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#E0F2FE" />
            <stop offset="50%" stopColor="#60A5FA" />
            <stop offset="100%" stopColor="#4F46E5" />
          </linearGradient>
        )}
        {rank === "GRAND_ARCHITECT" && (
          <linearGradient id={gradId} x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FEF08A" />
            <stop offset="50%" stopColor="#F59E0B" />
            <stop offset="100%" stopColor="#A855F7" />
          </linearGradient>
        )}
      </defs>

      {rank === "BRONZE" && (
        <>
          <circle cx="78" cy="78" r="61" fill="none" stroke={`url(#${gradId})`} strokeWidth="3.5" />
          <circle cx="78" cy="17" r="3" fill="#E6B58F" />
          <circle cx="78" cy="139" r="3" fill="#E6B58F" />
        </>
      )}

      {rank === "SILVER" && (
        <>
          <circle cx="78" cy="78" r="66" fill="none" stroke="#E2E8F0" strokeOpacity="0.28" strokeWidth="1" />
          <circle cx="78" cy="78" r="61" fill="none" stroke={`url(#${gradId})`} strokeWidth="3.5" />
        </>
      )}

      {rank === "GOLD" && (
        <>
          <circle cx="78" cy="78" r="62" fill="none" stroke={`url(#${gradId})`} strokeWidth="4" />
          <polygon points="8,78 19,69 19,87" fill="#FEF08A" />
          <polygon points="148,78 137,69 137,87" fill="#FEF08A" />
          <polygon points="78,9 85,19 71,19" fill="#FDE68A" />
        </>
      )}

      {rank === "PLATINUM" && (
        <>
          <circle cx="78" cy="78" r="68" fill="none" stroke="#5EEAD4" strokeOpacity="0.38" strokeWidth="1.5" strokeDasharray="8 4" />
          <circle cx="78" cy="78" r="62" fill="none" stroke={`url(#${gradId})`} strokeWidth="4" />
          <polygon points="78,8 85,16 78,24 71,16" fill="#CCFBF1" />
          <polygon points="78,132 85,140 78,148 71,140" fill="#5EEAD4" />
        </>
      )}

      {rank === "DIAMOND" && (
        <>
          <polygon
            points="78,8 144,43 144,113 78,148 12,113 12,43"
            fill="none"
            stroke="#BAE6FD"
            strokeOpacity="0.58"
            strokeWidth="1.5"
          />
          <circle cx="78" cy="78" r="62" fill="none" stroke={`url(#${gradId})`} strokeWidth="4.5" />
          <polygon points="78,5 86,16 78,25 70,16" fill="#E0F2FE" />
          <polygon points="78,131 86,140 78,151 70,140" fill="#818CF8" />
        </>
      )}

      {rank === "GRAND_ARCHITECT" && (
        <>
          <circle cx="78" cy="78" r="71" fill="none" stroke="#C084FC" strokeOpacity="0.5" strokeWidth="1.5" strokeDasharray="5 5" />
          <circle cx="78" cy="78" r="63" fill="none" stroke={`url(#${gradId})`} strokeWidth="5" />
          {/* Sovereign Crown Halo */}
          <polygon points="78,3 88,18 68,18" fill="#FEF08A" />
          <polygon points="58,9 67,20 53,20" fill="#F59E0B" />
          <polygon points="98,9 103,20 89,20" fill="#F59E0B" />
          <circle cx="14" cy="78" r="4.5" fill="#C084FC" />
          <circle cx="142" cy="78" r="4.5" fill="#C084FC" />
        </>
      )}
    </svg>
  );
}
