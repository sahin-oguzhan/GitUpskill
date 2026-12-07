import type { Metadata } from "next";
import { headers } from "next/headers";
import { Suspense } from "react";
import { GitUpskillWorkspace } from "@/components/GitUpskillWorkspace";
import { validateGitHubUsername } from "@/lib/github-username";

interface HomePageProps {
  searchParams: Promise<{
    user?: string;
    demo?: string;
    title?: string;
  }>;
}

async function resolvePublicOrigin(): Promise<string> {
  const configured = process.env.NEXT_PUBLIC_SITE_URL?.trim();
  if (configured) {
    return configured.replace(/\/+$/, "");
  }
  const h = await headers();
  const host = h.get("x-forwarded-host") ?? h.get("host");
  const proto = h.get("x-forwarded-proto") ?? "https";
  if (host) {
    return `${proto}://${host}`;
  }
  return "https://gitupskill.dev";
}

export async function generateMetadata({
  searchParams,
}: HomePageProps): Promise<Metadata> {
  const params = await searchParams;
  const userCheck = validateGitHubUsername(params.user ?? "");
  const demo = params.demo?.trim();
  const titleId = params.title?.trim();

  if (!userCheck.valid && !demo) {
    return {};
  }

  const username = userCheck.valid && userCheck.value ? userCheck.value : "octocat";
  const origin = await resolvePublicOrigin();

  const cardParams = new URLSearchParams({ format: "png" });
  if (demo) cardParams.set("demo", demo);
  if (titleId) cardParams.set("title", titleId);

  const ogImageUrl = `${origin}/api/card/${encodeURIComponent(username)}?${cardParams.toString()}`;

  const pageParams = new URLSearchParams({ user: username });
  if (demo) pageParams.set("demo", demo);
  if (titleId) pageParams.set("title", titleId);
  const canonicalUrl = `${origin}/?${pageParams.toString()}`;

  const pageTitle = `@${username} — GitUpskill Geliştirici Kartı & Yetenek Ağacı`;
  const pageDesc = `GitUpskill üzerinde @${username} geliştiricisinin GitHub yetenek ağacını ve geliştirici kartını incele.`;

  return {
    title: pageTitle,
    description: pageDesc,
    openGraph: {
      title: pageTitle,
      description: pageDesc,
      url: canonicalUrl,
      siteName: "GitUpskill",
      type: "website",
      images: [
        {
          url: ogImageUrl,
          width: 1200,
          height: 744,
          alt: `@${username} GitUpskill Geliştirici Kartı`,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title: pageTitle,
      description: pageDesc,
      images: [ogImageUrl],
    },
  };
}

function WorkspaceSkeleton() {
  return (
    <main className="mx-auto max-w-7xl px-4 py-12 sm:px-6">
      <div className="h-56 rounded-2xl border border-border bg-card/60" />
      <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="h-80 rounded-2xl border border-border bg-card/60" />
        <div className="h-80 rounded-2xl border border-border bg-card/60" />
      </div>
    </main>
  );
}

export default function HomePage() {
  return (
    <Suspense fallback={<WorkspaceSkeleton />}>
      <GitUpskillWorkspace />
    </Suspense>
  );
}
