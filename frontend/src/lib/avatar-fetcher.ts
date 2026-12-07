import { validateGitHubUsername } from "./github-username";

const AVATAR_HOST = "https://avatars.githubusercontent.com";
const MAX_AVATAR_BYTES = 512 * 1024; // 512 KiB hard cap
const FETCH_TIMEOUT_MS = 2500;

const ALLOWED_IMAGE_MIMES = new Set(["image/png", "image/jpeg", "image/webp"]);

export function getGitHubAvatarUrl(username: string, size = 240): string {
  const clampedSize = Math.max(64, Math.min(size, 460));
  return `${AVATAR_HOST}/${encodeURIComponent(username.trim())}?s=${clampedSize}`;
}

export function getInitialsMonogram(username: string): string {
  const cleaned = username.trim().replace(/[^a-zA-Z0-9-]/g, "");
  if (!cleaned) return "TT";
  const parts = cleaned.split("-").filter(Boolean);
  if (parts.length >= 2) {
    return `${parts[0][0]}${parts[1][0]}`.toUpperCase();
  }
  return cleaned.slice(0, 2).toUpperCase();
}

/**
 * Safely fetches a user's GitHub avatar on the server for base64 embedding inside SVG/PNG cards:
 * - Strict allowlisted GitHub avatar host (no caller-supplied URLs -> zero SSRF)
 * - Strict 2.5s timeout and 512 KiB streaming byte cap
 * - Strict raster MIME allowlist (png/jpeg/webp only, rejects SVG/HTML)
 * - Returns null cleanly on any failure so callers can render the monogram fallback
 */
export async function fetchGitHubAvatarDataUri(
  rawUsername: string
): Promise<string | null> {
  const validation = validateGitHubUsername(rawUsername);
  if (!validation.valid || !validation.value) {
    return null;
  }

  const targetUrl = getGitHubAvatarUrl(validation.value, 240);

  try {
    const response = await fetch(targetUrl, {
      method: "GET",
      redirect: "follow",
      cache: "force-cache",
      headers: {
        Accept: "image/png, image/jpeg, image/webp",
        "User-Agent": "GitUpskill-CardRenderer/1.0",
      },
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });

    if (!response.ok) {
      return null;
    }

    // Verify final redirected origin remains on trusted GitHub avatar hosts
    const finalUrl = response.url ? new URL(response.url) : null;
    if (
      finalUrl &&
      (finalUrl.protocol !== "https:" ||
        (finalUrl.hostname !== "githubusercontent.com" &&
          !finalUrl.hostname.endsWith(".githubusercontent.com")))
    ) {
      return null;
    }

    const rawMime = (response.headers.get("content-type") ?? "")
      .split(";")[0]
      .trim()
      .toLowerCase();
    if (!ALLOWED_IMAGE_MIMES.has(rawMime)) {
      return null;
    }

    const contentLengthHeader = response.headers.get("content-length");
    if (contentLengthHeader) {
      const declaredSize = Number.parseInt(contentLengthHeader, 10);
      if (Number.isFinite(declaredSize) && declaredSize > MAX_AVATAR_BYTES) {
        return null;
      }
    }

    const reader = response.body?.getReader();
    if (!reader) {
      return null;
    }

    const chunks: Uint8Array[] = [];
    let totalBytes = 0;

    while (true) {
      const { done, value } = await reader.read();
      if (done) break;
      if (!value) continue;
      totalBytes += value.byteLength;
      if (totalBytes > MAX_AVATAR_BYTES) {
        await reader.cancel();
        return null;
      }
      chunks.push(value);
    }

    if (totalBytes === 0) {
      return null;
    }

    const combined = Buffer.concat(chunks, totalBytes);
    return `data:${rawMime};base64,${combined.toString("base64")}`;
  } catch {
    return null;
  }
}
