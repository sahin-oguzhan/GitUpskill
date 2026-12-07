import type { Metadata } from "next";
import { headers } from "next/headers";
import { Suspense } from "react";
import { GitUpskillWorkspace } from "@/components/GitUpskillWorkspace";
import { validateGitHubUsername } from "@/lib/github-username";
import { DICTIONARIES, isLocale } from "@/lib/i18n";

interface HomePageProps {
  searchParams: Promise<{
    user?: string;
    demo?: string;
    title?: string;
    lang?: string;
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
  const locale = isLocale(params.lang?.toLowerCase())
    ? params.lang!.toLowerCase() as "tr" | "en"
    : "tr";
  const dict = DICTIONARIES[locale];
  const userCheck = validateGitHubUsername(params.user ?? "");
  const demo = params.demo?.trim();
  const titleId = params.title?.trim();

  if (!userCheck.valid && !demo) {
    return {
      title: dict.meta.siteTitle,
      description: dict.meta.siteDescription,
    };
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
  if (locale !== "tr") pageParams.set("lang", locale);
  const canonicalUrl = `${origin}/?${pageParams.toString()}`;

  const pageTitle = dict.meta.userPageTitle(username);
  const pageDesc = dict.meta.userPageDescription(username);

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
          alt: dict.meta.userCardAlt(username),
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
