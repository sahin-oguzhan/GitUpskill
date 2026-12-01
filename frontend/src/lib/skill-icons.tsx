import React from "react";

interface SkillLogoSpec {
  brandColor: string;
  viewBox: string;
  /** Pure SVG inner markup shared between React UI and server-side @resvg/resvg-js card-svg.ts */
  markup: string;
}

const SKILL_LOGO_SPECS: Record<string, SkillLogoSpec> = {
  "java-core": {
    brandColor: "#F89820",
    viewBox: "0 0 32 32",
    markup: `
      <path d="M13 11.5c-1.8-1.4.8-3.4.2-5.5 2.4 1.3.4 3.4 1.6 4.7" fill="none" stroke="#FB923C" stroke-width="2" stroke-linecap="round"/>
      <path d="M17.8 11c-1.4-1.3.7-2.8.1-4.6 2 1.1.3 2.9 1.3 3.9" fill="none" stroke="#FB923C" stroke-width="1.8" stroke-linecap="round"/>
      <path d="M8.5 14h12.5v5.5a5 5 0 0 1-5 5h-2.5a5 5 0 0 1-5-5V14z" fill="#60A5FA"/>
      <path d="M21 15.5h2.2a2.2 2.2 0 0 1 0 4.4H21" fill="none" stroke="#60A5FA" stroke-width="2.2" stroke-linecap="round"/>
      <path d="M7.5 26.8c4.5 1.3 11 1.3 15.5 0" fill="none" stroke="#FB923C" stroke-width="2.2" stroke-linecap="round"/>
    `,
  },
  "spring-boot": {
    brandColor: "#6DB33F",
    viewBox: "0 0 32 32",
    markup: `
      <polygon points="16,2.5 27.7,9.2 27.7,22.8 16,29.5 4.3,22.8 4.3,9.2" fill="#6DB33F"/>
      <path d="M16 9v7" stroke="#FFFFFF" stroke-width="2.6" stroke-linecap="round"/>
      <path d="M11.6 11.8a6.2 6.2 0 1 0 8.8 0" fill="none" stroke="#FFFFFF" stroke-width="2.5" stroke-linecap="round"/>
    `,
  },
  "spring-security": {
    brandColor: "#6DB33F",
    viewBox: "0 0 32 32",
    markup: `
      <path d="M16 3l10.5 4v8.2c0 6.8-4.5 11.4-10.5 13.8C10 26.6 5.5 22 5.5 15.2V7L16 3z" fill="#6DB33F"/>
      <path d="M11.5 16.5l3 3 6.2-6.8" fill="none" stroke="#FFFFFF" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>
    `,
  },
  "nodejs-backend": {
    brandColor: "#5FA04E",
    viewBox: "0 0 32 32",
    markup: `
      <polygon points="16,2.5 27.5,9.2 27.5,22.8 16,29.5 4.5,22.8 4.5,9.2" fill="#5FA04E"/>
      <text x="16" y="20" text-anchor="middle" fill="#FFFFFF" font-family="DejaVu Sans, Arial, sans-serif" font-size="11" font-weight="800">JS</text>
    `,
  },
  typescript: {
    brandColor: "#3178C6",
    viewBox: "0 0 32 32",
    markup: `
      <rect x="3" y="3" width="26" height="26" rx="4" fill="#3178C6"/>
      <text x="18" y="24" text-anchor="middle" fill="#FFFFFF" font-family="DejaVu Sans, Arial, sans-serif" font-size="13.5" font-weight="800">TS</text>
    `,
  },
  react: {
    brandColor: "#61DAFB",
    viewBox: "0 0 32 32",
    markup: `
      <circle cx="16" cy="16" r="2.7" fill="#61DAFB"/>
      <ellipse cx="16" cy="16" rx="12" ry="4.8" fill="none" stroke="#61DAFB" stroke-width="1.8"/>
      <ellipse cx="16" cy="16" rx="12" ry="4.8" fill="none" stroke="#61DAFB" stroke-width="1.8" transform="rotate(60 16 16)"/>
      <ellipse cx="16" cy="16" rx="12" ry="4.8" fill="none" stroke="#61DAFB" stroke-width="1.8" transform="rotate(120 16 16)"/>
    `,
  },
  nextjs: {
    brandColor: "#FFFFFF",
    viewBox: "0 0 32 32",
    markup: `
      <circle cx="16" cy="16" r="13" fill="#0B0C10" stroke="#FFFFFF" stroke-width="1.6"/>
      <path d="M11 22V10.5l11.5 14.2" fill="none" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"/>
      <line x1="21" y1="10.5" x2="21" y2="17.5" stroke="#FFFFFF" stroke-width="2.2" stroke-linecap="round"/>
    `,
  },
  "tailwind-css": {
    brandColor: "#38BDF8",
    viewBox: "0 0 32 32",
    markup: `
      <path d="M16 8.5c-3.8 0-6.2 1.9-7.1 5.7 1.4-1.9 3.1-2.6 5-2.1 1.1.3 1.9 1.1 2.7 2 1.4 1.4 3 3.1 6.5 3.1 3.8 0 6.2-1.9 7.1-5.7-1.4 1.9-3.1 2.6-5 2.1-1.1-.3-1.9-1.1-2.7-2C21.1 10.2 19.5 8.5 16 8.5z" fill="#38BDF8"/>
      <path d="M8.9 16.8c-3.8 0-6.2 1.9-7.1 5.7 1.4-1.9 3.1-2.6 5-2.1 1.1.3 1.9 1.1 2.7 2 1.4 1.4 3 3.1 6.5 3.1 3.8 0 6.2-1.9 7.1-5.7-1.4 1.9-3.1 2.6-5 2.1-1.1-.3-1.9-1.1-2.7-2-1.4-1.4-3-3.1-6.5-3.1z" fill="#38BDF8"/>
    `,
  },
  postgresql: {
    brandColor: "#60A5FA",
    viewBox: "0 0 32 32",
    markup: `
      <path d="M22.5 9.2c-1.5-2.3-4-3.7-6.8-3.7-4.5 0-8.2 3.6-8.2 8.2 0 3.7 1.7 7.1 4.2 8.7l.6 4.1 3-1.6c.4.1.9.1 1.4.1 1.5 0 2.7-.6 3.5-1.6.7 1.5 1.8 2.4 3.2 2.1 1.3-.3 1.9-1.8 1.4-3.7-.3-1.2-.3-2.5.2-4.1.6-2.1.6-6.2-2.5-8.5z" fill="#3B82F6" stroke="#BFDBFE" stroke-width="1"/>
      <circle cx="14.2" cy="12.5" r="1.5" fill="#FFFFFF"/>
      <path d="M18.5 13c1.8 0 3.2 1.4 3.2 3.3 0 2.2-.8 4.4-2.4 5.5" fill="none" stroke="#E0F2FE" stroke-width="1.6" stroke-linecap="round"/>
    `,
  },
  mongodb: {
    brandColor: "#47A248",
    viewBox: "0 0 32 32",
    markup: `
      <path d="M16 3.5C12.2 8.8 9.8 13.1 9.8 18c0 4.3 2.5 7.7 5.5 9.2l.7 1.8.7-1.8c3-1.5 5.5-4.9 5.5-9.2 0-4.9-2.4-9.2-6.2-14.5z" fill="#47A248"/>
      <path d="M16 4.2v23.6" stroke="#A7F3D0" stroke-width="1.4" stroke-linecap="round"/>
    `,
  },
  redis: {
    brandColor: "#DC382D",
    viewBox: "0 0 32 32",
    markup: `
      <polygon points="16,20.5 27.5,15.5 16,10.5 4.5,15.5" fill="#A41E11"/>
      <polygon points="16,24.5 27.5,19.5 16,14.5 4.5,19.5" fill="#DC382D"/>
      <polygon points="16,16.5 27.5,11.5 16,6.5 4.5,11.5" fill="#EF4444"/>
      <circle cx="16" cy="11.5" r="2.2" fill="#FFFFFF"/>
    `,
  },
  "apache-kafka": {
    brandColor: "#EAEAEA",
    viewBox: "0 0 32 32",
    markup: `
      <line x1="12" y1="7" x2="12" y2="25" stroke="#EAEAEA" stroke-width="2.2"/>
      <line x1="12" y1="16" x2="21.5" y2="10.5" stroke="#EAEAEA" stroke-width="2"/>
      <line x1="12" y1="16" x2="21.5" y2="21.5" stroke="#EAEAEA" stroke-width="2"/>
      <circle cx="12" cy="7" r="3" fill="#0F172A" stroke="#EAEAEA" stroke-width="2"/>
      <circle cx="12" cy="16" r="3.4" fill="#0F172A" stroke="#EAEAEA" stroke-width="2.2"/>
      <circle cx="12" cy="25" r="3" fill="#0F172A" stroke="#EAEAEA" stroke-width="2"/>
      <circle cx="22" cy="10.5" r="3" fill="#0F172A" stroke="#EAEAEA" stroke-width="2"/>
      <circle cx="22" cy="21.5" r="3" fill="#0F172A" stroke="#EAEAEA" stroke-width="2"/>
    `,
  },
  docker: {
    brandColor: "#2496ED",
    viewBox: "0 0 32 32",
    markup: `
      <rect x="7" y="13.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <rect x="11.3" y="13.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <rect x="15.6" y="13.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <rect x="11.3" y="9.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <rect x="15.6" y="9.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <rect x="15.6" y="5.5" width="3.5" height="3.2" rx="0.5" fill="#2496ED"/>
      <path d="M4.5 18h18.8c1.5-.2 2.9-1.1 3.7-2.4.8 1.2.9 2.7.2 4.1-1.3 2.8-4.7 5.3-10.7 5.3-7.5 0-12-3.4-12-7z" fill="#2496ED"/>
      <circle cx="21.5" cy="20.4" r="1" fill="#FFFFFF"/>
    `,
  },
  kubernetes: {
    brandColor: "#326CE5",
    viewBox: "0 0 32 32",
    markup: `
      <polygon points="16,2.5 26.5,7.5 29,19 21.8,28 10.2,28 3,19 5.5,7.5" fill="#326CE5"/>
      <circle cx="16" cy="16" r="6.2" fill="none" stroke="#FFFFFF" stroke-width="1.9"/>
      <circle cx="16" cy="16" r="2.2" fill="#FFFFFF"/>
      <line x1="16" y1="6.8" x2="16" y2="25.2" stroke="#FFFFFF" stroke-width="1.6" stroke-linecap="round"/>
      <line x1="7.8" y1="11.5" x2="24.2" y2="20.5" stroke="#FFFFFF" stroke-width="1.6" stroke-linecap="round"/>
      <line x1="24.2" y1="11.5" x2="7.8" y2="20.5" stroke="#FFFFFF" stroke-width="1.6" stroke-linecap="round"/>
    `,
  },
  terraform: {
    brandColor: "#A855F7",
    viewBox: "0 0 32 32",
    markup: `
      <polygon points="11.8,4 20,8.7 20,17.8 11.8,13.1" fill="#A855F7"/>
      <polygon points="21.4,9.5 28.5,5.4 28.5,14.5 21.4,18.6" fill="#818CF8"/>
      <polygon points="3.5,8.5 10.6,12.6 10.6,21.7 3.5,17.6" fill="#A855F7"/>
      <polygon points="11.8,14.5 20,19.2 20,28.3 11.8,23.6" fill="#C084FC"/>
    `,
  },
  "aws-cloud": {
    brandColor: "#FF9900",
    viewBox: "0 0 32 32",
    markup: `
      <text x="16" y="16.5" text-anchor="middle" fill="#FFFFFF" font-family="DejaVu Sans, Arial, sans-serif" font-size="10.5" font-weight="800">aws</text>
      <path d="M5.5 21.5c5.8 4 14.8 4 20.5-.4" fill="none" stroke="#FF9900" stroke-width="2.4" stroke-linecap="round"/>
      <path d="M23.5 19.6l3.3.9-1.1 3.3" fill="none" stroke="#FF9900" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"/>
    `,
  },
  "github-actions": {
    brandColor: "#2088FF",
    viewBox: "0 0 32 32",
    markup: `
      <circle cx="16" cy="16" r="12" fill="none" stroke="#2088FF" stroke-width="2.2"/>
      <polygon points="13.2,10.8 22.2,16 13.2,21.2" fill="#2088FF"/>
      <circle cx="25.5" cy="9" r="2.2" fill="#60A5FA"/>
      <circle cx="6.5" cy="23" r="2.2" fill="#60A5FA"/>
    `,
  },
  "automated-testing": {
    brandColor: "#10B981",
    viewBox: "0 0 32 32",
    markup: `
      <circle cx="16" cy="16" r="12.2" fill="#064E3B" stroke="#10B981" stroke-width="2"/>
      <path d="M10.5 16.5l3.6 3.6 7.4-8.2" fill="none" stroke="#6EE7B7" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>
    `,
  },
};

const FALLBACK_SPEC: SkillLogoSpec = {
  brandColor: "#94A3B8",
  viewBox: "0 0 32 32",
  markup: `
    <polygon points="16,4 27,10.5 27,21.5 16,28 5,21.5 5,10.5" fill="none" stroke="#94A3B8" stroke-width="2"/>
    <circle cx="16" cy="16" r="3.5" fill="#94A3B8"/>
  `,
};

export function getSkillBrandColor(skillId: string): string {
  return (SKILL_LOGO_SPECS[skillId] ?? FALLBACK_SPEC).brandColor;
}

/**
 * Returns self-contained nested `<svg>` markup for embedding inside card-svg.ts
 * so @resvg/resvg-js PNG exports display the exact same framework logos.
 */
export function getSkillLogoSvgNested(
  skillId: string,
  x: number,
  y: number,
  size: number
): string {
  const spec = SKILL_LOGO_SPECS[skillId] ?? FALLBACK_SPEC;
  return `<svg x="${x}" y="${y}" width="${size}" height="${size}" viewBox="${spec.viewBox}">${spec.markup}</svg>`;
}

interface SkillLogoProps {
  skillId: string;
  size?: number;
  className?: string;
}

/**
 * Crisp inline vector framework logo for React UI cards & badges.
 */
export function SkillLogo({ skillId, size = 24, className }: SkillLogoProps) {
  const spec = SKILL_LOGO_SPECS[skillId] ?? FALLBACK_SPEC;
  return (
    <svg
      width={size}
      height={size}
      viewBox={spec.viewBox}
      aria-hidden="true"
      className={className}
      dangerouslySetInnerHTML={{ __html: spec.markup }}
    />
  );
}
