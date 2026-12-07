import { NextRequest, NextResponse } from "next/server";
import { Resvg } from "@resvg/resvg-js";
import { fetchGitHubAvatarDataUri } from "@/lib/avatar-fetcher";
import { loadCardChassisDataUri } from "@/lib/card-chassis";
import { generateDeveloperCardSvg } from "@/lib/card-svg";
import { findDemoPreset } from "@/lib/demo-presets";
import { resolveEarnedTitle } from "@/lib/developer-titles";
import { validateGitHubUsername } from "@/lib/github-username";
import type { GitUpskillSnapshotResponse } from "@/lib/gitupskill-types";

export const runtime = "nodejs";

function getBackendUrl(): string {
  const configured =
    process.env.BACKEND_INTERNAL_URL?.trim() ||
    process.env.NEXT_PUBLIC_API_URL?.trim();
  return configured ? configured.replace(/\/+$/, "") : "http://localhost:8080";
}

async function resolveSnapshot(
  username: string,
  demoKey: string | null
): Promise<GitUpskillSnapshotResponse | null> {
  if (demoKey) {
    const preset = findDemoPreset(demoKey);
    if (preset) {
      return {
        ...preset.snapshot,
        githubUsername: username,
        canonicalUsername: username.toLowerCase(),
      };
    }
  }

  const presetByName = findDemoPreset(username);
  if (presetByName) {
    return presetByName.snapshot;
  }

  try {
    const res = await fetch(
      `${getBackendUrl()}/api/v1/public/github/${encodeURIComponent(username)}/tree`,
      { cache: "no-store", signal: AbortSignal.timeout(4000) }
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

  const demoKey = request.nextUrl.searchParams.get("demo");
  const titleParam = request.nextUrl.searchParams.get("title");
  const download = request.nextUrl.searchParams.get("download") === "1";

  const snapshot = await resolveSnapshot(validation.value, demoKey);
  if (!snapshot) {
    return NextResponse.json(
      {
        title: "GitUpskill Snapshot Not Found",
        detail:
          "Scan this GitHub username first or append ?demo=grand-architect for Demo Mode.",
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
    earnedTitle
  );
  const safeFilename = `gitupskill-${validation.canonical}.${formatParam}`;

  if (formatParam === "svg") {
    const headers: Record<string, string> = {
      "Content-Type": "image/svg+xml; charset=utf-8",
      "Content-Security-Policy": "default-src 'none'; sandbox",
      "X-Content-Type-Options": "nosniff",
      "Cache-Control": "public, max-age=300, s-maxage=600",
    };
    if (download) {
      headers["Content-Disposition"] = `attachment; filename="${safeFilename}"`;
    }
    return new NextResponse(svg, { status: 200, headers });
  }

  const resvg = new Resvg(svg, {
    fitTo: { mode: "width", value: 1200 },
    font: {
      loadSystemFonts: true,
      defaultFontFamily: "sans-serif",
    },
  });
  const pngBuffer = resvg.render().asPng();

  const headers: Record<string, string> = {
    "Content-Type": "image/png",
    "X-Content-Type-Options": "nosniff",
    "Cache-Control": "public, max-age=300, s-maxage=600",
  };
  if (download) {
    headers["Content-Disposition"] = `attachment; filename="${safeFilename}"`;
  }

  return new NextResponse(new Uint8Array(pngBuffer), { status: 200, headers });
}
