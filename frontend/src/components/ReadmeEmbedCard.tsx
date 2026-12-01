"use client";

import { useEffect, useState } from "react";
import { Check, Code2, Copy } from "lucide-react";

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
  const [tab, setTab] = useState<"markdown" | "html">("markdown");
  const [origin, setOrigin] = useState("https://techtree.dev");
  const [copied, setCopied] = useState(false);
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

  const snippet =
    tab === "markdown"
      ? `[![${githubUsername} TechTree Card](${imageUrl})](${profileUrl})`
      : `<a href="${profileUrl}">\n  <img src="${imageUrl}" alt="${githubUsername} TechTree Skill Card" width="600" />\n</a>`;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(snippet);
      setCopied(true);
      setAnnouncement(
        tab === "markdown"
          ? "GitHub README Markdown embed kodu panoya kopyalandı."
          : "GitHub README HTML embed kodu panoya kopyalandı."
      );
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setAnnouncement("Kopyalama başarısız oldu; kodu manuel seçip kopyalayabilirsiniz.");
    }
  };

  return (
    <section
      aria-labelledby="readme-embed-heading"
      className="surface-paper rounded-2xl bg-white p-5 space-y-3.5"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Code2 className="h-4 w-4 text-emerald-600" strokeWidth={1.75} aria-hidden="true" />
          <h2
            id="readme-embed-heading"
            className="font-display text-sm font-semibold tracking-tight text-foreground"
          >
            GitHub README Embed Kodu
          </h2>
        </div>

        <div
          role="tablist"
          aria-label="Embed formatı"
          className="flex items-center gap-1 rounded-lg border border-border bg-[#FAFAF7] p-1"
        >
          <button
            type="button"
            role="tab"
            aria-selected={tab === "markdown"}
            onClick={() => setTab("markdown")}
            className={`tactile-press focus-ring min-h-[30px] rounded-md px-2.5 text-xs font-medium ${
              tab === "markdown"
                ? "bg-[#16181D] text-white"
                : "text-muted-foreground hover:text-foreground"
            }`}
          >
            Markdown
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={tab === "html"}
            onClick={() => setTab("html")}
            className={`tactile-press focus-ring min-h-[30px] rounded-md px-2.5 text-xs font-medium ${
              tab === "html"
                ? "bg-[#16181D] text-white"
                : "text-muted-foreground hover:text-foreground"
            }`}
          >
            HTML
          </button>
        </div>
      </div>

      <p className="text-xs text-muted-foreground">
        Sunucu tarafında 1200px PNG olarak üretilen kartı doğrudan GitHub profil README dosyanıza ekleyin.
      </p>

      <div className="relative rounded-xl border border-border bg-[#F6F6F2] p-3.5 pr-28">
        <pre className="overflow-x-auto font-mono text-xs leading-relaxed text-[#1E232B]">
          <code>{snippet}</code>
        </pre>

        <button
          type="button"
          onClick={handleCopy}
          aria-label={copied ? "Kopyalandı" : "Embed kodunu kopyala"}
          className="tactile-press focus-ring absolute right-2 top-2 inline-flex min-h-[34px] items-center gap-1.5 rounded-lg border border-border bg-white px-2.5 py-1 text-xs font-medium text-foreground shadow-sm hover:bg-secondary"
        >
          <span className="relative h-3.5 w-3.5" aria-hidden="true">
            <Copy
              strokeWidth={1.75}
              style={{
                transitionProperty: "opacity, transform",
                transitionDuration: "300ms",
                transitionTimingFunction: "var(--ease-icon)",
              }}
              className={`absolute inset-0 h-3.5 w-3.5 ${
                copied ? "scale-50 opacity-0" : "scale-100 opacity-100"
              }`}
            />
            <Check
              strokeWidth={1.75}
              style={{
                transitionProperty: "opacity, transform",
                transitionDuration: "300ms",
                transitionTimingFunction: "var(--ease-icon)",
              }}
              className={`absolute inset-0 h-3.5 w-3.5 text-emerald-600 ${
                copied ? "scale-100 opacity-100" : "scale-50 opacity-0"
              }`}
            />
          </span>
          <span>{copied ? "Kopyalandı" : "Kopyala"}</span>
        </button>
      </div>

      <div role="status" aria-live="polite" className="sr-only">
        {announcement}
      </div>
    </section>
  );
}
