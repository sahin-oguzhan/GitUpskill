"use client";

import { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import {
  CheckCircle2,
  Cpu,
  ExternalLink,
  FolderGit2,
  GitCompareArrows,
  Network,
  X,
} from "lucide-react";
import { getGitHubAvatarUrl } from "@/lib/avatar-fetcher";
import {
  evaluateDeveloperTitles,
  getDefaultDeveloperTitleId,
} from "@/lib/developer-titles";
import { useI18n } from "@/lib/i18n";
import { SkillLogo } from "@/lib/skill-icons";
import type {
  CharacterRankCode,
  SkillCategory,
  GitUpskillSnapshotResponse,
} from "@/lib/gitupskill-types";
import { HolographicCard } from "./HolographicCard";

interface ProfileInspectorDrawerProps {
  snapshot: GitUpskillSnapshotResponse | null;
  initialView?: "card" | "skills";
  onClose: () => void;
  onCompareWithSelf?: (snapshot: GitUpskillSnapshotResponse) => void;
}

const RANK_PILL_STYLE: Record<CharacterRankCode, string> = {
  GRAND_ARCHITECT: "border-purple-300/70 bg-purple-50/80 text-purple-800",
  DIAMOND: "border-blue-400/75 bg-blue-50/90 text-blue-800",
  PLATINUM: "border-[#5EEAD4]/85 bg-[#F0FDFA]/90 text-[#0F766E]",
  GOLD: "border-amber-300/80 bg-amber-50/80 text-amber-800",
  SILVER: "border-slate-300/80 bg-slate-100/80 text-slate-700",
  BRONZE: "border-[#D9A782]/70 bg-[#FBF2EB] text-[#8E4B23]",
};

export function ProfileInspectorDrawer({
  snapshot,
  initialView = "card",
  onClose,
  onCompareWithSelf,
}: ProfileInspectorDrawerProps) {
  const { locale, t, formatNumber } = useI18n();
  const [drawerView, setDrawerView] = useState<"card" | "skills">(initialView);

  useEffect(() => {
    setDrawerView(initialView);
  }, [initialView, snapshot?.canonicalUsername]);

  useEffect(() => {
    if (!snapshot) return;
    if (document.activeElement instanceof HTMLElement) {
      document.activeElement.blur();
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        onClose();
      }
    };
    const prevOverflow = document.body.style.overflow;
    const prevHtmlOverflow = document.documentElement.style.overflow;
    document.body.style.overflow = "hidden";
    document.documentElement.style.overflow = "hidden";
    window.addEventListener("keydown", handleKeyDown);
    return () => {
      document.body.style.overflow = prevOverflow;
      document.documentElement.style.overflow = prevHtmlOverflow;
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [snapshot, onClose]);

  if (!snapshot || typeof document === "undefined") return null;

  const titles = evaluateDeveloperTitles(snapshot);
  const defaultTitleId = getDefaultDeveloperTitleId(snapshot);
  const defaultTitle =
    titles.find((t) => t.id === defaultTitleId && t.unlocked) ?? null;

  const unlockedNodes = snapshot.nodes
    .filter((n) => n.status === "UNLOCKED")
    .sort((a, b) => b.xp - a.xp);

  const groupedByCategory = unlockedNodes.reduce<
    Partial<Record<SkillCategory, typeof unlockedNodes>>
  >((acc, node) => {
    const list = acc[node.category] ?? [];
    list.push(node);
    acc[node.category] = list;
    return acc;
  }, {});

  const categoryOrder: SkillCategory[] = [
    "BACKEND",
    "FRONTEND",
    "DATA_MESSAGING",
    "CONTAINERS_ORCHESTRATION",
    "CLOUD_IAC",
    "CICD_QUALITY",
  ];

  const skillPct =
    snapshot.totalNodesCount > 0
      ? Math.round((snapshot.unlockedNodesCount / snapshot.totalNodesCount) * 100)
      : 0;

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="inspector-drawer-title"
      className="fixed inset-0 z-50 flex justify-end overflow-hidden overscroll-none"
    >
      {/* Translucent Backdrop */}
      <div
        aria-hidden="true"
        onClick={onClose}
        className="drawer-backdrop-enter fixed inset-0 bg-[#16181D]/35 backdrop-blur-[2px]"
      />

      {/* Slide-Over Panel */}
      <aside className="drawer-panel-enter relative z-10 flex h-full max-h-[100dvh] w-full min-w-0 max-w-full flex-col overflow-hidden bg-background shadow-2xl sm:max-w-2xl sm:border-l sm:border-border">
        {/* Sticky Drawer Header */}
        <div className="flex min-w-0 items-center justify-between gap-3 border-b border-border bg-card/95 px-4 py-3.5 backdrop-blur-sm sm:px-5 sm:py-4">
          <div className="flex min-w-0 items-center gap-3">
            {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
            <img
              src={getGitHubAvatarUrl(snapshot.githubUsername, 88)}
              alt=""
              width={40}
              height={40}
              referrerPolicy="no-referrer"
              className="h-10 w-10 shrink-0 rounded-full object-cover ring-1 ring-black/10"
            />
            <div className="min-w-0">
              <div className="flex flex-wrap items-center gap-2">
                <h2
                  id="inspector-drawer-title"
                  className="truncate font-mono text-sm font-bold text-foreground"
                >
                  @{snapshot.githubUsername}
                </h2>
                <span
                  className={`inline-flex items-center rounded-full border px-2 py-0.5 text-[11px] font-medium ${
                    RANK_PILL_STYLE[snapshot.characterRank.code]
                  }`}
                >
                  {locale === "en"
                    ? snapshot.characterRank.titleEn
                    : snapshot.characterRank.titleTr}
                </span>
              </div>
              <p className="mt-0.5 text-xs text-muted-foreground tabular-nums">
                {t.skillTree.levelLabel(snapshot.level)} ·{" "}
                {formatNumber(snapshot.totalXp)} XP ·{" "}
                {t.drawer.unlockedSummary(
                  snapshot.unlockedNodesCount,
                  snapshot.totalNodesCount,
                  skillPct
                )}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1.5">
            <a
              href={`https://github.com/${encodeURIComponent(snapshot.githubUsername)}`}
              target="_blank"
              rel="noopener noreferrer"
              aria-label={`@${snapshot.githubUsername} GitHub`}
              title={t.drawer.viewOnGithub}
              className="tactile-press focus-ring inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground"
            >
              <ExternalLink className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            </a>
            <button
              type="button"
              onClick={onClose}
              aria-label={t.drawer.closeAria}
              className="tactile-press focus-ring inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground"
            >
              <X className="h-4 w-4" strokeWidth={2} aria-hidden="true" />
            </button>
          </div>
        </div>

        {/* Sub-navigation: Card vs Skills */}
        <div className="flex min-w-0 flex-wrap items-center justify-between gap-2 border-b border-border bg-card/60 px-4 py-2.5 sm:px-5">
          <div role="tablist" aria-label={t.tabs.viewsAria} className="inline-flex gap-1">
            <button
              type="button"
              role="tab"
              aria-selected={drawerView === "card"}
              onClick={() => setDrawerView("card")}
              className={`tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-medium ${
                drawerView === "card"
                  ? "bg-[#16181D] text-white"
                  : "text-muted-foreground hover:bg-secondary hover:text-foreground"
              }`}
            >
              <Cpu className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
              <span>{t.drawer.cardView}</span>
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={drawerView === "skills"}
              onClick={() => setDrawerView("skills")}
              className={`tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-medium ${
                drawerView === "skills"
                  ? "bg-[#16181D] text-white"
                  : "text-muted-foreground hover:bg-secondary hover:text-foreground"
              }`}
            >
              <Network className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
              <span>{t.drawer.skillsView} ({unlockedNodes.length})</span>
            </button>
          </div>
        </div>

        {/* Scrollable Drawer Body */}
        <div className="min-w-0 flex-1 overflow-y-auto overflow-x-hidden overscroll-contain p-4 space-y-5 sm:p-5">
          {drawerView === "card" ? (
            <div className="space-y-4">
              <HolographicCard
                snapshot={snapshot}
                selectedTitle={defaultTitle}
                selectedTitleId={defaultTitle?.id ?? null}
                readOnly
              />

              {/* Compact Top Unlocked Skills Strip under Card */}
              {unlockedNodes.length > 0 && (
                <div className="surface-paper rounded-2xl bg-card p-4 space-y-3">
                  <div className="flex items-center justify-between text-xs">
                    <span className="font-display font-semibold text-foreground">
                      {t.card.verifiedSkillsLabel}
                    </span>
                    <button
                      type="button"
                      onClick={() => setDrawerView("skills")}
                      className="focus-ring text-[11px] font-medium text-emerald-700 hover:underline"
                    >
                      {locale === "en"
                        ? `View all (${unlockedNodes.length})`
                        : `Tümünü gör (${unlockedNodes.length})`}
                    </button>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {unlockedNodes.slice(0, 10).map((node) => (
                      <span
                        key={node.id}
                        className="inline-flex items-center gap-1.5 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs text-foreground"
                      >
                        <span className="inline-flex h-4 w-4 items-center justify-center">
                          <SkillLogo skillId={node.id} size={14} />
                        </span>
                        <span className="font-medium">{node.name}</span>
                        <span className="font-mono text-[10px] text-muted-foreground tabular-nums">
                          {node.xp} XP
                        </span>
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="space-y-4">
              {unlockedNodes.length === 0 ? (
                <div className="surface-paper rounded-2xl bg-card p-8 text-center text-xs text-muted-foreground">
                  {t.drawer.noUnlockedSkills}
                </div>
              ) : (
                categoryOrder.map((cat) => {
                  const items = groupedByCategory[cat];
                  if (!items || items.length === 0) return null;
                  return (
                    <div
                      key={cat}
                      className="surface-paper min-w-0 overflow-hidden rounded-2xl bg-card p-3.5 space-y-3 sm:p-4"
                    >
                      <div className="flex items-center justify-between gap-2">
                        <h3 className="font-display text-xs font-bold uppercase tracking-wider text-muted-foreground">
                          {t.categories[cat]}
                        </h3>
                        <span className="font-mono text-[11px] text-muted-foreground tabular-nums">
                          {items.length}
                        </span>
                      </div>
                      <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                        {items.map((node) => {
                          const pct =
                            node.maxXp > 0
                              ? Math.min(100, Math.round((node.xp / node.maxXp) * 100))
                              : 100;
                          return (
                            <div
                              key={node.id}
                              className="min-w-0 overflow-hidden rounded-xl border border-border bg-[#F6F5F0] p-3 space-y-2"
                            >
                              <div className="flex items-center justify-between gap-2">
                                <div className="flex min-w-0 items-center gap-2">
                                  <span className="inline-flex h-5 w-5 shrink-0 items-center justify-center">
                                    <SkillLogo skillId={node.id} size={16} />
                                  </span>
                                  <span className="truncate text-xs font-semibold text-foreground">
                                    {node.name}
                                  </span>
                                </div>
                                <CheckCircle2
                                  className="h-3.5 w-3.5 shrink-0 text-emerald-600"
                                  strokeWidth={2}
                                  aria-hidden="true"
                                />
                              </div>
                              <div className="space-y-1">
                                <div className="flex items-center justify-between text-[11px] text-muted-foreground tabular-nums">
                                  <span>{t.skillTree.masteryLabel} {node.masteryLevel}/5</span>
                                  <span className="font-mono font-medium text-foreground">
                                    {node.xp}/{node.maxXp} XP
                                  </span>
                                </div>
                                <div className="h-1.5 w-full overflow-hidden rounded-full bg-secondary">
                                  <div
                                    className="h-full rounded-full bg-emerald-600/80"
                                    style={{ width: `${pct}%` }}
                                  />
                                </div>
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  );
                })
              )}

              {/* Scanned Repositories List */}
              {snapshot.scannedRepositories.length > 0 && (
                <div className="surface-paper rounded-2xl bg-card p-4 space-y-2.5">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-foreground">
                    <FolderGit2 className="h-3.5 w-3.5 text-muted-foreground" strokeWidth={1.75} aria-hidden="true" />
                    <span>{t.drawer.reposScanned(snapshot.scannedRepositories.length)}</span>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {snapshot.scannedRepositories.map((repo) => (
                      <span
                        key={repo}
                        className="rounded-md border border-border bg-[#F6F5F0] px-2 py-0.5 font-mono text-[11px] text-muted-foreground"
                      >
                        {repo}
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}
        </div>

        {/* Footer 1-click Compare with Self + Close */}
        <div className="flex min-w-0 flex-wrap items-center justify-end gap-2 border-t border-border bg-card/90 px-4 py-3 text-xs text-muted-foreground sm:px-5">
          <div className="flex flex-wrap items-center justify-end gap-2">
            {onCompareWithSelf && (
              <button
                type="button"
                onClick={() => onCompareWithSelf(snapshot)}
                className="tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1.5 rounded-lg border border-emerald-600/35 bg-emerald-50/80 px-3 py-1 text-xs font-semibold text-emerald-900 hover:bg-emerald-100/80"
              >
                <GitCompareArrows className="h-3.5 w-3.5 text-emerald-700" strokeWidth={1.9} aria-hidden="true" />
                <span>{t.drawer.compareWithSelf}</span>
              </button>
            )}
            <button
              type="button"
              onClick={onClose}
              className="tactile-press focus-ring inline-flex min-h-[32px] items-center rounded-lg bg-[#16181D] px-3.5 py-1 text-xs font-semibold text-white hover:bg-[#2A2E37]"
            >
              {t.card.closeFullView}
            </button>
          </div>
        </div>
      </aside>
    </div>,
    document.body
  );
}
