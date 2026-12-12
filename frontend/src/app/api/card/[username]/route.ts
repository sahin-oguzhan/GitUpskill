import { NextRequest, NextResponse } from "next/server";
import { Resvg } from "@resvg/resvg-js";
import { fetchGitHubAvatarDataUri } from "@/lib/avatar-fetcher";
import { loadCardChassisDataUri } from "@/lib/card-chassis";
import { resolveCardFontFiles } from "@/lib/card-fonts";
import { generateDeveloperCardSvg } from "@/lib/card-svg";
import { resolveEarnedTitle } from "@/lib/developer-titles";
import { validateGitHubUsername } from "@/lib/github-username";
import type { GitUpskillSnapshotResponse } from "@/lib/gitupskill-types";
import { isLocale, type Locale } from "@/lib/i18n";

export const runtime = "nodejs";

function getBackendUrl(): string {
  const configured =
    process.env.BACKEND_INTERNAL_URL?.trim() ||
    process.env.NEXT_PUBLIC_API_URL?.trim();
  return configured ? configured.replace(/\/+$/, "") : "http://localhost:8080";
}

async function resolveSnapshot(
  username: string
): Promise<GitUpskillSnapshotResponse | null> {
  try {
    const res = await fetch(
      `${getBackendUrl()}/api/v1/public/github/${encodeURIComponent(username)}/tree`,
      { cache: "no-store", signal: AbortSignal.timeout(8000) }
    );
    if (!res.ok) {
      return null;
    }
    return (await res.json()) as GitUpskillSnapshotResponse;
  } catch {
    return null;
  }
}

export async function GET(
  request: NextRequest,
  context: { params: Promise<{ username: string }> }
) {
  const { username: rawUsername } = await context.params;
  const validation = validateGitHubUsername(rawUsername);
  if (!validation.valid || !validation.value) {
    return NextResponse.json(
      {
        title: "Invalid GitHub Username",
        detail: validation.error ?? "Invalid GitHub username format.",
      },
      { status: 400 }
    );
  }

  const formatParam = (request.nextUrl.searchParams.get("format") ?? "png").toLowerCase();
  if (formatParam !== "png" && formatParam !== "svg") {
    return NextResponse.json(
      {
        title: "Unsupported Format",
        detail: "Supported formats are 'png' and 'svg'.",
      },
      { status: 400 }
    );
  }

  const titleParam = request.nextUrl.searchParams.get("title");
  const langParam = request.nextUrl.searchParams.get("lang")?.toLowerCase();
  const locale: Locale = isLocale(langParam) ? langParam : "tr";
  const download = request.nextUrl.searchParams.get("download") === "1";

  const snapshot = await resolveSnapshot(validation.value);
  if (!snapshot) {
    return NextResponse.json(
      {
        title: "GitUpskill Snapshot Not Found",
        detail:
          "Scan this GitHub username first on GitUpskill to generate their developer card.",
      },
      { status: 404 }
    );
  }

  // Strictly validate requested title ID against the user's actually earned titles
  const earnedTitle = resolveEarnedTitle(snapshot, titleParam);

  // Load local cropped CPU chassis PNG and safely fetch GitHub avatar in parallel
  const [avatarDataUri, chassisDataUri] = await Promise.all([
    fetchGitHubAvatarDataUri(snapshot.githubUsername),
    loadCardChassisDataUri(snapshot.characterRank.code),
  ]);
  const svg = generateDeveloperCardSvg(
    snapshot,
    avatarDataUri,
    chassisDataUri,
    earnedTitle,
    locale
  );
  const safeFilename = `gitupskill-${validation.canonical}.${formatParam}`;

  if (formatParam === "svg") {
    const headers: Record<string, string> = {
      "Content-Type": "image/svg+xml; charset=utf-8",
      "Content-Security-Policy":
        "default-src 'none'; img-src data:; style-src 'unsafe-inline'; sandbox",
      "X-Content-Type-Options": "nosniff",
      "Cache-Control": "public, max-age=300, s-maxage=600",
    };
    if (download) {
      headers["Content-Disposition"] = `attachment; filename="${safeFilename}"`;
    }
    return new NextResponse(svg, { status: 200, headers });
  }

  const fontFiles = resolveCardFontFiles();
  const resvg = new Resvg(svg, {
    fitTo: { mode: "width", value: 1200 },
    font: {
      fontFiles,
      loadSystemFonts: fontFiles.length === 0,
      defaultFontFamily: "DejaVu Sans",
      sansSerifFamily: "DejaVu Sans",
      monospaceFamily: "DejaVu Sans Mono",
    },
  });
  const pngBuffer = resvg.render().asPng();

  const headers: Record<string, string> = {
    "Content-Type": "image/png",
    "Content-Length": String(pngBuffer.byteLength),
    "X-Content-Type-Options": "nosniff",
    "Cache-Control": "public, max-age=300, s-maxage=600",
  };
  if (download) {
    headers["Content-Disposition"] = `attachment; filename="${safeFilename}"`;
  }

  return new NextResponse(new Uint8Array(pngBuffer), { status: 200, headers });
}
