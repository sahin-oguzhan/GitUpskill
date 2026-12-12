"use client";

import { useEffect, useState } from "react";
import {
  Check,
  ChevronDown,
  Code2,
  Copy,
  Info,
  Link2,
  Share2,
} from "lucide-react";
import { trackEvent } from "@/lib/analytics";
import { useI18n } from "@/lib/i18n";

interface ReadmeEmbedCardProps {
  githubUsername: string;
  selectedTitleId?: string | null;
}

function WhatsAppBrandIcon({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 32 32"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <path
        d="M16.03 3C8.85 3 3.02 8.83 3.02 16.01c0 2.55.74 4.94 2.01 6.95L3.35 29l6.24-1.64a12.95 12.95 0 0 0 6.44 1.66c7.18 0 13.01-5.83 13.01-13.01C29.04 8.83 23.21 3 16.03 3Z"
        fill="#25D366"
      />
      <path
        fillRule="evenodd"
        clipRule="evenodd"
        d="M16.03 5.4c-5.85 0-10.61 4.76-10.61 10.61 0 2.15.65 4.16 1.76 5.83l.28.43-.96 3.51 3.6-.94.41.24a10.56 10.56 0 0 0 5.52 1.54c5.85 0 10.61-4.76 10.61-10.61 0-5.85-4.76-10.61-10.61-10.61Zm6.18 15.05c-.26.73-1.52 1.4-2.1 1.48-.54.08-1.23.11-1.99-.13-.46-.15-1.05-.34-1.8-.67-3.17-1.37-5.24-4.56-5.4-4.77-.16-.21-1.29-1.72-1.29-3.28 0-1.56.82-2.33 1.11-2.65.29-.32.63-.4.84-.4h.61c.19 0 .46-.07.72.55.26.64.91 2.22.99 2.38.08.16.13.35.02.56-.1.21-.16.34-.32.53-.16.19-.34.42-.48.56-.16.16-.33.34-.14.66.19.32.84 1.39 1.81 2.25 1.25 1.11 2.3 1.46 2.62 1.62.32.16.5.13.69-.08.19-.21.81-.94 1.03-1.26.22-.32.43-.27.72-.16.29.11 1.87.88 2.19 1.04.32.16.53.24.61.37.08.13.08.77-.18 1.5Z"
        fill="#FFFFFF"
      />
    </svg>
  );
}

function LinkedInBrandIcon({ className }: { className?: string }) {
  return (
    <svg
      viewBox="0 0 24 24"
      fill="none"
      aria-hidden="true"
      className={className}
    >
      <path
        d="M20.45 2H3.55A1.55 1.55 0 0 0 2 3.55v16.9A1.55 1.55 0 0 0 3.55 22h16.9A1.55 1.55 0 0 0 22 20.45V3.55A1.55 1.55 0 0 0 20.45 2Z"
        fill="#0A66C2"
      />
      <path
        d="M7.94 19H5.06V9.75h2.88V19ZM6.5 8.49a1.67 1.67 0 1 1 0-3.34 1.67 1.67 0 0 1 0 3.34ZM19 19h-2.88v-4.5c0-1.07-.02-2.45-1.49-2.45-1.5 0-1.73 1.17-1.73 2.38V19h-2.88V9.75h2.76v1.26h.04c.38-.73 1.32-1.5 2.72-1.5 2.91 0 3.45 1.92 3.45 4.41V19Z"
        fill="#FFFFFF"
      />
    </svg>
  );
}

export function ReadmeEmbedCard({
  githubUsername,
  selectedTitleId,
}: ReadmeEmbedCardProps) {
  const { locale, t } = useI18n();
  const [expanded, setExpanded] = useState(false);
  const [readmeOpen, setReadmeOpen] = useState(false);
  const [embedFormat, setEmbedFormat] = useState<"markdown" | "html">("markdown");
  const [origin, setOrigin] = useState("https://gitupskill.dev");
  const [copiedKey, setCopiedKey] = useState<"link" | "embed" | null>(null);
  const [announcement, setAnnouncement] = useState("");

  useEffect(() => {
    if (typeof window !== "undefined" && window.location.origin) {
      setOrigin(window.location.origin);
    }
  }, []);

  const cardTitleParam = `&title=${encodeURIComponent(selectedTitleId ?? "none")}`;

  const profileParams = new URLSearchParams();
  if (selectedTitleId) {
    profileParams.set("title", selectedTitleId);
  }
  if (locale === "en") {
    profileParams.set("lang", "en");
  }
  const profileQuery = profileParams.toString();
  const cardLangParam = locale === "en" ? "&lang=en" : "";
  const imageUrl = `${origin}/api/card/${encodeURIComponent(githubUsername)}?format=png${cardTitleParam}${cardLangParam}`;
  const profileUrl = `${origin}/u/${encodeURIComponent(githubUsername)}${profileQuery ? `?${profileQuery}` : ""}`;

  const shareMessage = t.shareHub.shareMessage(githubUsername, profileUrl);
  const whatsappUrl = `https://wa.me/?text=${encodeURIComponent(shareMessage)}`;
  const linkedinUrl = `https://www.linkedin.com/feed/?shareActive=true&text=${encodeURIComponent(shareMessage)}`;

  const isLocalOrigin =
    origin.includes("localhost") ||
    origin.includes("127.0.0.1") ||
    origin.startsWith("http://192.168.");

  const embedSnippet =
    embedFormat === "markdown"
      ? `[![${githubUsername} GitUpskill Card](${imageUrl})](${profileUrl})`
      : `<a href="${profileUrl}">\n  <img src="${imageUrl}" alt="${githubUsername} GitUpskill Skill Card" width="600" />\n</a>`;

  const copyText = async (
    text: string,
    key: "link" | "embed",
    successMsg: string
  ) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(key);
      setAnnouncement(successMsg);
      trackEvent("share_clicked", {
        channel: key === "link" ? "copy_link" : "copy_embed",
        ...(key === "embed" ? { embed_format: embedFormat } : {}),
      });
      window.setTimeout(() => {
        setCopiedKey((prev) => (prev === key ? null : prev));
      }, 1800);
    } catch {
      setAnnouncement(t.shareHub.copyFailedAnnouncement);
    }
  };

  return (
    <section
      aria-labelledby="share-hub-heading"
      className="surface-paper rounded-2xl bg-card p-5"
    >
      {/* Collapsed-by-default "Paylaş" Trigger Header */}
      <button
        type="button"
        aria-expanded={expanded}
        aria-controls="share-hub-options"
        onClick={() => setExpanded((prev) => !prev)}
        className="focus-ring flex w-full items-center justify-between gap-3 rounded-xl text-left"
      >
        <div className="flex min-w-0 items-center gap-2.5">
          <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border border-border bg-[#F6F5F0] text-emerald-700">
            <Share2 className="h-4 w-4" strokeWidth={1.85} aria-hidden="true" />
          </span>
          <div className="min-w-0">
            <h2
              id="share-hub-heading"
              className="font-display text-sm font-semibold tracking-tight text-foreground"
            >
              {t.shareHub.heading}
            </h2>
          </div>
        </div>

        <span className="inline-flex h-7 w-7 shrink-0 items-center justify-center rounded-lg border border-border bg-[#F6F5F0] text-muted-foreground">
          <ChevronDown
            className={`h-4 w-4 transition-transform duration-200 ${
              expanded ? "rotate-180" : ""
            }`}
            strokeWidth={2}
            aria-hidden="true"
          />
        </span>
      </button>

      {/* Expandable Share Options */}
      {expanded && (
        <div id="share-hub-options" className="mt-4 space-y-3 border-t border-border pt-4">
          {/* Quick 2x2 Share Actions */}
          <div className="grid grid-cols-2 gap-2">
            {/* 1. Direct Profile Link Copy */}
            <button
              type="button"
              onClick={() =>
                copyText(
                  profileUrl,
                  "link",
                  t.shareHub.copiedLinkAnnouncement
                )
              }
              className={`tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border px-3 py-2 text-xs font-semibold transition-colors ${
                copiedKey === "link"
                  ? "border-emerald-500/60 bg-emerald-50 text-emerald-800"
                  : "border-border bg-[#F6F5F0] text-foreground hover:bg-secondary"
              }`}
            >
              {copiedKey === "link" ? (
                <>
                  <Check className="h-3.5 w-3.5 text-emerald-600" strokeWidth={2.2} aria-hidden="true" />
                  <span>{t.shareHub.copied}</span>
                </>
              ) : (
                <>
                  <Link2 className="h-3.5 w-3.5 text-muted-foreground" strokeWidth={1.9} aria-hidden="true" />
                  <span>{t.shareHub.profileLinkLabel}</span>
                </>
              )}
            </button>

            {/* 2. WhatsApp Share with Brand Logo */}
            <a
              href={whatsappUrl}
              target="_blank"
              rel="noopener noreferrer"
              onClick={() => trackEvent("share_clicked", { channel: "whatsapp" })}
              className="tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border border-emerald-300/70 bg-emerald-50/70 px-3 py-2 text-xs font-semibold text-emerald-950 transition-colors hover:bg-emerald-100/80"
            >
              <WhatsAppBrandIcon className="h-5 w-5 shrink-0" />
              <span>WhatsApp</span>
            </a>

            {/* 3. LinkedIn Share with Brand Logo + Pre-filled Post Text & Link */}
            <a
              href={linkedinUrl}
              target="_blank"
              rel="noopener noreferrer"
              onClick={() => trackEvent("share_clicked", { channel: "linkedin" })}
              className="tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border border-blue-300/70 bg-blue-50/75 px-3 py-2 text-xs font-semibold text-blue-950 transition-colors hover:bg-blue-100/80"
            >
              <LinkedInBrandIcon className="h-5 w-5 shrink-0" />
              <span>LinkedIn</span>
            </a>

            {/* 4. GitHub README Embed Toggle */}
            <button
              type="button"
              aria-expanded={readmeOpen}
              onClick={() => setReadmeOpen((prev) => !prev)}
              className={`tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border px-3 py-2 text-xs font-semibold transition-colors ${
                readmeOpen
                  ? "border-[#16181D] bg-[#16181D] text-white"
                  : "border-border bg-[#F6F5F0] text-foreground hover:bg-secondary"
              }`}
            >
              <Code2
                className={`h-3.5 w-3.5 ${
                  readmeOpen ? "text-white" : "text-muted-foreground"
                }`}
                strokeWidth={1.9}
                aria-hidden="true"
              />
              <span>GitHub README</span>
            </button>
          </div>

          {/* Direct Profile URL Preview */}
          <div className="flex items-center justify-between gap-2 rounded-xl border border-border bg-[#F6F5F0] px-3 py-2">
            <span className="truncate font-mono text-[11px] text-muted-foreground">
              {profileUrl}
            </span>
            <button
              type="button"
              onClick={() =>
                copyText(
                  profileUrl,
                  "link",
                  t.shareHub.copiedLinkAnnouncement
                )
              }
              aria-label={t.shareHub.copyLink}
              className="focus-ring shrink-0 rounded-md px-1.5 py-0.5 text-[11px] font-semibold text-foreground hover:bg-secondary"
            >
              {copiedKey === "link" ? t.shareHub.copied : t.shareHub.copyLink}
            </button>
          </div>

          {/* Honest Localhost OG Crawler Note */}
          {isLocalOrigin && (
            <p className="flex items-start gap-1.5 text-[11px] leading-relaxed text-muted-foreground">
              <Info className="mt-0.5 h-3.5 w-3.5 shrink-0 text-muted-foreground" strokeWidth={1.8} aria-hidden="true" />
              <span>{t.shareHub.localOriginNotice}</span>
            </p>
          )}

          {/* Expandable GitHub README Markdown / HTML Snippet */}
          {readmeOpen && (
            <div className="space-y-2.5 rounded-xl border border-border bg-[#F6F5F0]/75 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-[11px] font-semibold text-foreground">
                  {t.shareHub.readmeToggle}
                </span>
                <div
                  role="tablist"
                  aria-label={t.shareHub.formatLabel}
                  className="flex items-center gap-1 rounded-lg border border-border bg-card p-0.5"
                >
                  <button
                    type="button"
                    role="tab"
                    aria-selected={embedFormat === "markdown"}
                    onClick={() => setEmbedFormat("markdown")}
                    className={`tactile-press focus-ring min-h-[26px] rounded-md px-2 text-[11px] font-medium ${
                      embedFormat === "markdown"
                        ? "bg-[#16181D] text-white"
                        : "text-muted-foreground hover:text-foreground"
                    }`}
                  >
                    Markdown
                  </button>
                  <button
                    type="button"
                    role="tab"
                    aria-selected={embedFormat === "html"}
                    onClick={() => setEmbedFormat("html")}
                    className={`tactile-press focus-ring min-h-[26px] rounded-md px-2 text-[11px] font-medium ${
                      embedFormat === "html"
                        ? "bg-[#16181D] text-white"
                        : "text-muted-foreground hover:text-foreground"
                    }`}
                  >
                    HTML
                  </button>
                </div>
              </div>

              <div className="relative rounded-lg border border-border bg-card p-3 pr-24">
                <pre className="overflow-x-auto font-mono text-[11px] leading-relaxed text-[#1E232B]">
                  <code>{embedSnippet}</code>
                </pre>

                <button
                  type="button"
                  onClick={() =>
                    copyText(
                      embedSnippet,
                      "embed",
                      t.shareHub.copiedEmbedAnnouncement
                    )
                  }
                  aria-label={copiedKey === "embed" ? t.shareHub.copied : t.shareHub.copyEmbed}
                  className="tactile-press focus-ring absolute right-2 top-2 inline-flex min-h-[30px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2 py-1 text-[11px] font-medium text-foreground hover:bg-secondary"
                >
                  {copiedKey === "embed" ? (
                    <Check className="h-3 w-3 text-emerald-600" strokeWidth={2.2} aria-hidden="true" />
                  ) : (
                    <Copy className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                  )}
                  <span>{copiedKey === "embed" ? t.shareHub.copied : t.shareHub.copyEmbed}</span>
                </button>
              </div>
            </div>
          )}
        </div>
      )}

      <div role="status" aria-live="polite" className="sr-only">
        {announcement}
      </div>
    </section>
  );
}
