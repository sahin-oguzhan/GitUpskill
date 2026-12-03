"use client";

import { useEffect, useState } from "react";
import {
  Check,
  ChevronDown,
  Code2,
  Copy,
  ExternalLink,
  Link2,
  MessageCircle,
  Share2,
} from "lucide-react";

interface ReadmeEmbedCardProps {
  githubUsername: string;
  demoKey?: string | null;
  selectedTitleId?: string | null;
}

export function ReadmeEmbedCard({
  githubUsername,
  demoKey,
  selectedTitleId,
}: ReadmeEmbedCardProps) {
  const [expanded, setExpanded] = useState(false);
  const [readmeOpen, setReadmeOpen] = useState(false);
  const [embedFormat, setEmbedFormat] = useState<"markdown" | "html">("markdown");
  const [origin, setOrigin] = useState("https://techtree.dev");
  const [copiedKey, setCopiedKey] = useState<"link" | "embed" | null>(null);
  const [announcement, setAnnouncement] = useState("");

  useEffect(() => {
    if (typeof window !== "undefined" && window.location.origin) {
      setOrigin(window.location.origin);
    }
  }, []);

  const demoParam = demoKey ? `&demo=${encodeURIComponent(demoKey)}` : "";
  const titleParam = `&title=${encodeURIComponent(selectedTitleId ?? "none")}`;
  const imageUrl = `${origin}/api/card/${encodeURIComponent(githubUsername)}?format=png${demoParam}${titleParam}`;
  const profileUrl = `${origin}/?user=${encodeURIComponent(githubUsername)}`;

  const shareMessage = `@${githubUsername} TechTree geliştirici yetenek ağacı ve kartıma göz at: ${profileUrl}`;
  const whatsappUrl = `https://wa.me/?text=${encodeURIComponent(shareMessage)}`;
  const linkedinUrl = `https://www.linkedin.com/sharing/share-offsite/?url=${encodeURIComponent(profileUrl)}`;

  const embedSnippet =
    embedFormat === "markdown"
      ? `[![${githubUsername} TechTree Card](${imageUrl})](${profileUrl})`
      : `<a href="${profileUrl}">\n  <img src="${imageUrl}" alt="${githubUsername} TechTree Skill Card" width="600" />\n</a>`;

  const copyText = async (
    text: string,
    key: "link" | "embed",
    successMsg: string
  ) => {
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(key);
      setAnnouncement(successMsg);
      window.setTimeout(() => {
        setCopiedKey((prev) => (prev === key ? null : prev));
      }, 1800);
    } catch {
      setAnnouncement("Kopyalama başarısız oldu; metni manuel seçip kopyalayabilirsiniz.");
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
              Paylaş
            </h2>
            <p className="truncate text-[11px] text-muted-foreground">
              Profil linki, WhatsApp, LinkedIn &amp; GitHub README
            </p>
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
                  "Profil paylaşım linki panoya kopyalandı."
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
                  <span>Link Kopyalandı</span>
                </>
              ) : (
                <>
                  <Link2 className="h-3.5 w-3.5 text-muted-foreground" strokeWidth={1.9} aria-hidden="true" />
                  <span>Profil Linki</span>
                </>
              )}
            </button>

            {/* 2. WhatsApp Share */}
            <a
              href={whatsappUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border border-emerald-300/70 bg-emerald-50/70 px-3 py-2 text-xs font-semibold text-emerald-900 transition-colors hover:bg-emerald-100/80"
            >
              <MessageCircle className="h-3.5 w-3.5 text-emerald-700" strokeWidth={1.9} aria-hidden="true" />
              <span>WhatsApp</span>
            </a>

            {/* 3. LinkedIn Share */}
            <a
              href={linkedinUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="tactile-press focus-ring flex min-h-[42px] items-center justify-center gap-2 rounded-xl border border-blue-300/70 bg-blue-50/75 px-3 py-2 text-xs font-semibold text-blue-900 transition-colors hover:bg-blue-100/80"
            >
              <ExternalLink className="h-3.5 w-3.5 text-blue-700" strokeWidth={1.9} aria-hidden="true" />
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
                  "Profil paylaşım linki panoya kopyalandı."
                )
              }
              aria-label="Profil linkini kopyala"
              className="focus-ring shrink-0 rounded-md px-1.5 py-0.5 text-[11px] font-semibold text-foreground hover:bg-secondary"
            >
              {copiedKey === "link" ? "Kopyalandı" : "Kopyala"}
            </button>
          </div>

          {/* Expandable GitHub README Markdown / HTML Snippet */}
          {readmeOpen && (
            <div className="space-y-2.5 rounded-xl border border-border bg-[#F6F5F0]/75 p-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-[11px] font-semibold text-foreground">
                  GitHub Profil README Kodu
                </span>
                <div
                  role="tablist"
                  aria-label="Embed formatı"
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
                      embedFormat === "markdown"
                        ? "GitHub README Markdown embed kodu panoya kopyalandı."
                        : "GitHub README HTML embed kodu panoya kopyalandı."
                    )
                  }
                  aria-label={copiedKey === "embed" ? "Kopyalandı" : "Embed kodunu kopyala"}
                  className="tactile-press focus-ring absolute right-2 top-2 inline-flex min-h-[30px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2 py-1 text-[11px] font-medium text-foreground hover:bg-secondary"
                >
                  {copiedKey === "embed" ? (
                    <Check className="h-3 w-3 text-emerald-600" strokeWidth={2.2} aria-hidden="true" />
                  ) : (
                    <Copy className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                  )}
                  <span>{copiedKey === "embed" ? "Kopyalandı" : "Kopyala"}</span>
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
