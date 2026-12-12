import type { Metadata } from "next";
import { headers } from "next/headers";
import { validateGitHubUsername } from "@/lib/github-username";
import { DICTIONARIES, isLocale, type Locale } from "@/lib/i18n";

export type MetadataSection = "home" | "profile" | "leaderboard" | "compare";

export async function resolvePublicOrigin(): Promise<string> {
  const configured = process.env.NEXT_PUBLIC_SITE_URL?.trim();
  if (configured) {
    return configured.replace(/\/+$/, "");
  }
  const h = await headers();
  const host = h.get("x-forwarded-host") ?? h.get("host");
  const proto =
    h.get("x-forwarded-proto") ??
    (host?.startsWith("localhost") || host?.startsWith("127.0.0.1")
      ? "http"
      : "https");
  if (host) {
    return `${proto}://${host}`;
  }
  const vercelProd = process.env.VERCEL_PROJECT_PRODUCTION_URL?.trim();
  if (vercelProd) {
    return `https://${vercelProd.replace(/\/+$/, "")}`;
  }
  const vercelUrl = process.env.VERCEL_URL?.trim();
  if (vercelUrl) {
    return `https://${vercelUrl.replace(/\/+$/, "")}`;
  }
  return "https://gitupskill.dev";
}

interface BuildPageMetadataOptions {
  user?: string;
  titleId?: string;
  lang?: string;
  section?: MetadataSection;
}

export async function buildPageMetadata({
  user,
  titleId,
  lang,
  section = "home",
}: BuildPageMetadataOptions): Promise<Metadata> {
  const normalizedLang = lang?.toLowerCase();
  const locale: Locale = isLocale(normalizedLang) ? normalizedLang : "tr";
  const dict = DICTIONARIES[locale];
  const userCheck = validateGitHubUsername(user ?? "");
  const cleanTitleId = titleId?.trim();

  if (userCheck.valid && userCheck.value) {
    const username = userCheck.value;
    const origin = await resolvePublicOrigin();

    const cardParams = new URLSearchParams({ format: "png" });
    if (cleanTitleId) cardParams.set("title", cleanTitleId);
    if (locale !== "tr") cardParams.set("lang", locale);
    const ogImageUrl = `${origin}/api/card/${encodeURIComponent(username)}?${cardParams.toString()}`;

    const pageParams = new URLSearchParams();
    if (cleanTitleId) pageParams.set("title", cleanTitleId);
    if (locale !== "tr") pageParams.set("lang", locale);
    const querySuffix = pageParams.toString() ? `?${pageParams.toString()}` : "";
    const canonicalUrl = `${origin}/u/${encodeURIComponent(username)}${querySuffix}`;

    const pageTitle = dict.meta.userPageTitle(username);
    const pageDesc = dict.meta.userPageDescription(username);

    return {
      title: pageTitle,
      description: pageDesc,
      alternates: {
        canonical: canonicalUrl,
      },
      openGraph: {
        title: pageTitle,
        description: pageDesc,
        url: canonicalUrl,
        siteName: "GitUpskill",
        type: "website",
        images: [
          {
            url: ogImageUrl,
            ...(ogImageUrl.startsWith("https://")
              ? { secureUrl: ogImageUrl }
              : {}),
            type: "image/png",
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

  if (section === "leaderboard") {
    return {
      title: `${dict.header.leaderboard} · GitUpskill`,
      description: dict.meta.siteDescription,
    };
  }

  if (section === "compare") {
    return {
      title: `${dict.header.compare} · GitUpskill`,
      description: dict.meta.siteDescription,
    };
  }

  return {
    title: dict.meta.siteTitle,
    description: dict.meta.siteDescription,
  };
}
