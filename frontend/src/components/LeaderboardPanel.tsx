"use client";

import { useCallback, useEffect, useState } from "react";
import {
  AlertCircle,
  ArrowUpRight,
  ChevronLeft,
  ChevronRight,
  Cpu,
  Loader2,
  RefreshCw,
  Search,
  Trophy,
  X,
} from "lucide-react";
import { ApiClientError, fetchPublicLeaderboard } from "@/lib/api-client";
import { getGitHubAvatarUrl } from "@/lib/avatar-fetcher";
import { useI18n, type Locale } from "@/lib/i18n";
import type {
  CharacterRankCode,
  LeaderboardResponse,
} from "@/lib/gitupskill-types";

interface LeaderboardPanelProps {
  activeProfileUsername: string | null;
  refreshTrigger: number;
  onInspectProfile: (
    username: string,
    targetTab?: "tree" | "card"
  ) => Promise<void>;
  onTotalCountChange?: (totalCount: number) => void;
  onFocusScanInput?: () => void;
}

type RankFilterOption = CharacterRankCode | "ALL";

const PAGE_SIZE = 20;

const RANK_FILTERS: {
  value: RankFilterOption;
  label: string;
  dotClass: string;
}[] = [
  { value: "ALL", label: "Tümü", dotClass: "bg-foreground/60" },
  { value: "GRAND_ARCHITECT", label: "Grand Architect", dotClass: "bg-purple-600" },
  { value: "DIAMOND", label: "Diamond", dotClass: "bg-[#1D4ED8]" },
  { value: "PLATINUM", label: "Platinum", dotClass: "bg-[#14B8A6]" },
  { value: "GOLD", label: "Gold", dotClass: "bg-amber-500" },
  { value: "SILVER", label: "Silver", dotClass: "bg-slate-400" },
  { value: "BRONZE", label: "Bronze", dotClass: "bg-[#B87344]" },
];

const RANK_BADGE_STYLE: Record<
  CharacterRankCode,
  { badge: string; dot: string }
> = {
  GRAND_ARCHITECT: {
    badge: "border-purple-300/70 bg-purple-50/80 text-purple-800",
    dot: "bg-purple-600",
  },
  DIAMOND: {
    badge: "border-blue-400/75 bg-blue-50/90 text-[#1E40AF]",
    dot: "bg-[#1D4ED8]",
  },
  PLATINUM: {
    badge: "border-[#5EEAD4]/85 bg-[#F0FDFA]/90 text-[#0F766E]",
    dot: "bg-[#14B8A6]",
  },
  GOLD: {
    badge: "border-amber-300/80 bg-amber-50/80 text-amber-800",
    dot: "bg-amber-500",
  },
  SILVER: {
    badge: "border-slate-300/80 bg-slate-100/80 text-slate-700",
    dot: "bg-slate-400",
  },
  BRONZE: {
    badge: "border-[#D9A782]/70 bg-[#FBF2EB] text-[#8E4B23]",
    dot: "bg-[#B87344]",
  },
};

/**
 * Each podium card uses the developer's OWN characterRank color palette
 * (never gold/silver/bronze by #1/#2/#3 position).
 */
const RANK_PODIUM_ACCENT: Record<
  CharacterRankCode,
  {
    barGradient: string;
    auraColor: string;
    ring: string;
    cardBorder: string;
  }
> = {
  GRAND_ARCHITECT: {
    barGradient: "from-purple-500 via-fuchsia-400 to-purple-600",
    auraColor: "rgba(147, 51, 234, 0.55)",
    ring: "ring-purple-500/45",
    cardBorder: "border-purple-300/70 hover:border-purple-400/90",
  },
  DIAMOND: {
    barGradient: "from-[#1E3A8A] via-[#3B82F6] to-[#1D4ED8]",
    auraColor: "rgba(29, 78, 216, 0.52)",
    ring: "ring-[#2563EB]/55",
    cardBorder: "border-blue-400/70 hover:border-blue-600/90",
  },
  PLATINUM: {
    barGradient: "from-[#0F766E] via-[#5EEAD4] to-[#14B8A6]",
    auraColor: "rgba(45, 212, 191, 0.42)",
    ring: "ring-[#2DD4BF]/55",
    cardBorder: "border-[#5EEAD4]/85 hover:border-[#14B8A6]",
  },
  GOLD: {
    barGradient: "from-amber-500 via-yellow-300 to-amber-500",
    auraColor: "rgba(217, 119, 6, 0.48)",
    ring: "ring-amber-500/45",
    cardBorder: "border-amber-300/75 hover:border-amber-400/90",
  },
  SILVER: {
    barGradient: "from-slate-500 via-slate-300 to-slate-500",
    auraColor: "rgba(100, 116, 139, 0.45)",
    ring: "ring-slate-400/55",
    cardBorder: "border-slate-300/80 hover:border-slate-400/95",
  },
  BRONZE: {
    barGradient: "from-[#9A4A1F] via-[#E0A982] to-[#B87344]",
    auraColor: "rgba(184, 115, 68, 0.48)",
    ring: "ring-[#CD8A5C]/55",
    cardBorder: "border-[#D9A782]/75 hover:border-[#C2865B]",
  },
};

function getNeutralRankBadgeClass(rankPosition: number): string {
  if (rankPosition === 1) {
    return "border-[#16181D] bg-[#16181D] text-white";
  }
  return "border-border bg-[#EEEDE7] text-foreground";
}

function formatLastScanned(iso: string, locale: Locale): string {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return "—";
  const diffMs = Date.now() - date.getTime();
  if (diffMs >= 0 && diffMs < 60_000) {
    return locale === "en" ? "Just now" : "Az önce";
  }
  if (diffMs >= 60_000 && diffMs < 3_600_000) {
    const mins = Math.floor(diffMs / 60_000);
    return locale === "en" ? `${mins}m ago` : `${mins} dk önce`;
  }
  if (diffMs >= 3_600_000 && diffMs < 86_400_000) {
    const hrs = Math.floor(diffMs / 3_600_000);
    return locale === "en" ? `${hrs}h ago` : `${hrs} sa önce`;
  }
  return date.toLocaleDateString(locale === "en" ? "en-US" : "tr-TR", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function LeaderboardSkeleton({ label }: { label: string }) {
  return (
    <div className="space-y-5" aria-busy="true" aria-label={label}>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
        {[0, 1, 2].map((idx) => (
          <div
            key={idx}
            className="quest-skeleton-card surface-paper relative rounded-2xl bg-card p-5 space-y-4"
          >
            <div className="flex items-center justify-between">
              <div className="h-5 w-12 rounded-full bg-[#E8E6DE]/80" />
              <div className="h-5 w-20 rounded-full bg-[#EAE8E1]/80" />
            </div>
            <div className="flex items-center gap-3">
              <div className="h-11 w-11 rounded-full bg-[#E4E2D9]/90" />
              <div className="space-y-1.5 flex-1">
                <div className="h-4 w-28 rounded bg-[#E4E2D9]/90" />
                <div className="h-3 w-16 rounded bg-[#EAE8E1]/75" />
              </div>
            </div>
            <div className="h-2 w-full rounded-full bg-[#EAE8E1]/75" />
            <div className="flex items-center justify-between pt-1">
              <div className="h-4 w-20 rounded bg-[#E8E6DE]/80" />
              <div className="h-4 w-14 rounded bg-[#EAE8E1]/75" />
            </div>
          </div>
        ))}
      </div>

      <div className="surface-paper rounded-2xl bg-card p-4 space-y-3">
        {[0, 1, 2, 3, 4, 5].map((row) => (
          <div
            key={row}
            className="flex items-center justify-between gap-4 border-b border-border/60 pb-3 last:border-b-0 last:pb-0"
          >
            <div className="flex items-center gap-3">
              <div className="h-5 w-8 rounded bg-[#E8E6DE]/80" />
              <div className="h-8 w-8 rounded-full bg-[#E4E2D9]/85" />
              <div className="h-4 w-32 rounded bg-[#E4E2D9]/85" />
            </div>
            <div className="hidden h-5 w-24 rounded-full bg-[#EAE8E1]/75 sm:block" />
            <div className="h-4 w-20 rounded bg-[#E8E6DE]/80" />
          </div>
        ))}
      </div>
    </div>
  );
}

export function LeaderboardPanel({
  activeProfileUsername,
  refreshTrigger,
  onInspectProfile,
  onTotalCountChange,
  onFocusScanInput,
}: LeaderboardPanelProps) {
  const { locale, t, formatNumber } = useI18n();
  const [rankFilter, setRankFilter] = useState<RankFilterOption>("ALL");
  const [searchInput, setSearchInput] = useState("");
  const [debouncedSearch, setDebouncedSearch] = useState("");
  const [searchValidationError, setSearchValidationError] = useState<string | null>(null);
  const [page, setPage] = useState(0);

  const [data, setData] = useState<LeaderboardResponse | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [manualReloadKey, setManualReloadKey] = useState(0);

  const [inspectingUser, setInspectingUser] = useState<string | null>(null);
  const [inspectError, setInspectError] = useState<string | null>(null);

  useEffect(() => {
    const trimmed = searchInput.trim().replace(/^@/, "");
    if (trimmed.length > 0 && !/^[A-Za-z0-9-]{1,39}$/.test(trimmed)) {
      setSearchValidationError("Yalnızca harf, rakam ve tire (-) kullanabilirsiniz.");
      return;
    }
    setSearchValidationError(null);

    const timer = window.setTimeout(() => {
      setDebouncedSearch(trimmed);
      setPage(0);
    }, 300);

    return () => window.clearTimeout(timer);
  }, [searchInput]);

  useEffect(() => {
    const controller = new AbortController();
    let active = true;

    async function load() {
      setIsLoading(true);
      setErrorMessage(null);

      try {
        const res = await fetchPublicLeaderboard({
          rank: rankFilter,
          q: debouncedSearch || undefined,
          page,
          size: PAGE_SIZE,
          me: activeProfileUsername ? activeProfileUsername : undefined,
          signal: controller.signal,
        });

        if (!active) return;
        setData(res);
        if (rankFilter === "ALL" && !debouncedSearch) {
          onTotalCountChange?.(res.totalCount);
        }
      } catch (err) {
        if (!active) return;
        if (err instanceof DOMException && err.name === "AbortError") {
          return;
        }

        if (err instanceof ApiClientError) {
          setErrorMessage(`${err.title}: ${err.message}`);
        } else {
          setErrorMessage("Liderlik tablosu yüklenirken beklenmeyen bir hata oluştu.");
        }
      } finally {
        if (active) {
          setIsLoading(false);
        }
      }
    }

    load();
    return () => {
      active = false;
      controller.abort();
    };
  }, [
    rankFilter,
    debouncedSearch,
    page,
    activeProfileUsername,
    refreshTrigger,
    manualReloadKey,
    onTotalCountChange,
  ]);

  const handleRankChange = (nextRank: RankFilterOption) => {
    setRankFilter(nextRank);
    setPage(0);
  };

  const handleSearchSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const trimmed = searchInput.trim().replace(/^@/, "");
    if (trimmed.length > 0 && !/^[A-Za-z0-9-]{1,39}$/.test(trimmed)) {
      setSearchValidationError("Yalnızca harf, rakam ve tire (-) kullanabilirsiniz.");
      return;
    }
    setSearchValidationError(null);
    setDebouncedSearch(trimmed);
    setPage(0);
  };

  const handleClearFilters = () => {
    setRankFilter("ALL");
    setSearchInput("");
    setDebouncedSearch("");
    setSearchValidationError(null);
    setPage(0);
  };

  const handleInspect = useCallback(
    async (username: string, targetTab: "tree" | "card" = "tree") => {
      setInspectError(null);
      setInspectingUser(username);
      try {
        await onInspectProfile(username, targetTab);
      } catch (err) {
        if (err instanceof ApiClientError) {
          setInspectError(`${err.title}: ${err.message}`);
        } else {
          setInspectError(`@${username} profili yüklenemedi.`);
        }
      } finally {
        setInspectingUser(null);
      }
    },
    [onInspectProfile]
  );

  const entries = data?.entries ?? [];
  const totalCount = data?.totalCount ?? 0;
  const totalPages = Math.max(1, Math.ceil(totalCount / PAGE_SIZE));
  const showPodium =
    !isLoading &&
    !errorMessage &&
    page === 0 &&
    !debouncedSearch &&
    entries.length > 0;
  const podiumEntries = showPodium ? entries.slice(0, 3) : [];
  const hasFilters = rankFilter !== "ALL" || debouncedSearch.length > 0;
  const canonicalActiveUser = activeProfileUsername
    ? activeProfileUsername.trim().toLowerCase()
    : null;

  return (
    <section aria-label={t.leaderboard.heading} className="w-full min-w-0 max-w-full space-y-5">
      {/* Top Control Bar: Rank Filters + Username Search + Temporary A/B Inspection Mode Preview */}
      <div className="surface-paper w-full min-w-0 max-w-full overflow-hidden rounded-2xl bg-card p-4 space-y-3.5">
        <div className="flex min-w-0 flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          {/* Rank Filter Chips — Wrap cleanly on phones to prevent horizontal overflow */}
          <div
            role="group"
            aria-label={t.leaderboard.filterGroupAria}
            className="flex min-w-0 max-w-full flex-wrap items-center gap-1.5"
          >
            {RANK_FILTERS.map((filter) => {
              const isSelected = rankFilter === filter.value;
              const filterLabel =
                filter.value === "ALL" ? t.leaderboard.allRanks : filter.label;
              return (
                <button
                  key={filter.value}
                  type="button"
                  aria-pressed={isSelected}
                  onClick={() => handleRankChange(filter.value)}
                  className={`tactile-press focus-ring inline-flex min-h-[32px] shrink-0 items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors ${
                    isSelected
                      ? "border-[#16181D] bg-[#16181D] text-white"
                      : "border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground"
                  }`}
                >
                  <span
                    aria-hidden="true"
                    className={`h-1.5 w-1.5 rounded-full ${
                      isSelected ? "bg-white/90" : filter.dotClass
                    }`}
                  />
                  <span>{filterLabel}</span>
                </button>
              );
            })}
          </div>

          {/* Search Box + Refresh */}
          <div className="flex min-w-0 items-center gap-2 lg:shrink-0">
            <form onSubmit={handleSearchSubmit} className="relative min-w-0 flex-1 lg:w-64">
              <label htmlFor="leaderboard-search-input" className="sr-only">
                {t.leaderboard.searchPlaceholder}
              </label>
              <Search
                className="pointer-events-none absolute left-3 top-1/2 h-3.5 w-3.5 -translate-y-1/2 text-muted-foreground"
                strokeWidth={1.75}
                aria-hidden="true"
              />
              <input
                id="leaderboard-search-input"
                type="text"
                value={searchInput}
                onChange={(e) => setSearchInput(e.target.value)}
                placeholder={t.leaderboard.searchPlaceholder}
                spellCheck={false}
                autoComplete="off"
                aria-invalid={Boolean(searchValidationError)}
                className="min-h-[36px] w-full rounded-xl border border-input bg-[#F6F5F0] pl-8 pr-8 text-base text-foreground placeholder:text-muted-foreground/75 focus:border-emerald-600 focus:bg-card focus:outline-none focus:ring-2 focus:ring-emerald-600/15 sm:text-xs"
              />
              {searchInput && (
                <button
                  type="button"
                  onClick={() => {
                    setSearchInput("");
                    setDebouncedSearch("");
                    setSearchValidationError(null);
                    setPage(0);
                  }}
                  aria-label={t.leaderboard.clearSearchAria}
                  className="focus-ring absolute right-2 top-1/2 flex h-5 w-5 -translate-y-1/2 items-center justify-center rounded-md text-muted-foreground hover:bg-secondary hover:text-foreground"
                >
                  <X className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                </button>
              )}
            </form>

            <button
              type="button"
              onClick={() => setManualReloadKey((k) => k + 1)}
              disabled={isLoading}
              aria-label={t.leaderboard.refreshAria}
              className="tactile-press focus-ring inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl border border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground disabled:opacity-50"
            >
              <RefreshCw
                className={`h-3.5 w-3.5 ${isLoading ? "animate-spin" : ""}`}
                strokeWidth={1.8}
                aria-hidden="true"
              />
            </button>
          </div>
        </div>

        {/* Status Row */}
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border/70 pt-2.5 text-[11px] text-muted-foreground">
          <div className="flex flex-wrap items-center gap-2">
            {searchValidationError ? (
              <span role="alert" className="font-medium text-red-600">
                {searchValidationError}
              </span>
            ) : (
              <span className="tabular-nums">
                {locale === "en" ? (
                  <>
                    <strong className="font-semibold text-foreground">{totalCount}</strong>{" "}
                    ranked developers
                  </>
                ) : (
                  <>
                    Toplam <strong className="font-semibold text-foreground">{totalCount}</strong>{" "}
                    sıralanan geliştirici
                  </>
                )}
              </span>
            )}
          </div>

          {hasFilters && (
            <button
              type="button"
              onClick={handleClearFilters}
              className="focus-ring font-medium text-emerald-700 hover:underline"
            >
              {t.leaderboard.clearSearchAria}
            </button>
          )}
        </div>
      </div>

      {/* Profile Inspection Error Banner */}
      {inspectError && (
        <div
          role="alert"
          className="flex items-center justify-between gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs text-red-800"
        >
          <span className="inline-flex items-center gap-2">
            <AlertCircle className="h-4 w-4 shrink-0 text-red-600" strokeWidth={1.75} aria-hidden="true" />
            <span>{inspectError}</span>
          </span>
          <button
            type="button"
            onClick={() => setInspectError(null)}
            aria-label={t.card.closeFullView}
            className="focus-ring rounded-md p-1 text-red-700 hover:bg-red-100"
          >
            <X className="h-3.5 w-3.5" aria-hidden="true" />
          </button>
        </div>
      )}

      {/* "Senin Sıran" Summary Strip for Active Real Scanned Profile */}
      {data?.myEntry && (
        <div className="surface-paper flex flex-wrap items-center justify-between gap-4 rounded-2xl border-emerald-600/30 bg-card px-4 py-3.5">
          <div className="flex flex-wrap items-center gap-3">
            <span className="inline-flex items-center rounded-lg bg-emerald-600 px-2.5 py-1 font-mono text-xs font-bold tabular-nums text-white">
              #{data.myEntry.rankPosition}
            </span>

            {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
            <img
              src={getGitHubAvatarUrl(data.myEntry.githubUsername, 72)}
              alt=""
              width={36}
              height={36}
              referrerPolicy="no-referrer"
              className="h-9 w-9 rounded-full object-cover ring-2 ring-emerald-600/25"
            />

            <div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-[11px] font-semibold uppercase tracking-wide text-emerald-700">
                  {t.leaderboard.youBadge}
                </span>
                <span className="font-mono text-sm font-semibold text-foreground">
                  @{data.myEntry.githubUsername}
                </span>
                <span
                  className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium ${
                    RANK_BADGE_STYLE[data.myEntry.characterRank.code].badge
                  }`}
                >
                  <span
                    aria-hidden="true"
                    className={`h-1.5 w-1.5 rounded-full ${
                      RANK_BADGE_STYLE[data.myEntry.characterRank.code].dot
                    }`}
                  />
                  {locale === "en"
                    ? data.myEntry.characterRank.titleEn
                    : data.myEntry.characterRank.titleTr}
                </span>
              </div>
              <p className="mt-0.5 text-xs text-muted-foreground tabular-nums">
                Lv. {data.myEntry.level} · {data.myEntry.unlockedNodesCount}/
                {data.myEntry.totalNodesCount} {t.leaderboard.tableHeaders.skills.toLowerCase()} ·{" "}
                <strong className="font-mono font-semibold text-foreground">
                  {formatNumber(data.myEntry.totalXp)} XP
                </strong>
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={() => handleInspect(data.myEntry!.githubUsername, "tree")}
              className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-3 py-1 text-xs font-medium text-foreground hover:bg-secondary"
            >
              <span>{t.tabs.skillTree}</span>
              <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            </button>
            <button
              type="button"
              onClick={() => handleInspect(data.myEntry!.githubUsername, "card")}
              className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1.5 rounded-lg bg-[#16181D] px-3 py-1 text-xs font-medium text-white hover:bg-[#2A2E37]"
            >
              <Cpu className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
              <span>{t.leaderboard.inspectCard}</span>
            </button>
          </div>
        </div>
      )}

      {/* Loading State */}
      {isLoading && <LeaderboardSkeleton label={t.leaderboard.loadingLabel} />}

      {/* Error Recovery State */}
      {!isLoading && errorMessage && (
        <div
          role="alert"
          className="surface-paper flex flex-col items-center justify-center gap-3 rounded-2xl bg-card p-10 text-center"
        >
          <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-red-50 text-red-600">
            <AlertCircle className="h-5 w-5" strokeWidth={1.75} aria-hidden="true" />
          </span>
          <div className="space-y-1 max-w-md">
            <p className="font-display text-base font-bold text-foreground">
              {t.leaderboard.errorTitle}
            </p>
            <p className="text-xs text-muted-foreground">{errorMessage}</p>
          </div>
          <button
            type="button"
            onClick={() => setManualReloadKey((k) => k + 1)}
            className="tactile-press focus-ring inline-flex min-h-[36px] items-center gap-1.5 rounded-xl bg-[#16181D] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#2A2E37]"
          >
            <RefreshCw className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
            <span>{t.leaderboard.retry}</span>
          </button>
        </div>
      )}

      {/* Empty State */}
      {!isLoading && !errorMessage && entries.length === 0 && (
        <div className="surface-paper flex flex-col items-center justify-center gap-3 rounded-2xl bg-card p-12 text-center">
          <span className="flex h-11 w-11 items-center justify-center rounded-2xl border border-border bg-[#F6F5F0] text-muted-foreground">
            <Trophy className="h-5 w-5" strokeWidth={1.75} aria-hidden="true" />
          </span>
          <div className="space-y-1 max-w-sm">
            <p className="font-display text-base font-bold text-foreground">
              {t.leaderboard.emptyTitle}
            </p>
            <p className="text-xs leading-relaxed text-muted-foreground">
              {t.leaderboard.emptyBody}
            </p>
          </div>
          {hasFilters ? (
            <button
              type="button"
              onClick={handleClearFilters}
              className="tactile-press focus-ring inline-flex min-h-[36px] items-center rounded-xl border border-border bg-[#F6F5F0] px-4 py-1.5 text-xs font-semibold text-foreground hover:bg-secondary"
            >
              {t.leaderboard.clearSearchAria}
            </button>
          ) : onFocusScanInput ? (
            <button
              type="button"
              onClick={onFocusScanInput}
              className="tactile-press focus-ring inline-flex min-h-[36px] items-center rounded-xl bg-[#16181D] px-4 py-1.5 text-xs font-semibold text-white hover:bg-[#2A2E37]"
            >
              {t.leaderboard.scanPromptBtn}
            </button>
          ) : null}
        </div>
      )}

      {/* Top 3 Podium Cards — styled by each developer's own characterRank + calm shimmer */}
      {showPodium && podiumEntries.length > 0 && (
        <div className="grid grid-cols-1 items-end gap-4 md:grid-cols-3">
          {podiumEntries.map((entry, idx) => {
            const place = (idx + 1) as 1 | 2 | 3;
            const rankAccent = RANK_PODIUM_ACCENT[entry.characterRank.code];
            const rankBadge = RANK_BADGE_STYLE[entry.characterRank.code];
            const skillPct =
              entry.totalNodesCount > 0
                ? Math.round((entry.unlockedNodesCount / entry.totalNodesCount) * 100)
                : 0;
            const isLoadingThis = inspectingUser === entry.githubUsername;
            const isCurrentUser =
              canonicalActiveUser !== null &&
              entry.canonicalUsername === canonicalActiveUser;

            const orderClass =
              podiumEntries.length === 3
                ? place === 1
                  ? "md:order-2 md:-translate-y-1.5"
                  : place === 2
                    ? "md:order-1"
                    : "md:order-3"
                : "";

            return (
              <div
                key={entry.canonicalUsername}
                className={`group relative overflow-hidden rounded-2xl border bg-card shadow-[0_1px_2px_rgba(20,18,14,0.04)] transition-all duration-200 hover:-translate-y-0.5 hover:shadow-md ${rankAccent.cardBorder} ${orderClass} ${
                  isCurrentUser ? "ring-1 ring-emerald-600/40" : ""
                }`}
              >
                {/* Flowing Rank-Colored Top Hairline Accent */}
                <div
                  aria-hidden="true"
                  className={`podium-rank-bar h-1.5 w-full bg-gradient-to-r ${rankAccent.barGradient}`}
                />

                {/* Soft Breathing Rank Aura near top edge */}
                <div
                  aria-hidden="true"
                  className="podium-rank-aura pointer-events-none absolute inset-x-0 top-0 h-20"
                  style={{
                    background: `radial-gradient(ellipse 80% 70% at 50% 0%, ${rankAccent.auraColor}, transparent 75%)`,
                  }}
                />

                <div className="relative z-10 p-5 space-y-4">
                  <div className="flex items-center justify-between gap-2">
                    {/* Neutral #1 / #2 / #3 Rank Badge */}
                    <span
                      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 font-mono text-xs font-bold tabular-nums ${getNeutralRankBadgeClass(
                        entry.rankPosition
                      )}`}
                    >
                      #{entry.rankPosition}
                    </span>

                    {/* Own CharacterRank Badge */}
                    <span
                      className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-medium ${rankBadge.badge}`}
                    >
                      <span
                        aria-hidden="true"
                        className={`h-1.5 w-1.5 rounded-full ${rankBadge.dot}`}
                      />
                      <span>
                        {locale === "en"
                          ? entry.characterRank.titleEn
                          : entry.characterRank.titleTr}
                      </span>
                    </span>
                  </div>

                  {/* Clickable User Identity */}
                  <button
                    type="button"
                    onClick={() => handleInspect(entry.githubUsername, "tree")}
                    disabled={isLoadingThis}
                    className="focus-ring flex w-full items-center gap-3 rounded-xl text-left"
                  >
                    {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                    <img
                      src={getGitHubAvatarUrl(entry.githubUsername, 88)}
                      alt=""
                      width={44}
                      height={44}
                      referrerPolicy="no-referrer"
                      className={`h-11 w-11 shrink-0 rounded-full object-cover ring-2 ${rankAccent.ring}`}
                    />
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-1.5">
                        <span className="truncate font-mono text-sm font-bold text-foreground group-hover:text-emerald-700 transition-colors">
                          @{entry.githubUsername}
                        </span>
                        {isCurrentUser && (
                          <span className="rounded bg-emerald-50 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-700">
                            {t.leaderboard.youBadge}
                          </span>
                        )}
                      </div>
                      <p className="mt-0.5 text-xs text-muted-foreground tabular-nums">
                        {t.skillTree.levelLabel(entry.level)} · {t.leaderboard.tableHeaders.depth}: {entry.depthScore ?? 0}/100 · {entry.publicReposCount ?? entry.scannedReposCount} repo
                      </p>
                    </div>
                  </button>

                  {/* Skill Mastery Bar */}
                  <div className="space-y-1.5">
                    <div className="flex items-center justify-between text-[11px] text-muted-foreground tabular-nums">
                      <span>{t.leaderboard.tableHeaders.skills}</span>
                      <span className="font-mono font-medium text-foreground">
                        {entry.unlockedNodesCount}/{entry.totalNodesCount} ({skillPct}%)
                      </span>
                    </div>
                    <div
                      aria-hidden="true"
                      className="h-1.5 w-full overflow-hidden rounded-full bg-secondary"
                    >
                      <div
                        className="h-full rounded-full bg-emerald-600/80"
                        style={{ width: `${skillPct}%` }}
                      />
                    </div>
                  </div>

                  {/* Footer XP + Actions */}
                  <div className="flex items-center justify-between gap-2 border-t border-border pt-3">
                    <span className="font-mono text-base font-bold tabular-nums text-foreground">
                      {formatNumber(entry.totalXp)}{" "}
                      <span className="text-xs font-medium text-muted-foreground">XP</span>
                    </span>

                    <div className="flex items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() => handleInspect(entry.githubUsername, "card")}
                        disabled={isLoadingThis}
                        aria-label={`@${entry.githubUsername} ${t.leaderboard.inspectCard}`}
                        title={t.leaderboard.inspectCard}
                        className="tactile-press focus-ring inline-flex h-8 w-8 items-center justify-center rounded-lg border border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground disabled:opacity-50"
                      >
                        <Cpu className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                      </button>
                      <button
                        type="button"
                        onClick={() => handleInspect(entry.githubUsername, "tree")}
                        disabled={isLoadingThis}
                        className="tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary disabled:opacity-50"
                      >
                        {isLoadingThis ? (
                          <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden="true" />
                        ) : (
                          <>
                            <span>{t.leaderboard.tableHeaders.actions}</span>
                            <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                          </>
                        )}
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Full Ranked Table + Pagination */}
      {!isLoading && !errorMessage && entries.length > 0 && (
        <div className="surface-paper w-full min-w-0 max-w-full overflow-hidden rounded-2xl bg-card">
          <div className="w-full max-w-full overflow-x-auto">
            <table className="w-full border-collapse text-left text-xs">
              <thead>
                <tr className="border-b border-border bg-[#F6F5F0]/90 text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                  <th scope="col" className="w-12 px-2.5 py-3 sm:w-16 sm:px-4">
                    {t.leaderboard.tableHeaders.rank}
                  </th>
                  <th scope="col" className="px-2.5 py-3 sm:px-4">
                    {t.leaderboard.tableHeaders.developer}
                  </th>
                  <th scope="col" className="hidden px-4 py-3 sm:table-cell">
                    {t.leaderboard.tableHeaders.tier}
                  </th>
                  <th scope="col" className="hidden px-3 py-3 text-right sm:table-cell">
                    Lv.
                  </th>
                  <th scope="col" className="hidden px-4 py-3 sm:table-cell">
                    {t.leaderboard.tableHeaders.skills}
                  </th>
                  <th scope="col" className="hidden px-3 py-3 text-right sm:table-cell">
                    {t.leaderboard.tableHeaders.depth}
                  </th>
                  <th scope="col" className="hidden px-3 py-3 text-right md:table-cell">
                    Repo
                  </th>
                  <th scope="col" className="px-4 py-3 text-right">
                    XP
                  </th>
                  <th scope="col" className="hidden px-4 py-3 text-right lg:table-cell">
                    {locale === "en" ? "Last Scan" : "Son Tarama"}
                  </th>
                  <th scope="col" className="w-12 px-3 py-3">
                    <span className="sr-only">{t.leaderboard.tableHeaders.actions}</span>
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-border/80">
                {entries.map((entry) => {
                  const rankBadge = RANK_BADGE_STYLE[entry.characterRank.code];
                  const skillPct =
                    entry.totalNodesCount > 0
                      ? Math.round((entry.unlockedNodesCount / entry.totalNodesCount) * 100)
                      : 0;
                  const isCurrentUser =
                    canonicalActiveUser !== null &&
                    entry.canonicalUsername === canonicalActiveUser;
                  const isLoadingThis = inspectingUser === entry.githubUsername;
                  const isTopThree = entry.rankPosition <= 3;

                  return (
                    <tr
                      key={entry.canonicalUsername}
                      onClick={() => handleInspect(entry.githubUsername, "tree")}
                      className={`group cursor-pointer transition-colors hover:bg-[#F6F5F0] ${
                        isCurrentUser ? "bg-emerald-50/45" : ""
                      }`}
                    >
                      <td className="px-2.5 py-3 font-mono font-bold tabular-nums sm:px-4">
                        {isTopThree ? (
                          <span
                            className={`inline-flex items-center justify-center rounded-md border px-2 py-0.5 text-[11px] ${getNeutralRankBadgeClass(
                              entry.rankPosition
                            )}`}
                          >
                            #{entry.rankPosition}
                          </span>
                        ) : (
                          <span className="text-muted-foreground">#{entry.rankPosition}</span>
                        )}
                      </td>

                      <td className="px-2.5 py-3 sm:px-4">
                        <div className="flex min-w-0 items-center gap-2 sm:gap-2.5">
                          {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                          <img
                            src={getGitHubAvatarUrl(entry.githubUsername, 64)}
                            alt=""
                            width={30}
                            height={30}
                            referrerPolicy="no-referrer"
                            className="h-7 w-7 shrink-0 rounded-full object-cover ring-1 ring-black/10"
                          />
                          <div className="min-w-0">
                            <div className="flex min-w-0 items-center gap-1.5">
                              <span className="max-w-[130px] truncate font-mono text-xs font-semibold text-foreground transition-colors group-hover:text-emerald-700 sm:max-w-none">
                                @{entry.githubUsername}
                              </span>
                              {isCurrentUser && (
                                <span className="shrink-0 rounded bg-emerald-100/90 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-800">
                                  {t.leaderboard.youBadge}
                                </span>
                              )}
                            </div>
                            <div className="mt-0.5 flex items-center gap-1.5 text-[10px] text-muted-foreground tabular-nums sm:hidden">
                              <span>Lv. {entry.level}</span>
                              <span>·</span>
                              <span className="truncate">
                                {locale === "en"
                                  ? entry.characterRank.titleEn
                                  : entry.characterRank.titleTr}
                              </span>
                            </div>
                          </div>
                        </div>
                      </td>

                      <td className="hidden px-4 py-3 sm:table-cell">
                        <span
                          className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-full border px-2 py-0.5 text-[11px] font-medium ${rankBadge.badge}`}
                        >
                          <span
                            aria-hidden="true"
                            className={`h-1.5 w-1.5 rounded-full ${rankBadge.dot}`}
                          />
                          <span>
                            {locale === "en"
                              ? entry.characterRank.titleEn
                              : entry.characterRank.titleTr}
                          </span>
                        </span>
                      </td>

                      <td className="hidden px-3 py-3 text-right font-mono font-semibold tabular-nums text-foreground sm:table-cell">
                        {entry.level}
                      </td>

                      <td className="hidden px-4 py-3 sm:table-cell">
                        <div className="flex items-center gap-2">
                          <div
                            aria-hidden="true"
                            className="h-1.5 w-16 overflow-hidden rounded-full bg-secondary"
                          >
                            <div
                              className="h-full rounded-full bg-emerald-600/75"
                              style={{ width: `${skillPct}%` }}
                            />
                          </div>
                          <span className="font-mono text-[11px] tabular-nums text-muted-foreground">
                            {entry.unlockedNodesCount}/{entry.totalNodesCount}
                          </span>
                        </div>
                      </td>

                      <td className="hidden px-3 py-3 text-right font-mono font-semibold tabular-nums text-foreground sm:table-cell">
                        {entry.depthScore ?? 0}
                        <span className="text-[10px] font-normal text-muted-foreground">/100</span>
                      </td>

                      <td
                        title={
                          (entry.publicReposCount ?? 0) > entry.scannedReposCount
                            ? `${entry.publicReposCount} total (${entry.scannedReposCount} deep scanned)`
                            : undefined
                        }
                        className="hidden px-3 py-3 text-right font-mono tabular-nums text-muted-foreground md:table-cell"
                      >
                        {entry.publicReposCount ?? entry.scannedReposCount}
                      </td>

                      <td className="px-2.5 py-3 text-right font-mono text-xs font-bold tabular-nums text-foreground sm:px-4">
                        {formatNumber(entry.totalXp)}
                      </td>

                      <td className="hidden px-4 py-3 text-right text-[11px] tabular-nums text-muted-foreground lg:table-cell">
                        {formatLastScanned(entry.lastScannedAt, locale)}
                      </td>

                      <td className="px-2 py-3 text-right sm:px-3">
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            handleInspect(entry.githubUsername, "tree");
                          }}
                          disabled={isLoadingThis}
                          aria-label={`@${entry.githubUsername} profilini incele`}
                          className="focus-ring inline-flex h-7 w-7 items-center justify-center rounded-lg text-muted-foreground transition-colors group-hover:bg-secondary group-hover:text-foreground"
                        >
                          {isLoadingThis ? (
                            <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden="true" />
                          ) : (
                            <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.8} aria-hidden="true" />
                          )}
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          {/* Pagination Bar */}
          <div className="flex flex-wrap items-center justify-between gap-3 border-t border-border bg-[#F6F5F0]/60 px-4 py-3 text-xs text-muted-foreground">
            <span className="tabular-nums">
              {t.leaderboard.paginationInfo(
                page + 1,
                totalPages,
                formatNumber(totalCount)
              )}
            </span>

            <div className="flex items-center gap-1.5">
              <button
                type="button"
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                disabled={page === 0 || isLoading}
                className="tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1 rounded-lg border border-border bg-card px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary disabled:pointer-events-none disabled:opacity-45"
              >
                <ChevronLeft className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                <span>{t.leaderboard.prevPage}</span>
              </button>
              <button
                type="button"
                onClick={() => setPage((p) => p + 1)}
                disabled={!data?.hasNext || isLoading}
                className="tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1 rounded-lg border border-border bg-card px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary disabled:pointer-events-none disabled:opacity-45"
              >
                <span>{t.leaderboard.nextPage}</span>
                <ChevronRight className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
