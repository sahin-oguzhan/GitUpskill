"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { useSearchParams } from "next/navigation";
import {
  Activity,
  AlertCircle,
  ArrowUpRight,
  Cpu,
  GitBranch,
  GitCompareArrows,
  Loader2,
  Network,
  Search,
  Star,
  Swords,
  TrendingUp,
  Trophy,
  UserCheck,
  X,
} from "lucide-react";
import {
  ApiClientError,
  fetchAuthStatus,
  fetchPublicLeaderboard,
  fetchPublicGitUpskill,
  fetchUserActivity,
  getApiBaseUrl,
  runPublicScan,
  type AuthStatusResponse,
} from "@/lib/api-client";
import { getGitHubAvatarUrl } from "@/lib/avatar-fetcher";
import { trackEvent } from "@/lib/analytics";
import {
  computeScanDelta,
  type ScanDeltaSummary,
} from "@/lib/compare-and-delta";
import {
  evaluateDeveloperTitles,
  getDefaultDeveloperTitleId,
} from "@/lib/developer-titles";
import { validateGitHubUsername } from "@/lib/github-username";
import { useI18n } from "@/lib/i18n";
import { ScanProgressSteps } from "@/components/ScanProgressSteps";
import { SkillLogo } from "@/lib/skill-icons";
import type {
  ActivityEntry,
  CharacterRankCode,
  GitUpskillSnapshotResponse,
  LeaderboardEntry,
} from "@/lib/gitupskill-types";
import { BossQuestsPanel } from "./BossQuestsPanel";
import { CardTitlePicker } from "./CardTitlePicker";
import { ComparePanel } from "./ComparePanel";
import { HolographicCard } from "./HolographicCard";
import { LeaderboardPanel } from "./LeaderboardPanel";
import { ProfileInspectorDrawer } from "./ProfileInspectorDrawer";
import { ReadmeEmbedCard } from "./ReadmeEmbedCard";
import { SkillTreeMap } from "./SkillTreeMap";

export type WorkspaceTab = "tree" | "quests" | "card" | "leaderboard" | "compare";

interface GitUpskillWorkspaceProps {
  initialUsername?: string;
  initialTab?: WorkspaceTab;
}

function buildWorkspaceUrl(
  tab: WorkspaceTab,
  username: string | null | undefined,
  titleId?: string | null
): string {
  if (tab === "leaderboard") {
    return "/leaderboard";
  }
  if (tab === "compare") {
    return "/compare";
  }
  const cleanUser = username?.trim();
  if (!cleanUser) {
    return "/";
  }
  const params = new URLSearchParams();
  if (tab === "quests" || tab === "card") {
    params.set("tab", tab);
  }
  if (tab === "card" && titleId) {
    params.set("title", titleId);
  }
  const query = params.toString();
  return `/u/${encodeURIComponent(cleanUser)}${query ? `?${query}` : ""}`;
}

function syncBrowserUrl(nextUrl: string, replace = false): void {
  if (typeof window === "undefined") return;
  const current = `${window.location.pathname}${window.location.search}`;
  if (current === nextUrl) return;
  if (replace) {
    window.history.replaceState(null, "", nextUrl);
  } else {
    window.history.pushState(null, "", nextUrl);
  }
}

const RANK_CTA_STYLE: Record<
  CharacterRankCode,
  {
    iconColor: string;
    headerPillBorder: string;
    headerTierText: string;
  }
> = {
  BRONZE: {
    iconColor: "text-[#9A562B]",
    headerPillBorder: "border-[#CD8A5C]/50 hover:border-[#B87A4E]",
    headerTierText: "text-[#9A562B]",
  },
  SILVER: {
    iconColor: "text-slate-600",
    headerPillBorder: "border-slate-400/60 hover:border-slate-500",
    headerTierText: "text-slate-700",
  },
  GOLD: {
    iconColor: "text-amber-600",
    headerPillBorder: "border-amber-400/70 hover:border-amber-500",
    headerTierText: "text-amber-700",
  },
  PLATINUM: {
    iconColor: "text-[#0891B2]",
    headerPillBorder: "border-[#67E8F9]/80 hover:border-[#06B6D4]",
    headerTierText: "text-[#0E7490]",
  },
  DIAMOND: {
    iconColor: "text-blue-600",
    headerPillBorder: "border-blue-400/70 hover:border-blue-600",
    headerTierText: "text-blue-700",
  },
  GRAND_ARCHITECT: {
    iconColor: "text-purple-600",
    headerPillBorder: "border-purple-400/70 hover:border-purple-600",
    headerTierText: "text-purple-800",
  },
};

export function GitUpskillWorkspace({
  initialUsername,
  initialTab,
}: GitUpskillWorkspaceProps = {}) {
  const { locale, setLocale, t, formatNumber, formatDate } = useI18n();
  const searchParams = useSearchParams();
  const initialQueryUser = initialUsername?.trim() || searchParams.get("user") || "";

  // User's own protected home profile state (never overwritten when inspecting Leaderboard profiles)
  const [usernameInput, setUsernameInput] = useState(initialQueryUser);
  const [inputError, setInputError] = useState<string | null>(null);
  const [scanError, setScanError] = useState<string | null>(null);
  const [isScanning, setIsScanning] = useState(false);

  const [activeTab, setActiveTab] = useState<WorkspaceTab>(initialTab ?? "tree");
  const [homeSnapshot, setHomeSnapshot] =
    useState<GitUpskillSnapshotResponse | null>(null);
  const [homeActivities, setHomeActivities] = useState<ActivityEntry[]>([]);
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null);
  const [selectedTitleId, setSelectedTitleId] = useState<string | null>(null);
  const [titleManuallyCleared, setTitleManuallyCleared] = useState(false);

  // Slide-over Profile Inspector Drawer state (Option A)
  const [inspectedProfile, setInspectedProfile] =
    useState<GitUpskillSnapshotResponse | null>(null);
  const [drawerInitialView, setDrawerInitialView] = useState<"card" | "skills">(
    "card"
  );

  // Two-developer Compare state & Scan Delta state
  const [compareRightSnapshot, setCompareRightSnapshot] =
    useState<GitUpskillSnapshotResponse | null>(null);
  const [scanDelta, setScanDelta] = useState<ScanDeltaSummary | null>(null);
  const previousSnapshotsRef = useRef<Map<string, GitUpskillSnapshotResponse>>(
    new Map()
  );

  const [authStatus, setAuthStatus] = useState<AuthStatusResponse | null>(null);
  const [liveStatusMessage, setLiveStatusMessage] = useState("");
  const [leaderboardTotalCount, setLeaderboardTotalCount] = useState<
    number | null
  >(null);
  const [suggestedDevelopers, setSuggestedDevelopers] = useState<
    LeaderboardEntry[]
  >([]);
  const [leaderboardRefreshKey, setLeaderboardRefreshKey] = useState(0);

  const inputRef = useRef<HTMLInputElement>(null);
  const stageRef = useRef<HTMLDivElement>(null);
  const activeTabStartedAtRef = useRef<number>(0);
  const previousTabRef = useRef<WorkspaceTab>(activeTab);
  const initialUserLoadedRef = useRef<string | null>(null);

  useEffect(() => {
    const sectionMap: Record<WorkspaceTab, string> = {
      tree: "skill_tree",
      quests: "boss_quests",
      card: "developer_card",
      compare: "compare",
      leaderboard: "leaderboard",
    };

    const now = Date.now();
    if (activeTabStartedAtRef.current === 0) {
      activeTabStartedAtRef.current = now;
    }

    const prevTab = previousTabRef.current;
    if (prevTab !== activeTab) {
      const durationMs = now - activeTabStartedAtRef.current;
      if (durationMs >= 200) {
        trackEvent("section_time_spent", {
          tab: prevTab,
          section: sectionMap[prevTab],
          duration_ms: durationMs,
        });
      }
      previousTabRef.current = activeTab;
      activeTabStartedAtRef.current = now;
    }

    trackEvent("tab_viewed", {
      tab: activeTab,
      section: sectionMap[activeTab],
    });
  }, [activeTab]);

  useEffect(() => {
    const sectionMap: Record<WorkspaceTab, string> = {
      tree: "skill_tree",
      quests: "boss_quests",
      card: "developer_card",
      compare: "compare",
      leaderboard: "leaderboard",
    };
    const flushSectionTime = () => {
      if (activeTabStartedAtRef.current === 0) return;
      const durationMs = Date.now() - activeTabStartedAtRef.current;
      if (durationMs >= 200) {
        trackEvent("section_time_spent", {
          tab: previousTabRef.current,
          section: sectionMap[previousTabRef.current],
          duration_ms: durationMs,
        });
        activeTabStartedAtRef.current = Date.now();
      }
    };
    const onVisibilityChange = () => {
      if (document.visibilityState === "hidden") {
        flushSectionTime();
      } else {
        activeTabStartedAtRef.current = Date.now();
      }
    };
    document.addEventListener("visibilitychange", onVisibilityChange);
    return () => {
      document.removeEventListener("visibilitychange", onVisibilityChange);
      flushSectionTime();
    };
  }, []);

  useEffect(() => {
    let active = true;
    fetchAuthStatus().then((status) => {
      if (active && status) {
        setAuthStatus(status);
      }
    });
    fetchPublicLeaderboard({ page: 0, size: 3 })
      .then((lb) => {
        if (active) {
          setLeaderboardTotalCount(lb.totalCount);
          setSuggestedDevelopers(lb.entries.slice(0, 3));
        }
      })
      .catch(() => {
        // Silent background prefetch — Leaderboard handles full error states.
      });
    return () => {
      active = false;
    };
  }, []);

  const applyLoadedSnapshot = useCallback(
    (
      result: GitUpskillSnapshotResponse,
      activities: ActivityEntry[],
      options?: { syncUrl?: boolean; replaceUrl?: boolean }
    ) => {
      setInspectedProfile(null);
      setHomeSnapshot(result);
      setHomeActivities(activities);
      const firstUnlocked = result.nodes.find((n) => n.status === "UNLOCKED");
      setSelectedNodeId(firstUnlocked?.id ?? result.nodes[0]?.id ?? null);
      const resolvedTitleId = !titleManuallyCleared
        ? getDefaultDeveloperTitleId(result)
        : selectedTitleId;
      if (!titleManuallyCleared) {
        setSelectedTitleId(resolvedTitleId);
      }
      const nextTab: WorkspaceTab =
        activeTab === "leaderboard" || activeTab === "compare" ? "tree" : activeTab;
      if (nextTab !== activeTab) {
        setActiveTab(nextTab);
      }
      if (options?.syncUrl !== false) {
        syncBrowserUrl(
          buildWorkspaceUrl(nextTab, result.githubUsername, resolvedTitleId),
          options?.replaceUrl ?? false
        );
      }
    },
    [activeTab, selectedTitleId, titleManuallyCleared]
  );

  const handleLoadExistingProfile = useCallback(
    async (
      username: string,
      options?: { syncUrl?: boolean; replaceUrl?: boolean }
    ) => {
      setScanError(null);
      setInputError(null);
      setUsernameInput(username);
      setIsScanning(true);
      setLiveStatusMessage(t.hero.scanningStatus(username));

      try {
        let result: GitUpskillSnapshotResponse;
        try {
          result = await fetchPublicGitUpskill(username);
        } catch (err) {
          if (err instanceof ApiClientError && err.status === 404) {
            result = await runPublicScan(username);
          } else {
            throw err;
          }
        }
        previousSnapshotsRef.current.set(result.canonicalUsername, result);
        const feed = await fetchUserActivity(result.githubUsername);
        applyLoadedSnapshot(result, feed?.entries ?? [], options);
        setLiveStatusMessage(
          t.hero.scannedStatus(
            result.githubUsername,
            result.unlockedNodesCount,
            result.level,
            locale === "en"
              ? result.characterRank.titleEn
              : result.characterRank.titleTr
          )
        );
      } catch (err) {
        if (err instanceof ApiClientError) {
          const retryHint = err.retryAfterSeconds
            ? t.hero.retryAfter(err.retryAfterSeconds)
            : "";
          setScanError(`${err.title}: ${err.message}${retryHint}`);
        } else {
          setScanError(t.hero.unexpectedError);
        }
      } finally {
        setIsScanning(false);
      }
    },
    [applyLoadedSnapshot, locale, t.hero]
  );

  useEffect(() => {
    const queryUser =
      initialUsername?.trim() || searchParams.get("user")?.trim() || "";
    if (!queryUser) return;
    const check = validateGitHubUsername(queryUser, locale);
    if (!check.valid || !check.value) return;
    const canonical = check.canonical ?? check.value.toLowerCase();
    if (initialUserLoadedRef.current === canonical) return;
    initialUserLoadedRef.current = canonical;
    handleLoadExistingProfile(check.value, { syncUrl: true, replaceUrl: true });
  }, [handleLoadExistingProfile, initialUsername, locale, searchParams]);

  const navigateToTab = useCallback(
    (nextTab: WorkspaceTab) => {
      setActiveTab(nextTab);
      syncBrowserUrl(
        buildWorkspaceUrl(nextTab, homeSnapshot?.githubUsername, selectedTitleId)
      );
    },
    [homeSnapshot?.githubUsername, selectedTitleId]
  );

  useEffect(() => {
    const onPopState = () => {
      setInspectedProfile(null);
      const path = window.location.pathname;
      const params = new URLSearchParams(window.location.search);

      if (path === "/leaderboard") {
        setActiveTab("leaderboard");
        return;
      }
      if (path === "/compare") {
        setActiveTab("compare");
        return;
      }
      const userMatch = path.match(/^\/u\/([^/]+)\/?$/);
      if (userMatch) {
        const rawUser = decodeURIComponent(userMatch[1]);
        const tabParam = params.get("tab");
        const nextTab: WorkspaceTab =
          tabParam === "quests" || tabParam === "card" ? tabParam : "tree";
        setActiveTab(nextTab);
        if (
          homeSnapshot &&
          rawUser.toLowerCase() !== homeSnapshot.canonicalUsername
        ) {
          handleLoadExistingProfile(rawUser, { syncUrl: false });
        }
        return;
      }
      setActiveTab("tree");
    };

    window.addEventListener("popstate", onPopState);
    return () => window.removeEventListener("popstate", onPopState);
  }, [handleLoadExistingProfile, homeSnapshot]);

  const handleReturnToHomeProfile = useCallback(
    (targetTab?: "tree" | "quests" | "card") => {
      setInspectedProfile(null);
      const nextTab: WorkspaceTab = targetTab
        ? targetTab
        : activeTab === "leaderboard" || activeTab === "compare"
          ? "tree"
          : activeTab;
      if (nextTab !== activeTab) {
        setActiveTab(nextTab);
      }
      syncBrowserUrl(
        buildWorkspaceUrl(nextTab, homeSnapshot?.githubUsername, selectedTitleId)
      );
      if (homeSnapshot) {
        setLiveStatusMessage(
          t.hero.returnedStatus(homeSnapshot.githubUsername)
        );
      }
    },
    [activeTab, homeSnapshot, selectedTitleId, t.hero]
  );

  const handleScanSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setScanError(null);

    const validation = validateGitHubUsername(usernameInput, locale);
    if (!validation.valid || !validation.value) {
      setInputError(validation.error ?? t.hero.invalidUsername);
      inputRef.current?.focus();
      return;
    }

    setInputError(null);
    setIsScanning(true);
    setLiveStatusMessage(t.hero.scanningStatus(validation.value));
    const scanStartedAt = Date.now();
    trackEvent("scan_started", { source: "form" });

    try {
      const canonical =
        validation.canonical ?? validation.value.toLowerCase();
      let priorSnapshot: GitUpskillSnapshotResponse | null =
        homeSnapshot && homeSnapshot.canonicalUsername === canonical
          ? homeSnapshot
          : (previousSnapshotsRef.current.get(canonical) ?? null);

      if (!priorSnapshot) {
        priorSnapshot = await fetchPublicGitUpskill(validation.value).catch(
          () => null
        );
      }

      const result = await runPublicScan(validation.value);
      trackEvent("scan_completed", {
        rank: result.characterRank.code,
        unlocked_count: result.unlockedNodesCount,
        duration_ms: Date.now() - scanStartedAt,
      });
      previousSnapshotsRef.current.set(result.canonicalUsername, result);
      setScanDelta(computeScanDelta(priorSnapshot, result));

      const feed = await fetchUserActivity(result.githubUsername);
      applyLoadedSnapshot(result, feed?.entries ?? []);
      setLeaderboardRefreshKey((k) => k + 1);
      setLiveStatusMessage(
        t.hero.scannedStatus(
          result.githubUsername,
          result.unlockedNodesCount,
          result.level,
          locale === "en"
            ? result.characterRank.titleEn
            : result.characterRank.titleTr
        )
      );
    } catch (err) {
      const durationMs = Date.now() - scanStartedAt;
      if (err instanceof ApiClientError) {
        trackEvent("scan_failed", {
          status: err.status,
          duration_ms: durationMs,
        });
        const retryHint = err.retryAfterSeconds
          ? t.hero.retryAfter(err.retryAfterSeconds)
          : "";
        setScanError(`${err.title}: ${err.message}${retryHint}`);
      } else {
        trackEvent("scan_failed", {
          status: 0,
          duration_ms: durationMs,
        });
        setScanError(t.hero.unexpectedError);
      }
    } finally {
      setIsScanning(false);
    }
  };

  const handleJumpToNode = (skillId: string) => {
    setSelectedNodeId(skillId);
    navigateToTab("tree");
    stageRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  const handleInspectLeaderboardProfile = useCallback(
    async (
      username: string,
      targetTab: "tree" | "card" = "tree"
    ) => {
      // Clicking own already-loaded real profile jumps cleanly to own workspace tab
      if (
        homeSnapshot &&
        username.trim().toLowerCase() === homeSnapshot.canonicalUsername
      ) {
        setInspectedProfile(null);
        navigateToTab(targetTab);
        stageRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
        return;
      }

      const loaded = await fetchPublicGitUpskill(username);
      setDrawerInitialView(targetTab === "card" ? "card" : "skills");
      setInspectedProfile(loaded);
      setLiveStatusMessage(
        t.hero.inspectedStatus(loaded.githubUsername)
      );
    },
    [homeSnapshot, navigateToTab, t.hero]
  );

  const handleFocusScanInput = useCallback(() => {
    inputRef.current?.focus();
    inputRef.current?.scrollIntoView({ behavior: "smooth", block: "center" });
  }, []);

  const handleCompareFromDrawer = useCallback(
    (targetSnapshot: GitUpskillSnapshotResponse) => {
      setInspectedProfile(null);
      setCompareRightSnapshot(targetSnapshot);
      navigateToTab("compare");
      stageRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
      if (homeSnapshot) {
        setLiveStatusMessage(
          t.hero.comparingStatus(
            homeSnapshot.githubUsername,
            targetSnapshot.githubUsername
          )
        );
      }
    },
    [homeSnapshot, navigateToTab, t.hero]
  );

  const homeRankCta = homeSnapshot
    ? RANK_CTA_STYLE[homeSnapshot.characterRank.code]
    : null;
  const homeMiniAvatarUrl = homeSnapshot
    ? getGitHubAvatarUrl(homeSnapshot.githubUsername, 64)
    : null;

  const availableTitles = homeSnapshot
    ? evaluateDeveloperTitles(homeSnapshot)
    : [];
  const activeTitle = selectedTitleId
    ? (availableTitles.find((t) => t.id === selectedTitleId && t.unlocked) ??
      null)
    : null;
  const effectiveTitleId = activeTitle?.id ?? null;

  const handleSelectTitle = (titleId: string | null) => {
    setSelectedTitleId(titleId);
    setTitleManuallyCleared(titleId === null);
    trackEvent("title_selected", { title_id: titleId ?? "none" });
    if (activeTab === "card" && homeSnapshot) {
      syncBrowserUrl(
        buildWorkspaceUrl("card", homeSnapshot.githubUsername, titleId),
        true
      );
    }
  };

  return (
    <div className="min-h-screen w-full max-w-full overflow-x-clip bg-background text-foreground">
      {/* Skip-to-content link */}
      <a
        href="#main-content"
        className="focus-ring sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-lg focus:bg-[#16181D] focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-white"
      >
        {t.header.skipToContent}
      </a>

      {/* Clean Light Architectural Header with Global Navigation */}
      <header className="border-b border-border bg-card/85 backdrop-blur-sm">
        <div className="mx-auto flex h-14 max-w-6xl items-center justify-between gap-2 px-3 sm:gap-4 sm:px-6">
          <div className="flex min-w-0 flex-1 items-center gap-1.5 sm:gap-4">
            <button
              type="button"
              onClick={() => handleReturnToHomeProfile("tree")}
              className="focus-ring inline-flex shrink-0 items-center gap-2 rounded-lg py-0.5 text-left sm:gap-2.5"
            >
              <span className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-emerald-600 text-white">
                <GitBranch className="h-4 w-4" strokeWidth={2} aria-hidden="true" />
              </span>
              <span className="hidden font-display text-sm font-bold tracking-tight text-foreground min-[410px]:inline sm:text-base">
                GitUpskill
              </span>
            </button>

            <span aria-hidden="true" className="hidden h-4 w-px shrink-0 bg-border min-[410px]:block" />

            {/* Global Navigation: Leaderboard & Compare */}
            <nav
              aria-label={t.header.navLabel}
              className="flex min-w-0 items-center gap-1 overflow-x-auto sm:gap-1.5 [scrollbar-width:none] [&::-webkit-scrollbar]:hidden"
            >
              <button
                type="button"
                aria-current={activeTab === "leaderboard" ? "page" : undefined}
                onClick={() => navigateToTab("leaderboard")}
                className={`tactile-press focus-ring inline-flex min-h-[34px] shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2 py-1 text-[11px] font-semibold transition-colors sm:gap-2 sm:px-3 sm:py-1.5 sm:text-sm ${
                  activeTab === "leaderboard"
                    ? "bg-[#16181D] text-white shadow-xs"
                    : "text-muted-foreground hover:bg-secondary hover:text-foreground"
                }`}
              >
                <Trophy className="h-3.5 w-3.5 shrink-0 sm:h-4 sm:w-4" strokeWidth={1.8} aria-hidden="true" />
                <span>{t.header.leaderboard}</span>
                {leaderboardTotalCount !== null && leaderboardTotalCount > 0 && (
                  <span
                    className={`hidden tabular-nums rounded-md px-1.5 py-0.5 font-mono text-[11px] sm:inline-block ${
                      activeTab === "leaderboard"
                        ? "bg-white/15 text-white"
                        : "bg-secondary text-muted-foreground"
                    }`}
                  >
                    {leaderboardTotalCount}
                  </span>
                )}
              </button>

              <button
                type="button"
                aria-current={activeTab === "compare" ? "page" : undefined}
                onClick={() => navigateToTab("compare")}
                className={`tactile-press focus-ring inline-flex min-h-[34px] shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2 py-1 text-[11px] font-semibold transition-colors sm:gap-2 sm:px-3 sm:py-1.5 sm:text-sm ${
                  activeTab === "compare"
                    ? "bg-[#16181D] text-white shadow-xs"
                    : "text-muted-foreground hover:bg-secondary hover:text-foreground"
                }`}
              >
                <GitCompareArrows className="h-3.5 w-3.5 shrink-0 sm:h-4 sm:w-4" strokeWidth={1.8} aria-hidden="true" />
                <span>{t.header.compare}</span>
              </button>
            </nav>
          </div>

          {/* GitHub Star CTA + Language Switcher + User's OWN Rank-Colored Mini Profile Shortcut Pill + Optional OAuth */}
          <div className="flex shrink-0 items-center gap-1.5 sm:gap-2.5">
            <a
              href="https://github.com/sahin-oguzhan/GitUpskill"
              target="_blank"
              rel="noopener noreferrer"
              aria-label={t.header.starOnGithubAria}
              title={t.header.starOnGithubAria}
              onClick={() =>
                trackEvent("github_repo_star_clicked", { source: "header" })
              }
              className="group tactile-press focus-ring inline-flex min-h-[34px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-lg border border-border bg-card px-2 py-1 text-xs font-semibold text-foreground shadow-xs transition-colors hover:border-amber-300/80 hover:bg-amber-50/70 sm:px-2.5"
            >
              <svg
                viewBox="0 0 16 16"
                className="h-3.5 w-3.5 shrink-0 fill-current text-foreground sm:h-4 sm:w-4"
                aria-hidden="true"
              >
                <path d="M8 0C3.58 0 0 3.58 0 8c0 3.54 2.29 6.53 5.47 7.59.4.07.55-.17.55-.38 0-.19-.01-.82-.01-1.49-2.01.37-2.53-.49-2.69-.94-.09-.23-.48-.94-.82-1.13-.28-.15-.68-.52-.01-.53.63-.01 1.08.58 1.23.82.72 1.21 1.87.87 2.33.66.07-.52.28-.87.51-1.07-1.78-.2-3.64-.89-3.64-3.95 0-.87.31-1.59.82-2.15-.08-.2-.36-1.02.08-2.12 0 0 .67-.21 2.2.82.64-.18 1.32-.27 2-.27s1.36.09 2 .27c1.53-1.04 2.2-.82 2.2-.82.44 1.1.16 1.92.08 2.12.51.56.82 1.27.82 2.15 0 3.07-1.87 3.75-3.65 3.95.29.25.54.73.54 1.48 0 1.07-.01 1.93-.01 2.2 0 .21.15.46.55.38A8.01 8.01 0 0 0 16 8c0-4.42-3.58-8-8-8Z" />
              </svg>
              <span className="hidden sm:inline">{t.header.starCta}</span>
              <Star
                className="h-3.5 w-3.5 shrink-0 fill-amber-400 text-amber-500 transition-transform duration-150 group-hover:scale-110 motion-reduce:transition-none motion-reduce:group-hover:scale-100"
                strokeWidth={1.9}
                aria-hidden="true"
              />
            </a>

            <div
              role="group"
              aria-label={t.header.languageLabel}
              className="inline-flex shrink-0 items-center rounded-lg border border-border bg-[#F6F5F0] p-0.5"
            >
              <button
                type="button"
                aria-pressed={locale === "tr"}
                onClick={() => setLocale("tr")}
                className={`tactile-press focus-ring rounded-md px-1.5 py-1 text-[10px] font-semibold transition-colors sm:px-2 sm:text-[11px] ${
                  locale === "tr"
                    ? "bg-[#16181D] text-white shadow-xs"
                    : "text-muted-foreground hover:text-foreground"
                }`}
              >
                TR
              </button>
              <button
                type="button"
                aria-pressed={locale === "en"}
                onClick={() => setLocale("en")}
                className={`tactile-press focus-ring rounded-md px-1.5 py-1 text-[10px] font-semibold transition-colors sm:px-2 sm:text-[11px] ${
                  locale === "en"
                    ? "bg-[#16181D] text-white shadow-xs"
                    : "text-muted-foreground hover:text-foreground"
                }`}
              >
                EN
              </button>
            </div>

            {homeSnapshot && homeRankCta && homeMiniAvatarUrl && (
              <button
                type="button"
                onClick={() =>
                  handleReturnToHomeProfile(
                    activeTab === "leaderboard" || activeTab === "compare"
                      ? "tree"
                      : "card"
                  )
                }
                title={
                  activeTab === "leaderboard" || activeTab === "compare"
                    ? t.header.returnToProfile(homeSnapshot.githubUsername)
                    : t.header.openCard
                }
                className={`tactile-press focus-ring inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border bg-card py-1 pl-1 pr-2 text-xs text-foreground shadow-sm transition-colors sm:gap-2 sm:pl-1.5 sm:pr-3 ${homeRankCta.headerPillBorder}`}
              >
                {/* eslint-disable-next-line @next/next/no-img-element -- tiny GitHub avatar preview */}
                <img
                  src={homeMiniAvatarUrl}
                  alt=""
                  width={20}
                  height={20}
                  referrerPolicy="no-referrer"
                  className="h-5 w-5 shrink-0 rounded-full object-cover ring-1 ring-black/10"
                />
                <span className="hidden font-mono font-medium sm:inline">
                  @{homeSnapshot.githubUsername}
                </span>
                <span className="hidden text-muted-foreground sm:inline">·</span>
                <span className={`whitespace-nowrap font-semibold tabular-nums ${homeRankCta.headerTierText}`}>
                  {t.header.lvlShort} {homeSnapshot.level}
                  <span className="hidden md:inline">
                    {" "}{locale === "en" ? homeSnapshot.characterRank.titleEn : homeSnapshot.characterRank.titleTr}
                  </span>
                </span>
              </button>
            )}

            {authStatus?.authenticated && authStatus.user ? (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-border bg-card px-2.5 py-1 font-mono text-xs text-foreground">
                <UserCheck
                  className="h-3.5 w-3.5 text-emerald-600"
                  strokeWidth={1.75}
                  aria-hidden="true"
                />
                <span>@{authStatus.user.githubUsername}</span>
              </span>
            ) : authStatus?.oauthEnabled ? (
              <a
                href={`${getApiBaseUrl()}/api/v1/auth/github/login`}
                className="tactile-press focus-ring inline-flex min-h-[34px] items-center rounded-lg border border-border bg-card px-3 py-1 text-xs font-medium text-foreground hover:bg-secondary"
              >
                {t.header.connectGithub}
              </a>
            ) : null}
          </div>
        </div>
      </header>

      <main id="main-content" className="mx-auto w-full min-w-0 max-w-6xl overflow-x-clip px-4 pb-16 pt-7 sm:px-6">
        {/* COMPACT TOP COMMAND BAR — 3 Seconds to Understand, Zero Clutter */}
        <section aria-labelledby="hero-heading" className="space-y-5">
          <div className="flex flex-col justify-between gap-5 lg:flex-row lg:items-end">
            <div className="max-w-xl space-y-1.5">
              <h1
                id="hero-heading"
                className="font-display text-2xl font-bold tracking-tight text-foreground sm:text-3xl"
              >
                {t.hero.heading}
              </h1>
              <p className="text-sm leading-relaxed text-muted-foreground">
                {t.hero.subtitleBefore}{" "}
                <code className="font-mono text-xs text-foreground">package.json</code>,{" "}
                <code className="font-mono text-xs text-foreground">pom.xml</code>,{" "}
                <code className="font-mono text-xs text-foreground">pyproject.toml</code>,{" "}
                <code className="font-mono text-xs text-foreground">Dockerfile</code>{" "}
                {t.hero.subtitleAnd}{" "}
                <code className="font-mono text-xs text-foreground">*.tf</code>{" "}
                {t.hero.subtitleAfter}
              </p>
            </div>

            {/* Single Clean Input Bar */}
            <form
              onSubmit={handleScanSubmit}
              noValidate
              className="relative w-full max-w-md space-y-1.5 lg:shrink-0"
            >
              <label htmlFor="github-username-input" className="sr-only">
                {t.hero.usernameLabel}
              </label>
              <div className="flex items-center gap-2 rounded-xl border border-input bg-card p-1.5 shadow-sm focus-within:border-emerald-600 focus-within:ring-2 focus-within:ring-emerald-600/15">
                <span
                  aria-hidden="true"
                  className="pl-2.5 font-mono text-sm text-muted-foreground"
                >
                  @
                </span>
                <input
                  ref={inputRef}
                  id="github-username-input"
                  name="githubUsername"
                  type="text"
                  autoComplete="username"
                  spellCheck={false}
                  value={usernameInput}
                  onChange={(e) => {
                    setUsernameInput(e.target.value);
                    if (inputError) setInputError(null);
                  }}
                  aria-invalid={Boolean(inputError)}
                  aria-describedby={inputError ? "username-error" : undefined}
                  placeholder={t.hero.usernamePlaceholder}
                  className="min-h-[38px] w-full bg-transparent text-base text-foreground placeholder:text-muted-foreground/70 focus:outline-none sm:text-sm"
                />
                <button
                  type="submit"
                  disabled={isScanning}
                  className="tactile-press focus-ring inline-flex min-h-[38px] shrink-0 items-center justify-center gap-1.5 rounded-lg bg-[#16181D] px-4 text-sm font-semibold text-white hover:bg-[#2A2E37] disabled:opacity-60"
                >
                  {isScanning ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                      <span>{t.hero.scanning}</span>
                    </>
                  ) : (
                    <span>{t.hero.scan}</span>
                  )}
                </button>
              </div>
              {inputError && (
                <p
                  id="username-error"
                  role="alert"
                  className="text-xs font-medium text-red-600"
                >
                  {inputError}
                </p>
              )}
              {isScanning && <ScanProgressSteps steps={t.hero.scanSteps} />}
            </form>
          </div>

          {/* Scan Delta Banner ("Son Taramadan Beri") */}
          {scanDelta &&
            activeTab !== "leaderboard" &&
            activeTab !== "compare" && (
              <div
                role="status"
                className="surface-paper rounded-2xl border-emerald-500/40 bg-emerald-50/55 px-4 py-3 text-xs"
              >
                <div className="flex flex-wrap items-start justify-between gap-3">
                  <div className="space-y-1.5">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="inline-flex h-6 w-6 items-center justify-center rounded-lg bg-emerald-600 text-white">
                        <TrendingUp className="h-3.5 w-3.5" strokeWidth={2.2} aria-hidden="true" />
                      </span>
                      <span className="font-display text-xs font-bold text-foreground sm:text-sm">
                        {t.scanDelta.sinceLastScan(scanDelta.githubUsername)}
                      </span>

                      {scanDelta.xpGained !== 0 ? (
                        <span className="tabular-nums rounded-full border border-emerald-300 bg-white px-2.5 py-0.5 font-mono text-[11px] font-bold text-emerald-800">
                          {scanDelta.xpGained > 0 ? "+" : ""}
                          {formatNumber(scanDelta.xpGained)} XP
                        </span>
                      ) : (
                        <span className="rounded-full border border-border bg-card px-2.5 py-0.5 text-[11px] font-medium text-muted-foreground">
                          {t.scanDelta.xpUnchanged}
                        </span>
                      )}

                      {scanDelta.levelDelta > 0 && (
                        <span className="inline-flex items-center gap-1 rounded-full border border-amber-300 bg-amber-50 px-2.5 py-0.5 font-mono text-[11px] font-bold text-amber-900">
                          Lv. {scanDelta.previousLevel} <ArrowUpRight className="h-3 w-3" aria-hidden="true" /> Lv. {scanDelta.currentLevel}
                        </span>
                      )}

                      {scanDelta.rankChanged && (
                        <span className="rounded-full border border-purple-300 bg-purple-50 px-2.5 py-0.5 text-[11px] font-semibold text-purple-900">
                          {locale === "en" ? scanDelta.previousRank.titleEn : scanDelta.previousRank.titleTr} →{" "}
                          {locale === "en" ? scanDelta.currentRank.titleEn : scanDelta.currentRank.titleTr}
                        </span>
                      )}
                    </div>

                    {scanDelta.newlyUnlockedNodes.length > 0 ? (
                      <div className="flex flex-wrap items-center gap-1.5 pl-8">
                        <span className="text-[11px] font-medium text-muted-foreground">
                          {t.scanDelta.newlyUnlocked}
                        </span>
                        {scanDelta.newlyUnlockedNodes.map((node) => (
                          <span
                            key={node.id}
                            className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-200 bg-card px-2 py-0.5 text-[11px] font-medium text-foreground"
                          >
                            <SkillLogo skillId={node.id} size={13} />
                            <span>{node.name}</span>
                          </span>
                        ))}
                      </div>
                    ) : !scanDelta.hasChanges ? (
                      <p className="pl-8 text-[11px] text-muted-foreground">
                        {t.scanDelta.noChanges}
                      </p>
                    ) : null}
                  </div>

                  <button
                    type="button"
                    onClick={() => setScanDelta(null)}
                    aria-label={t.scanDelta.closeAria}
                    className="focus-ring rounded-lg p-1 text-muted-foreground hover:bg-emerald-100/80 hover:text-foreground"
                  >
                    <X className="h-4 w-4" strokeWidth={2} aria-hidden="true" />
                  </button>
                </div>
              </div>
            )}

          {/* Error Recovery Banner */}
          {scanError && (
            <div
              role="alert"
              className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs text-red-800"
            >
              <span className="inline-flex items-center gap-2">
                <AlertCircle
                  className="h-4 w-4 shrink-0 text-red-600"
                  strokeWidth={1.75}
                  aria-hidden="true"
                />
                <span>{scanError}</span>
              </span>
              <button
                type="button"
                onClick={() => setScanError(null)}
                aria-label={t.scanDelta.closeAria}
                className="focus-ring rounded-md p-1 text-red-700 hover:bg-red-100"
              >
                <X className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
              </button>
            </div>
          )}

          {/* Spacious 3-Tab Bar (only when a live profile is loaded) */}
          {homeSnapshot && homeRankCta && (
            <div
              ref={stageRef}
              className="scroll-mt-4 flex flex-wrap items-center justify-between gap-3 border-b border-border pb-3"
            >
              {/* Primary 3 View Tabs — Skill Tree, Boss Quests, Show Card */}
              <div
                role="tablist"
                aria-label={t.tabs.viewsAria}
                className="flex flex-wrap items-center gap-1"
              >
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeTab === "tree"}
                  onClick={() => navigateToTab("tree")}
                  className={`tactile-press focus-ring inline-flex min-h-[38px] items-center gap-1.5 sm:gap-2 rounded-lg px-2.5 sm:px-3.5 py-1.5 text-xs sm:text-sm font-medium ${
                    activeTab === "tree"
                      ? "bg-[#16181D] text-white"
                      : "text-muted-foreground hover:bg-secondary hover:text-foreground"
                  }`}
                >
                  <Network className="h-4 w-4 shrink-0" strokeWidth={1.75} aria-hidden="true" />
                  <span>{t.tabs.skillTree}</span>
                  <span
                    className={`tabular-nums rounded-md px-1.5 py-0.5 font-mono text-[11px] ${
                      activeTab === "tree"
                        ? "bg-white/15 text-white"
                        : "bg-secondary text-muted-foreground"
                    }`}
                  >
                    {homeSnapshot.unlockedNodesCount}/{homeSnapshot.totalNodesCount}
                  </span>
                </button>

                <button
                  type="button"
                  role="tab"
                  aria-selected={activeTab === "quests"}
                  onClick={() => navigateToTab("quests")}
                  className={`tactile-press focus-ring inline-flex min-h-[38px] items-center gap-1.5 sm:gap-2 rounded-lg px-2.5 sm:px-3.5 py-1.5 text-xs sm:text-sm font-medium ${
                    activeTab === "quests"
                      ? "bg-[#16181D] text-white"
                      : "text-muted-foreground hover:bg-secondary hover:text-foreground"
                  }`}
                >
                  <Swords className="h-4 w-4 shrink-0" strokeWidth={1.75} aria-hidden="true" />
                  <span>{t.tabs.bossQuests}</span>
                  <span
                    className={`tabular-nums rounded-md px-1.5 py-0.5 font-mono text-[11px] ${
                      activeTab === "quests"
                        ? "bg-white/15 text-white"
                        : "bg-secondary text-muted-foreground"
                    }`}
                  >
                    {homeSnapshot.bossQuests.length}
                  </span>
                </button>

                {/* Light porcelain CTA when inactive; dark active tab matching Skill Tree & Boss Quests when selected */}
                <button
                  type="button"
                  role="tab"
                  aria-selected={activeTab === "card"}
                  onClick={() => navigateToTab("card")}
                  className={`tactile-press focus-ring relative inline-flex min-h-[38px] overflow-hidden rounded-[11px] p-[2.5px] transition-shadow ${
                    activeTab === "card"
                      ? "bg-[#16181D] shadow-md"
                      : "bg-[#DCD9D0] shadow-sm"
                  }`}
                >
                  <span aria-hidden="true" className="rank-orbit-seq" />
                  <span
                    className={`relative z-10 inline-flex items-center gap-1.5 sm:gap-2 rounded-[8.5px] px-2.5 sm:px-3.5 py-1.5 text-xs sm:text-sm font-medium transition-colors ${
                      activeTab === "card"
                        ? "bg-[#16181D] text-white"
                        : "bg-card text-foreground hover:bg-[#F6F5F0]"
                    }`}
                  >
                    <Cpu
                      className={`h-4 w-4 shrink-0 ${
                        activeTab === "card" ? "text-white" : homeRankCta.iconColor
                      }`}
                      strokeWidth={1.75}
                      aria-hidden="true"
                    />
                    <span>{t.tabs.showCard}</span>
                  </span>
                </button>
              </div>
            </div>
          )}
        </section>

        {/* MAIN FOCUSED STAGE — Only 1 Primary View Active at a Time */}
        <div className="pt-6 space-y-4">
          {!homeSnapshot &&
            activeTab !== "leaderboard" &&
            activeTab !== "compare" && (
              <section
                aria-labelledby="welcome-heading"
                className="surface-paper rounded-2xl bg-card p-6 sm:p-8 space-y-6"
              >
                <div className="flex flex-col gap-5 lg:flex-row lg:items-center lg:justify-between">
                  <div className="max-w-xl space-y-2">
                    <h2
                      id="welcome-heading"
                      className="font-display text-xl font-bold tracking-tight text-foreground sm:text-2xl"
                    >
                      {t.welcome.title}
                    </h2>
                    <p className="text-sm leading-relaxed text-muted-foreground">
                      {t.welcome.description}
                    </p>
                  </div>

                  <div className="flex flex-wrap items-center gap-2.5 shrink-0">
                    <button
                      type="button"
                      onClick={handleFocusScanInput}
                      className="tactile-press focus-ring inline-flex min-h-[40px] items-center gap-2 rounded-xl bg-[#16181D] px-4 py-2 text-xs font-semibold text-white hover:bg-[#2A2E37] sm:text-sm"
                    >
                      <Search className="h-4 w-4" strokeWidth={2} aria-hidden="true" />
                      <span>{t.welcome.scanCta}</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => navigateToTab("leaderboard")}
                      className="tactile-press focus-ring inline-flex min-h-[40px] items-center gap-2 rounded-xl border border-border bg-[#F6F5F0] px-4 py-2 text-xs font-semibold text-foreground hover:bg-secondary sm:text-sm"
                    >
                      <Trophy className="h-4 w-4 text-amber-600" strokeWidth={1.9} aria-hidden="true" />
                      <span>{t.welcome.leaderboardCta}</span>
                    </button>
                  </div>
                </div>

                <div className="grid grid-cols-1 gap-4 border-t border-border/70 pt-6 md:grid-cols-3">
                  <div className="rounded-xl border border-border/70 bg-[#FAF9F6] p-4 space-y-1.5">
                    <div className="flex items-center gap-2">
                      <Network className="h-4 w-4 text-emerald-700" strokeWidth={1.8} aria-hidden="true" />
                      <h3 className="font-display text-sm font-semibold text-foreground">
                        {t.welcome.features.treeTitle}
                      </h3>
                    </div>
                    <p className="text-xs leading-relaxed text-muted-foreground">
                      {t.welcome.features.treeDesc}
                    </p>
                  </div>

                  <div className="rounded-xl border border-border/70 bg-[#FAF9F6] p-4 space-y-1.5">
                    <div className="flex items-center gap-2">
                      <Swords className="h-4 w-4 text-amber-700" strokeWidth={1.8} aria-hidden="true" />
                      <h3 className="font-display text-sm font-semibold text-foreground">
                        {t.welcome.features.questsTitle}
                      </h3>
                    </div>
                    <p className="text-xs leading-relaxed text-muted-foreground">
                      {t.welcome.features.questsDesc}
                    </p>
                  </div>

                  <div className="rounded-xl border border-border/70 bg-[#FAF9F6] p-4 space-y-1.5">
                    <div className="flex items-center gap-2">
                      <Cpu className="h-4 w-4 text-blue-700" strokeWidth={1.8} aria-hidden="true" />
                      <h3 className="font-display text-sm font-semibold text-foreground">
                        {t.welcome.features.cardTitle}
                      </h3>
                    </div>
                    <p className="text-xs leading-relaxed text-muted-foreground">
                      {t.welcome.features.cardDesc}
                    </p>
                  </div>
                </div>

                {suggestedDevelopers.length > 0 && (
                  <div className="flex flex-wrap items-center gap-2 border-t border-border/70 pt-4">
                    <span className="text-xs font-medium text-muted-foreground">
                      {t.welcome.liveProfilesLabel}
                    </span>
                    {suggestedDevelopers.map((dev) => (
                      <button
                        key={dev.canonicalUsername}
                        type="button"
                        disabled={isScanning}
                        onClick={() => handleLoadExistingProfile(dev.githubUsername)}
                        className="tactile-press focus-ring inline-flex min-h-[30px] items-center gap-2 rounded-full border border-border bg-[#F6F5F0] px-3 py-1 text-xs font-medium text-foreground hover:bg-secondary disabled:opacity-50"
                      >
                        {/* eslint-disable-next-line @next/next/no-img-element -- tiny GitHub avatar */}
                        <img
                          src={getGitHubAvatarUrl(dev.githubUsername, 40)}
                          alt=""
                          width={16}
                          height={16}
                          referrerPolicy="no-referrer"
                          className="h-4 w-4 rounded-full object-cover"
                        />
                        <span className="font-mono">@{dev.githubUsername}</span>
                        <span className="text-muted-foreground tabular-nums">
                          Lv. {dev.level}
                        </span>
                      </button>
                    ))}
                  </div>
                )}
              </section>
            )}

          {homeSnapshot &&
            activeTab !== "leaderboard" &&
            activeTab !== "compare" && (
              <div className="surface-paper rounded-2xl bg-card px-4 py-3">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div className="flex flex-wrap items-center gap-2.5 text-xs">
                    <span className="inline-flex items-center gap-1.5 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 font-mono font-semibold text-foreground tabular-nums">
                      <span className="text-muted-foreground font-sans font-medium">
                        {t.compare.depthAxisLabel}:
                      </span>
                      <span>{homeSnapshot.depthScore ?? 0}/100</span>
                    </span>
                    <span className="inline-flex items-center gap-1.5 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 font-mono font-semibold text-foreground tabular-nums">
                      <span className="text-muted-foreground font-sans font-medium">
                        {t.compare.breadthAxisLabel}:
                      </span>
                      <span>{homeSnapshot.breadthScore ?? 0}/100</span>
                    </span>
                    <span className="text-muted-foreground tabular-nums">
                      {t.compare.reposSummary(
                        homeSnapshot.publicReposCount ?? homeSnapshot.scannedRepositories.length,
                        homeSnapshot.scannedRepositories.length
                      )}
                      {(homeSnapshot.totalStars ?? 0) > 0 && (
                        <> · ★ {formatNumber(homeSnapshot.totalStars ?? 0)}</>
                      )}
                      {(homeSnapshot.accountAgeYears ?? 0) > 0 && (
                        <> · {homeSnapshot.accountAgeYears} {locale === "en" ? "yr" : "yıl"}</>
                      )}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 text-[11px] tabular-nums">
                    <span className="rounded-md bg-emerald-50/80 px-2 py-0.5 font-mono font-medium text-emerald-800 border border-emerald-200/70">
                      {t.compare.breadthXpLabel}: {formatNumber(homeSnapshot.breadthXp ?? 0)}
                    </span>
                    <span className="rounded-md bg-blue-50/80 px-2 py-0.5 font-mono font-medium text-blue-800 border border-blue-200/70">
                      {t.compare.depthXpLabel}: {formatNumber(homeSnapshot.depthXp ?? 0)}
                    </span>
                    <span className="rounded-md bg-amber-50/80 px-2 py-0.5 font-mono font-medium text-amber-800 border border-amber-200/70">
                      {t.compare.impactXpLabel}: {formatNumber(homeSnapshot.impactXp ?? 0)}
                    </span>
                  </div>
                </div>
              </div>
            )}

          {homeSnapshot && activeTab === "tree" && (
            <SkillTreeMap
              nodes={homeSnapshot.nodes}
              edges={homeSnapshot.edges}
              bossQuests={homeSnapshot.bossQuests}
              selectedNodeId={selectedNodeId}
              onSelectNode={setSelectedNodeId}
              levelSummary={{
                level: homeSnapshot.level,
                characterRank: homeSnapshot.characterRank,
                totalXp: homeSnapshot.totalXp,
                currentLevelFloorXp: homeSnapshot.currentLevelFloorXp,
                nextLevelXp: homeSnapshot.nextLevelXp,
                progressPercent: homeSnapshot.progressPercent,
              }}
            />
          )}

          {homeSnapshot && activeTab === "quests" && (
            <BossQuestsPanel
              quests={homeSnapshot.bossQuests}
              nodes={homeSnapshot.nodes}
              onInspectNode={handleJumpToNode}
            />
          )}

          {activeTab === "leaderboard" && (
            <LeaderboardPanel
              activeProfileUsername={homeSnapshot?.githubUsername ?? null}
              refreshTrigger={leaderboardRefreshKey}
              onInspectProfile={handleInspectLeaderboardProfile}
              onTotalCountChange={setLeaderboardTotalCount}
              onFocusScanInput={handleFocusScanInput}
            />
          )}

          {activeTab === "compare" && (
            <ComparePanel
              leftSnapshot={homeSnapshot}
              rightSnapshot={compareRightSnapshot}
              onSelectRightSnapshot={setCompareRightSnapshot}
              onFocusScanInput={handleFocusScanInput}
            />
          )}

          {homeSnapshot && activeTab === "card" && (
            <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-[minmax(0,1.35fr)_minmax(0,0.65fr)]">
              <div className="min-w-0">
                <HolographicCard
                  snapshot={homeSnapshot}
                  selectedTitle={activeTitle}
                  selectedTitleId={effectiveTitleId}
                />
              </div>

              <div className="min-w-0 space-y-6">
                <CardTitlePicker
                  titles={availableTitles}
                  selectedTitleId={effectiveTitleId}
                  onSelectTitle={handleSelectTitle}
                />

                <ReadmeEmbedCard
                  githubUsername={homeSnapshot.githubUsername}
                  selectedTitleId={effectiveTitleId}
                />

                <section
                  aria-labelledby="activity-feed-heading"
                  className="surface-paper rounded-2xl bg-card p-5 space-y-3"
                >
                  <div className="flex items-center justify-between gap-2">
                    <div className="flex items-center gap-2">
                      <Activity
                        className="h-4 w-4 text-emerald-600"
                        strokeWidth={1.75}
                        aria-hidden="true"
                      />
                      <h2
                        id="activity-feed-heading"
                        className="font-display text-sm font-semibold tracking-tight text-foreground"
                      >
                        {t.activity.heading}
                      </h2>
                    </div>
                    <span className="tabular-nums font-mono text-[11px] text-muted-foreground">
                      {t.activity.countLabel(homeActivities.length)}
                    </span>
                  </div>

                  {homeActivities.length === 0 ? (
                    <p className="text-xs text-muted-foreground">
                      {t.activity.empty}
                    </p>
                  ) : (
                    <ul className="divide-y divide-border">
                      {homeActivities.slice(0, 5).map((entry) => (
                        <li
                          key={entry.eventId}
                          className="py-2.5 first:pt-0 last:pb-0 text-xs"
                        >
                          <div className="flex items-center justify-between gap-2 font-mono text-[10px] text-muted-foreground">
                            <span className="font-semibold text-foreground">
                              {entry.eventType}
                            </span>
                            <span>
                              {formatDate(entry.occurredAt)}
                            </span>
                          </div>
                          <p className="mt-1 text-muted-foreground">
                            {entry.summary}
                          </p>
                        </li>
                      ))}
                    </ul>
                  )}
                </section>
              </div>
            </div>
          )}
        </div>
      </main>

      {/* Slide-Over Profile Inspector Drawer (Option A) */}
      <ProfileInspectorDrawer
        snapshot={inspectedProfile}
        initialView={drawerInitialView}
        onClose={() => setInspectedProfile(null)}
        onCompareWithSelf={handleCompareFromDrawer}
      />

      <div role="status" aria-live="polite" className="sr-only">
        {liveStatusMessage}
      </div>
    </div>
  );
}
