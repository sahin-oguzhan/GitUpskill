import fs from "node:fs";
import path from "node:path";

const FONT_FILENAMES = [
  "DejaVuSans.ttf",
  "DejaVuSans-Bold.ttf",
  "DejaVuSansMono.ttf",
  "DejaVuSansMono-Bold.ttf",
] as const;

let cachedFontFiles: string[] | null = null;

/**
 * Resolves bundled DejaVu Sans & Mono TTF font paths from `public/fonts`
 * so `@resvg/resvg-js` renders text reliably even in fontless containers (e.g. Alpine).
 */
export function resolveCardFontFiles(): string[] {
  if (cachedFontFiles !== null) {
    return cachedFontFiles;
  }

  const candidateDirs = [
    path.join(process.cwd(), "public", "fonts"),
    path.join(process.cwd(), "frontend", "public", "fonts"),
  ];

  for (const dir of candidateDirs) {
    const resolved = FONT_FILENAMES.map((name) => path.join(dir, name)).filter(
      (filePath) => fs.existsSync(filePath)
    );
    if (resolved.length > 0) {
      cachedFontFiles = resolved;
      return resolved;
    }
  }

  cachedFontFiles = [];
  return [];
}
