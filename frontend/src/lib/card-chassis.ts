import fs from "node:fs/promises";
import path from "node:path";
import type { CharacterRankCode } from "./gitupskill-types";

const RANK_FILE_MAP: Record<CharacterRankCode, string> = {
  BRONZE: "bronze.png",
  SILVER: "silver.png",
  GOLD: "gold.png",
  PLATINUM: "platinum.png",
  DIAMOND: "diamond.png",
  GRAND_ARCHITECT: "grand-architect.png",
};

const chassisCache = new Map<CharacterRankCode, string>();

/**
 * Loads the cropped local CPU chassis PNG from `public/cards/*.png` as a cached
 * base64 data URI for server-side SVG / @resvg/resvg-js PNG generation.
 */
export async function loadCardChassisDataUri(
  rank: CharacterRankCode
): Promise<string | null> {
  const cached = chassisCache.get(rank);
  if (cached) {
    return cached;
  }

  const filename = RANK_FILE_MAP[rank];
  const candidatePaths = [
    path.join(process.cwd(), "public", "cards", filename),
    path.join(process.cwd(), "frontend", "public", "cards", filename),
  ];

  for (const filePath of candidatePaths) {
    try {
      const buffer = await fs.readFile(filePath);
      const dataUri = `data:image/png;base64,${buffer.toString("base64")}`;
      chassisCache.set(rank, dataUri);
      return dataUri;
    } catch {
      // Try next candidate path
    }
  }

  return null;
}
