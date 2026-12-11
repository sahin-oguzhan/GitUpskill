"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import {
  AlertCircle,
  ArrowLeftRight,
  CheckCircle2,
  Crown,
  GitCompareArrows,
  Loader2,
  Search,
  Sparkles,
  Trophy,
  X,
} from "lucide-react";
import {
  ApiClientError,
  fetchPublicGitUpskill,
  runPublicScan,
} from "@/lib/api-client";
import { getGitHubAvatarUrl } from "@/lib/avatar-fetcher";
import { computeDeveloperComparison } from "@/lib/compare-and-delta";
import { validateGitHubUsername } from "@/lib/github-username";
import { useI18n } from "@/lib/i18n";
import { SkillLogo } from "@/lib/skill-icons";
import type {
  CharacterRankCode,
  GitUpskillSnapshotResponse,
} from "@/lib/gitupskill-types";

interface ComparePanelProps {
  leftSnapshot: GitUpskillSnapshotResponse | null;
  rightSnapshot: GitUpskillSnapshotResponse | null;
  onSelectRightSnapshot: (snapshot: GitUpskillSnapshotResponse | null) => void;
  onFocusScanInput?: () => void;
}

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

function CompareSkeleton({ label }: { label: string }) {
  return (
    <div className="space-y-4" aria-busy="true" aria-label={label}>
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
        {[0, 1].map((idx) => (
          <div
            key={idx}
            className="quest-skeleton-card surface-paper relative rounded-2xl bg-card p-5 space-y-3"
          >
            <div className="flex items-center gap-3">
              <div className="h-12 w-12 rounded-full bg-[#E4E2D9]/90" />
              <div className="space-y-1.5 flex-1">
                <div className="h-4 w-32 rounded bg-[#E4E2D9]/90" />
                <div className="h-3 w-20 rounded bg-[#EAE8E1]/80" />
              </div>
            </div>
            <div className="h-4 w-full rounded bg-[#EAE8E1]/70" />
          </div>
        ))}
      </div>
      <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
        {[0, 1, 2, 3].map((row) => (
          <div key={row} className="h-6 w-full rounded bg-[#EAE8E1]/75" />
        ))}
      </div>
    </div>
  );
}

export function ComparePanel({
  leftSnapshot,
  rightSnapshot,
  onSelectRightSnapshot,
  onFocusScanInput,
}: ComparePanelProps) {
  const { locale, t, formatNumber } = useI18n();
  const [rightInput, setRightInput] = useState(
    rightSnapshot?.githubUsername ?? ""
  );
  const [inputError, setInputError] = useState<string | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [isLoadingRight, setIsLoadingRight] = useState(false);
  const [isAnalyzing, setIsAnalyzing] = useState(false);
  const [analysisStep, setAnalysisStep] = useState(0);
  const [winnerRevealed, setWinnerRevealed] = useState(false);

  const inputRef = useRef<HTMLInputElement>(null);
  const stageRef = useRef<HTMLDivElement>(null);
  const resultsTopRef = useRef<HTMLDivElement>(null);
  const lastAnalyzedPairRef = useRef<string | null>(null);

  const pairSignature =
    leftSnapshot && rightSnapshot
      ? `${leftSnapshot.canonicalUsername}:${rightSnapshot.canonicalUsername}:${rightSnapshot.snapshotId}`
      : null;

  useEffect(() => {
    if (rightSnapshot) {
      setRightInput(rightSnapshot.githubUsername);
      setLoadError(null);
      setInputError(null);
    }
  }, [rightSnapshot]);

  useEffect(() => {
    if (!pairSignature) {
      lastAnalyzedPairRef.current = null;
      setIsAnalyzing(false);
      setAnalysisStep(0);
      setWinnerRevealed(false);
      return;
    }

    if (lastAnalyzedPairRef.current === pairSignature) {
      return;
    }

    const prefersReduced =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    if (prefersReduced) {
      lastAnalyzedPairRef.current = pairSignature;
      setIsAnalyzing(false);
      setWinnerRevealed(true);
      window.requestAnimationFrame(() => {
        stageRef.current?.scrollIntoView({ behavior: "auto", block: "start" });
      });
      return;
    }

    setIsAnalyzing(true);
    setAnalysisStep(0);
    setWinnerRevealed(false);

    // Scroll cleanly to the analysis card when duel begins
    const scrollIntroTimer = window.setTimeout(() => {
      stageRef.current?.scrollIntoView({ behavior: "smooth", block: "center" });
    }, 60);

    const step1Timer = window.setTimeout(() => setAnalysisStep(1), 520);
    const step2Timer = window.setTimeout(() => setAnalysisStep(2), 1040);
    const doneTimer = window.setTimeout(() => {
      // Mark pair analyzed only when timers complete so React StrictMode remounts do not get stuck at 1/3
      lastAnalyzedPairRef.current = pairSignature;
      setIsAnalyzing(false);
    }, 1580);

    return () => {
      window.clearTimeout(scrollIntroTimer);
      window.clearTimeout(step1Timer);
      window.clearTimeout(step2Timer);
      window.clearTimeout(doneTimer);
    };
  }, [pairSignature]);

  // Once results appear, scroll to align summary cards + category bars and wait for bar fill before crowning the winner
  useEffect(() => {
    if (isAnalyzing || !rightSnapshot) {
      return;
    }

    const prefersReduced =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    if (prefersReduced) {
      setWinnerRevealed(true);
      return;
    }

    const scrollResultsTimer = window.setTimeout(() => {
      resultsTopRef.current?.scrollIntoView({
        behavior: "smooth",
        block: "start",
      });
    }, 80);

    // Last category bar finishes at ~200ms + (5 * 60ms) + 1650ms ≈ 2150ms
    const winnerTimer = window.setTimeout(() => {
      setWinnerRevealed(true);
    }, 2050);

    return () => {
      window.clearTimeout(scrollResultsTimer);
      window.clearTimeout(winnerTimer);
    };
  }, [isAnalyzing, rightSnapshot, pairSignature]);

  const loadTargetUser = async (rawHandle: string) => {
    setLoadError(null);
    const validation = validateGitHubUsername(rawHandle, locale);
    if (!validation.valid || !validation.value) {
      setInputError(validation.error ?? t.hero.invalidUsername);
      inputRef.current?.focus();
      return;
    }
    setInputError(null);
    const username = validation.value;

    setIsLoadingRight(true);
    try {
      // Try cached public tree first; if not yet scanned (404), run a fresh public scan
      try {
        const cached = await fetchPublicGitUpskill(username);
        onSelectRightSnapshot(cached);
      } catch (err) {
        if (err instanceof ApiClientError && err.status === 404) {
          const scanned = await runPublicScan(username);
          onSelectRightSnapshot(scanned);
        } else {
          throw err;
        }
      }
    } catch (err) {
      if (err instanceof ApiClientError) {
        const retryHint = err.retryAfterSeconds
          ? t.hero.retryAfter(err.retryAfterSeconds)
          : "";
        setLoadError(`${err.title}: ${err.message}${retryHint}`);
      } else {
        setLoadError(t.compare.scanErrorFallback);
      }
    } finally {
      setIsLoadingRight(false);
    }
  };

  const handleSubmit = (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    loadTargetUser(rightInput);
  };

  const comparison = useMemo(() => {
    if (!leftSnapshot || !rightSnapshot) return null;
    return computeDeveloperComparison(leftSnapshot, rightSnapshot);
  }, [leftSnapshot, rightSnapshot]);

  if (!leftSnapshot) {
    return (
      <section aria-label={t.compare.heading} className="space-y-5">
        <div className="surface-paper flex flex-col items-center justify-center gap-3 rounded-2xl bg-card p-10 text-center">
          <span className="flex h-11 w-11 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700">
            <GitCompareArrows className="h-5 w-5" strokeWidth={1.75} aria-hidden="true" />
          </span>
          <div className="max-w-md space-y-1">
            <h2 className="font-display text-base font-bold text-foreground">
              {t.compare.noLeftTitle}
            </h2>
            <p className="text-xs leading-relaxed text-muted-foreground">
              {t.compare.noLeftBody}
            </p>
          </div>
          {onFocusScanInput && (
            <button
              type="button"
              onClick={onFocusScanInput}
              className="tactile-press focus-ring mt-1 inline-flex min-h-[38px] items-center gap-1.5 rounded-xl bg-[#16181D] px-4 py-2 text-xs font-semibold text-white hover:bg-[#2A2E37]"
            >
              <Search className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
              <span>{t.compare.scanLeftBtn}</span>
            </button>
          )}
        </div>
      </section>
    );
  }

  const leftBadge = RANK_BADGE_STYLE[leftSnapshot.characterRank.code];
  const rightBadge = rightSnapshot
    ? RANK_BADGE_STYLE[rightSnapshot.characterRank.code]
    : null;

  const sameUserWarning =
    rightSnapshot !== null &&
    leftSnapshot.canonicalUsername === rightSnapshot.canonicalUsername;

  return (
    <section aria-label={t.compare.heading} className="space-y-5">
      {/* Top Selection Bar */}
      <div className="surface-paper rounded-2xl bg-card p-4 sm:p-5 space-y-4">
        <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <GitCompareArrows
                className="h-4 w-4 text-emerald-700"
                strokeWidth={1.9}
                aria-hidden="true"
              />
              <h2 className="font-display text-base font-bold text-foreground">
                {t.compare.heading} (@{leftSnapshot.githubUsername} vs @…)
              </h2>
            </div>
            <p className="text-xs text-muted-foreground">
              {t.compare.subtitle}
            </p>
          </div>

          {/* Target @userB Search Form */}
          <form
            onSubmit={handleSubmit}
            noValidate
            className="w-full max-w-md space-y-1.5 lg:shrink-0"
          >
            <label htmlFor="compare-target-input" className="sr-only">
              {t.compare.rightLabel}
            </label>
            <div className="flex items-center gap-2 rounded-xl border border-input bg-[#F6F5F0] p-1.5 focus-within:border-emerald-600 focus-within:bg-card focus-within:ring-2 focus-within:ring-emerald-600/15">
              <span
                aria-hidden="true"
                className="shrink-0 whitespace-nowrap pl-2 font-mono text-xs text-muted-foreground"
              >
                vs @
              </span>
              <input
                ref={inputRef}
                id="compare-target-input"
                type="text"
                value={rightInput}
                onChange={(e) => {
                  setRightInput(e.target.value);
                  if (inputError) setInputError(null);
                }}
                spellCheck={false}
                autoComplete="off"
                placeholder={t.compare.searchPlaceholder}
                aria-invalid={Boolean(inputError)}
                className="min-h-[34px] w-full bg-transparent text-base text-foreground placeholder:text-muted-foreground/75 focus:outline-none sm:text-sm"
              />
              {rightSnapshot && (
                <button
                  type="button"
                  onClick={() => {
                    onSelectRightSnapshot(null);
                    setRightInput("");
                    setLoadError(null);
                  }}
                  aria-label={t.compare.clearOpponent}
                  className="focus-ring rounded-md p-1 text-muted-foreground hover:bg-secondary hover:text-foreground"
                >
                  <X className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                </button>
              )}
              <button
                type="submit"
                disabled={isLoadingRight}
                className="tactile-press focus-ring inline-flex min-h-[34px] shrink-0 items-center gap-1.5 rounded-lg bg-[#16181D] px-3.5 text-xs font-semibold text-white hover:bg-[#2A2E37] disabled:opacity-60"
              >
                {isLoadingRight ? (
                  <>
                    <Loader2 className="h-3.5 w-3.5 animate-spin" aria-hidden="true" />
                    <span>{t.hero.scanning}</span>
                  </>
                ) : (
                  <>
                    <Search className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                    <span>{t.compare.scanAndCompare}</span>
                  </>
                )}
              </button>
            </div>
            {inputError && (
              <p role="alert" className="text-xs font-medium text-red-600">
                {inputError}
              </p>
            )}
          </form>
        </div>
      </div>

      {/* Error Recovery Banner */}
      {loadError && (
        <div
          role="alert"
          className="flex flex-wrap items-center justify-between gap-2 rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-xs text-red-800"
        >
          <span className="inline-flex items-center gap-2">
            <AlertCircle className="h-4 w-4 shrink-0 text-red-600" strokeWidth={1.75} aria-hidden="true" />
            <span>{loadError}</span>
          </span>
          <button
            type="button"
            onClick={() => setLoadError(null)}
            className="focus-ring rounded-md px-2 py-1 font-medium text-red-700 hover:bg-red-100"
          >
            Kapat
          </button>
        </div>
      )}

      {/* Scroll anchor for centering analysis & results */}
      <div ref={stageRef} className="scroll-mt-6 space-y-5">
        {/* Loading State */}
        {isLoadingRight && <CompareSkeleton label={t.compare.loadingAria} />}

        {/* 1580ms Compare Analysis Intro Screen */}
        {!isLoadingRight && rightSnapshot && isAnalyzing && (
          <div
            key={pairSignature}
            role="status"
            aria-live="polite"
            className="surface-paper rounded-2xl bg-card px-6 py-10 text-center space-y-5"
          >
          <div className="flex items-center justify-center gap-4 sm:gap-7">
            <div className="flex flex-col items-center gap-1.5">
              {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
              <img
                src={getGitHubAvatarUrl(leftSnapshot.githubUsername, 96)}
                alt=""
                width={52}
                height={52}
                referrerPolicy="no-referrer"
                className="h-12 w-12 rounded-full object-cover ring-2 ring-emerald-600/45 sm:h-14 sm:w-14"
              />
              <span className="font-mono text-xs font-semibold text-foreground">
                @{leftSnapshot.githubUsername}
              </span>
            </div>

            <span className="compare-vs-pulse inline-flex h-10 w-10 items-center justify-center rounded-full border border-emerald-500/40 bg-emerald-50 font-display text-xs font-bold text-emerald-900">
              VS
            </span>

            <div className="flex flex-col items-center gap-1.5">
              {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
              <img
                src={getGitHubAvatarUrl(rightSnapshot.githubUsername, 96)}
                alt=""
                width={52}
                height={52}
                referrerPolicy="no-referrer"
                className="h-12 w-12 rounded-full object-cover ring-2 ring-blue-600/45 sm:h-14 sm:w-14"
              />
              <span className="font-mono text-xs font-semibold text-foreground">
                @{rightSnapshot.githubUsername}
              </span>
            </div>
          </div>

          <div className="mx-auto max-w-sm space-y-2.5">
            <div
              aria-hidden="true"
              className="h-1.5 w-full overflow-hidden rounded-full bg-secondary"
            >
              <div className="compare-progress-fill h-full rounded-full bg-gradient-to-r from-emerald-600 via-teal-500 to-blue-600" />
            </div>
            <div className="flex items-center justify-center gap-2 min-h-[20px]">
              <span className="rounded bg-secondary px-1.5 py-0.5 font-mono text-[10px] font-semibold tabular-nums text-muted-foreground">
                {analysisStep + 1}/{t.compare.analysisSteps.length}
              </span>
              <p
                key={analysisStep}
                className="compare-step-enter text-xs font-medium text-muted-foreground"
              >
                {t.compare.analysisSteps[analysisStep]}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Empty State when @userB not chosen yet */}
      {!isLoadingRight && !rightSnapshot && (
        <div className="surface-paper flex flex-col items-center justify-center gap-3 rounded-2xl bg-card p-10 text-center">
          <span className="flex h-11 w-11 items-center justify-center rounded-2xl border border-border bg-[#F6F5F0] text-emerald-700">
            <ArrowLeftRight className="h-5 w-5" strokeWidth={1.8} aria-hidden="true" />
          </span>
          <div className="max-w-md space-y-1">
            <p className="font-display text-base font-bold text-foreground">
              {t.compare.emptyTitle}
            </p>
            <p className="text-xs leading-relaxed text-muted-foreground">
              {t.compare.emptyBody}
            </p>
          </div>
        </div>
      )}

      {/* Full Side-by-Side Comparison */}
      {!isLoadingRight && !isAnalyzing && rightSnapshot && comparison && rightBadge && (() => {
        const leftWins = winnerRevealed && comparison.xpDiff > 0;
        const rightWins = winnerRevealed && comparison.xpDiff < 0;
        const isTie = winnerRevealed && comparison.xpDiff === 0;

        return (
        <div ref={resultsTopRef} className="compare-result-enter scroll-mt-5 space-y-5">
          {sameUserWarning && (
            <div className="rounded-xl border border-amber-300/70 bg-amber-50/80 px-4 py-2 text-xs text-amber-900">
              {locale === "en"
                ? "You are comparing the same username; pick a different developer to see skill differences."
                : "Aynı kullanıcı adını karşılaştırıyorsunuz; farklı bir geliştirici seçerek yetenek farklarını görebilirsiniz."}
            </div>
          )}

          {/* Top Summary Cards + Center Diff Strip (consistent Golden-Amber Winner styling) */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-[1fr_auto_1fr] lg:items-stretch">
            {/* Left Developer Card (@userA) */}
            <div
              className={`relative flex flex-col justify-between overflow-hidden rounded-2xl border bg-card transition-all ${
                leftWins
                  ? "border-amber-400/85 shadow-[0_12px_30px_-12px_rgba(217,119,6,0.3)]"
                  : rightWins
                    ? "border-border opacity-90 shadow-[0_1px_2px_rgba(20,18,14,0.04)]"
                    : "border-border shadow-[0_1px_2px_rgba(20,18,14,0.04)]"
              }`}
            >
              {leftWins && (
                <div
                  aria-hidden="true"
                  className="h-1.5 w-full bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500"
                />
              )}
              <div className="flex flex-1 flex-col justify-between p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex min-w-0 items-center gap-3">
                    {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                    <img
                      src={getGitHubAvatarUrl(leftSnapshot.githubUsername, 88)}
                      alt=""
                      width={46}
                      height={46}
                      referrerPolicy="no-referrer"
                      className={`h-11 w-11 shrink-0 rounded-full object-cover ring-2 ${
                        leftWins ? "ring-amber-400" : "ring-border"
                      }`}
                    />
                    <div className="min-w-0">
                      <span className="inline-flex items-center gap-1.5 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
                        <span aria-hidden="true" className="h-1.5 w-1.5 rounded-full bg-emerald-600" />
                        <span>{t.compare.leftLabel}</span>
                      </span>
                      <p className="truncate font-mono text-sm font-bold text-foreground">
                        @{leftSnapshot.githubUsername}
                      </p>
                    </div>
                  </div>
                  <div className="flex shrink-0 flex-col items-end gap-1">
                    {leftWins && (
                      <span className="compare-winner-pop inline-flex items-center gap-1 rounded-full bg-amber-500 px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wide text-white shadow-xs">
                        <Crown className="h-3 w-3" strokeWidth={2.2} aria-hidden="true" />
                        <span>{t.compare.winnerBadge}</span>
                      </span>
                    )}
                    <span
                      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${leftBadge.badge}`}
                    >
                      <span aria-hidden="true" className={`h-1.5 w-1.5 rounded-full ${leftBadge.dot}`} />
                      <span>
                        {locale === "en"
                          ? leftSnapshot.characterRank.titleEn
                          : leftSnapshot.characterRank.titleTr}
                      </span>
                    </span>
                  </div>
                </div>

                <div
                  className={`grid grid-cols-4 gap-2 rounded-xl border p-3 text-center ${
                    leftWins
                      ? "border-amber-200/85 bg-amber-50/45"
                      : "border-border bg-[#F6F5F0]"
                  }`}
                >
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.leaderboard.tableHeaders.xp}
                    </p>
                    <p
                      className={`mt-0.5 font-mono text-sm font-bold tabular-nums ${
                        leftWins ? "text-amber-700" : "text-foreground"
                      }`}
                    >
                      {formatNumber(leftSnapshot.totalXp)}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.leaderboard.tableHeaders.level}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {leftSnapshot.level}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.compare.breadthAxisLabel}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {leftSnapshot.unlockedNodesCount}/{leftSnapshot.totalNodesCount}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.compare.depthAxisLabel}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {leftSnapshot.depthScore ?? 0}
                      <span className="text-[10px] font-normal text-muted-foreground">/100</span>
                    </p>
                  </div>
                </div>
                <p className="text-[11px] text-muted-foreground tabular-nums">
                  {t.compare.reposSummary(
                    leftSnapshot.publicReposCount ?? leftSnapshot.scannedRepositories.length,
                    leftSnapshot.scannedRepositories.length
                  )}
                </p>
              </div>
            </div>

            {/* Center VS + Duel Result Pill */}
            <div className="flex flex-row items-center justify-center gap-3 lg:flex-col lg:px-2">
              <span className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-border bg-card font-display text-xs font-bold text-foreground shadow-xs">
                VS
              </span>
              <div className="surface-paper rounded-xl bg-card px-3.5 py-2 text-center min-w-[140px]">
                <p className="text-[10px] font-medium uppercase tracking-wider text-muted-foreground">
                  {locale === "en" ? "Duel Result" : "Düello Sonucu"}
                </p>
                {!winnerRevealed ? (
                  <p className="mt-0.5 font-mono text-xs font-medium text-muted-foreground">
                    {locale === "en" ? "Calculating..." : "Hesaplanıyor..."}
                  </p>
                ) : isTie ? (
                  <p className="compare-winner-pop mt-0.5 font-mono text-xs font-bold text-foreground">
                    {t.compare.tieBadge}
                  </p>
                ) : (
                  <p className="compare-winner-pop mt-0.5 inline-flex items-center justify-center gap-1 font-mono text-xs font-bold tabular-nums text-amber-700">
                    <Trophy className="h-3 w-3 shrink-0" strokeWidth={2.2} aria-hidden="true" />
                    <span>
                      {leftWins
                        ? `@${leftSnapshot.githubUsername} +${formatNumber(comparison.xpDiff)} XP`
                        : `@${rightSnapshot.githubUsername} +${formatNumber(Math.abs(comparison.xpDiff))} XP`}
                    </span>
                  </p>
                )}
              </div>
            </div>

            {/* Right Developer Card (@userB) */}
            <div
              className={`relative flex flex-col justify-between overflow-hidden rounded-2xl border bg-card transition-all ${
                rightWins
                  ? "border-amber-400/85 shadow-[0_12px_30px_-12px_rgba(217,119,6,0.3)]"
                  : leftWins
                    ? "border-border opacity-90 shadow-[0_1px_2px_rgba(20,18,14,0.04)]"
                    : "border-border shadow-[0_1px_2px_rgba(20,18,14,0.04)]"
              }`}
            >
              {rightWins && (
                <div
                  aria-hidden="true"
                  className="h-1.5 w-full bg-gradient-to-r from-amber-400 via-yellow-300 to-amber-500"
                />
              )}
              <div className="flex flex-1 flex-col justify-between p-5 space-y-3">
                <div className="flex items-start justify-between gap-2">
                  <div className="flex min-w-0 items-center gap-3">
                    {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                    <img
                      src={getGitHubAvatarUrl(rightSnapshot.githubUsername, 88)}
                      alt=""
                      width={46}
                      height={46}
                      referrerPolicy="no-referrer"
                      className={`h-11 w-11 shrink-0 rounded-full object-cover ring-2 ${
                        rightWins ? "ring-amber-400" : "ring-border"
                      }`}
                    />
                    <div className="min-w-0">
                      <span className="inline-flex items-center gap-1.5 text-[10px] font-semibold uppercase tracking-wider text-muted-foreground">
                        <span aria-hidden="true" className="h-1.5 w-1.5 rounded-full bg-blue-600" />
                        <span>{t.compare.rightLabel}</span>
                      </span>
                      <p className="truncate font-mono text-sm font-bold text-foreground">
                        @{rightSnapshot.githubUsername}
                      </p>
                    </div>
                  </div>
                  <div className="flex shrink-0 flex-col items-end gap-1">
                    {rightWins && (
                      <span className="compare-winner-pop inline-flex items-center gap-1 rounded-full bg-amber-500 px-2.5 py-0.5 text-[10px] font-bold uppercase tracking-wide text-white shadow-xs">
                        <Crown className="h-3 w-3" strokeWidth={2.2} aria-hidden="true" />
                        <span>{t.compare.winnerBadge}</span>
                      </span>
                    )}
                    <span
                      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${rightBadge.badge}`}
                    >
                      <span aria-hidden="true" className={`h-1.5 w-1.5 rounded-full ${rightBadge.dot}`} />
                      <span>
                        {locale === "en"
                          ? rightSnapshot.characterRank.titleEn
                          : rightSnapshot.characterRank.titleTr}
                      </span>
                    </span>
                  </div>
                </div>

                <div
                  className={`grid grid-cols-4 gap-2 rounded-xl border p-3 text-center ${
                    rightWins
                      ? "border-amber-200/85 bg-amber-50/45"
                      : "border-border bg-[#F6F5F0]"
                  }`}
                >
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.leaderboard.tableHeaders.xp}
                    </p>
                    <p
                      className={`mt-0.5 font-mono text-sm font-bold tabular-nums ${
                        rightWins ? "text-amber-700" : "text-foreground"
                      }`}
                    >
                      {formatNumber(rightSnapshot.totalXp)}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.leaderboard.tableHeaders.level}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {rightSnapshot.level}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.compare.breadthAxisLabel}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {rightSnapshot.unlockedNodesCount}/{rightSnapshot.totalNodesCount}
                    </p>
                  </div>
                  <div>
                    <p className="text-[10px] uppercase tracking-wide text-muted-foreground">
                      {t.compare.depthAxisLabel}
                    </p>
                    <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                      {rightSnapshot.depthScore ?? 0}
                      <span className="text-[10px] font-normal text-muted-foreground">/100</span>
                    </p>
                  </div>
                </div>
                <p className="text-[11px] text-muted-foreground tabular-nums">
                  {t.compare.reposSummary(
                    rightSnapshot.publicReposCount ?? rightSnapshot.scannedRepositories.length,
                    rightSnapshot.scannedRepositories.length
                  )}
                </p>
              </div>
            </div>
          </div>

          {/* XP Source Breakdown Comparison */}
          <div className="surface-paper rounded-2xl bg-card p-5 space-y-3.5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h3 className="font-display text-sm font-bold text-foreground">
                {t.compare.xpSourceBreakdownTitle}
              </h3>
              <div className="flex items-center gap-4 text-[11px] text-muted-foreground">
                <span className="inline-flex items-center gap-1.5">
                  <span aria-hidden="true" className="h-2 w-2 rounded-full bg-emerald-600" />
                  <span className="font-mono">@{leftSnapshot.githubUsername}</span>
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <span aria-hidden="true" className="h-2 w-2 rounded-full bg-blue-600" />
                  <span className="font-mono">@{rightSnapshot.githubUsername}</span>
                </span>
              </div>
            </div>

            <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
              {[
                {
                  key: "breadth",
                  label: t.compare.breadthXpLabel,
                  leftVal: leftSnapshot.breadthXp ?? 0,
                  rightVal: rightSnapshot.breadthXp ?? 0,
                },
                {
                  key: "depth",
                  label: t.compare.depthXpLabel,
                  leftVal: leftSnapshot.depthXp ?? 0,
                  rightVal: rightSnapshot.depthXp ?? 0,
                },
                {
                  key: "impact",
                  label: t.compare.impactXpLabel,
                  leftVal: leftSnapshot.impactXp ?? 0,
                  rightVal: rightSnapshot.impactXp ?? 0,
                },
              ].map((row) => {
                const maxVal = Math.max(1, row.leftVal, row.rightVal);
                return (
                  <div
                    key={row.key}
                    className="rounded-xl border border-border/80 bg-[#F6F5F0] p-3 space-y-2"
                  >
                    <p className="text-xs font-semibold text-foreground">{row.label}</p>
                    <div className="space-y-1.5 text-[11px] font-mono tabular-nums">
                      <div className="flex items-center justify-between">
                        <span className="text-muted-foreground truncate">@{leftSnapshot.githubUsername}</span>
                        <span className="font-bold text-emerald-700">{formatNumber(row.leftVal)} XP</span>
                      </div>
                      <div className="h-1.5 w-full overflow-hidden rounded-full bg-secondary">
                        <div
                          className="h-full rounded-full bg-emerald-600/85"
                          style={{ width: `${Math.round((row.leftVal / maxVal) * 100)}%` }}
                        />
                      </div>
                      <div className="flex items-center justify-between pt-1">
                        <span className="text-muted-foreground truncate">@{rightSnapshot.githubUsername}</span>
                        <span className="font-bold text-blue-700">{formatNumber(row.rightVal)} XP</span>
                      </div>
                      <div className="h-1.5 w-full overflow-hidden rounded-full bg-secondary">
                        <div
                          className="h-full rounded-full bg-blue-600/85"
                          style={{ width: `${Math.round((row.rightVal / maxVal) * 100)}%` }}
                        />
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Category-by-Category Strength Comparison */}
          <div className="surface-paper rounded-2xl bg-card p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Trophy className="h-4 w-4 text-emerald-700" strokeWidth={1.85} aria-hidden="true" />
                <h3 className="font-display text-sm font-bold text-foreground">
                  {t.compare.categoryBreakdownTitle}
                </h3>
              </div>
              <div className="flex items-center gap-4 text-[11px] text-muted-foreground">
                <span className="inline-flex items-center gap-1.5">
                  <span aria-hidden="true" className="h-2 w-2 rounded-full bg-emerald-600" />
                  <span className="font-mono">@{leftSnapshot.githubUsername}</span>
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <span aria-hidden="true" className="h-2 w-2 rounded-full bg-blue-600" />
                  <span className="font-mono">@{rightSnapshot.githubUsername}</span>
                </span>
              </div>
            </div>

            <div className="grid grid-cols-1 gap-3 md:grid-cols-2">
              {comparison.categories.map((cat, catIdx) => {
                const maxCatXp = Math.max(1, cat.leftXp, cat.rightXp);
                const leftPct = Math.round((cat.leftXp / maxCatXp) * 100);
                const rightPct = Math.round((cat.rightXp / maxCatXp) * 100);
                const barDelayMs = catIdx * 60;

                return (
                  <div
                    key={cat.category}
                    className="rounded-xl border border-border bg-[#F6F5F0] p-3.5 space-y-2.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-foreground">
                        {locale === "en" ? cat.labelEn : cat.labelTr}
                      </span>
                      <span className="text-[11px] font-medium text-muted-foreground">
                        {!winnerRevealed ? (
                          <span>{locale === "en" ? "Measuring..." : "Ölçülüyor..."}</span>
                        ) : cat.leader === "left" ? (
                          <span className="compare-winner-pop inline-block text-emerald-700 font-semibold">
                            @{leftSnapshot.githubUsername} {t.compare.winnerBadge.toLowerCase()}
                          </span>
                        ) : cat.leader === "right" ? (
                          <span className="compare-winner-pop inline-block text-blue-700 font-semibold">
                            @{rightSnapshot.githubUsername} {t.compare.winnerBadge.toLowerCase()}
                          </span>
                        ) : (
                          <span>{t.compare.tieBadge}</span>
                        )}
                      </span>
                    </div>

                    <div className="space-y-1.5 text-[11px] font-mono tabular-nums">
                      <div className="flex items-center gap-2">
                        <span className="w-16 shrink-0 truncate text-muted-foreground">
                          {cat.leftUnlocked}/{cat.totalInCategory}
                        </span>
                        <div className="h-2 flex-1 overflow-hidden rounded-full bg-secondary">
                          <div
                            className="compare-bar-fill h-full rounded-full bg-emerald-600"
                            style={{
                              width: `${leftPct}%`,
                              animationDelay: `${160 + barDelayMs}ms`,
                            }}
                          />
                        </div>
                        <span className="w-16 text-right font-semibold text-foreground">
                          {formatNumber(cat.leftXp)} XP
                        </span>
                      </div>

                      <div className="flex items-center gap-2">
                        <span className="w-16 shrink-0 truncate text-muted-foreground">
                          {cat.rightUnlocked}/{cat.totalInCategory}
                        </span>
                        <div className="h-2 flex-1 overflow-hidden rounded-full bg-secondary">
                          <div
                            className="compare-bar-fill h-full rounded-full bg-blue-600"
                            style={{
                              width: `${rightPct}%`,
                              animationDelay: `${230 + barDelayMs}ms`,
                            }}
                          />
                        </div>
                        <span className="w-16 text-right font-semibold text-foreground">
                          {formatNumber(cat.rightXp)} XP
                        </span>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* 3 Skill Intersection Groups — aligned with Left (@userA) | Center (Shared) | Right (@userB) */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
            {/* Left Column: Only Left User (@userA) */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 min-w-0">
                  <Sparkles className="h-4 w-4 shrink-0 text-emerald-700" strokeWidth={1.9} aria-hidden="true" />
                  <h3 className="truncate font-display text-sm font-bold text-foreground">
                    {t.compare.onlyLeftTitle(leftSnapshot.githubUsername, comparison.onlyLeftSkills.length)}
                  </h3>
                </div>
                <span className="rounded-md bg-emerald-50 px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-emerald-800">
                  {comparison.onlyLeftSkills.length}
                </span>
              </div>

              {comparison.onlyLeftSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">{t.compare.noUniqueSkills}</p>
              ) : (
                <div className="flex flex-wrap gap-1.5">
                  {comparison.onlyLeftSkills.map((skill) => (
                    <span
                      key={skill.id}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-emerald-200/80 bg-emerald-50/55 px-2.5 py-1 text-xs text-foreground"
                    >
                      <SkillLogo skillId={skill.id} size={15} />
                      <span className="font-medium">{skill.name}</span>
                      <span className="font-mono text-[10px] text-emerald-800 tabular-nums">
                        {skill.xp}
                      </span>
                    </span>
                  ))}
                </div>
              )}
            </div>

            {/* Center Column: Shared Skills */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-emerald-600" strokeWidth={2} aria-hidden="true" />
                  <h3 className="font-display text-sm font-bold text-foreground">
                    {t.compare.sharedSkillsTitle(comparison.sharedSkills.length)}
                  </h3>
                </div>
                <span className="rounded-md bg-secondary px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-foreground">
                  {comparison.sharedSkills.length}
                </span>
              </div>

              {comparison.sharedSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">{t.compare.noSharedSkills}</p>
              ) : (
                <div className="flex flex-wrap gap-1.5">
                  {comparison.sharedSkills.map((skill) => (
                    <span
                      key={skill.id}
                      title={`${skill.name}: @${leftSnapshot.githubUsername} ${skill.leftXp} XP vs @${rightSnapshot.githubUsername} ${skill.rightXp} XP`}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs text-foreground"
                    >
                      <SkillLogo skillId={skill.id} size={15} />
                      <span className="font-medium">{skill.name}</span>
                    </span>
                  ))}
                </div>
              )}
            </div>

            {/* Right Column: Only Right User (@userB) */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 min-w-0">
                  <Sparkles className="h-4 w-4 shrink-0 text-blue-700" strokeWidth={1.9} aria-hidden="true" />
                  <h3 className="truncate font-display text-sm font-bold text-foreground">
                    {t.compare.onlyRightTitle(rightSnapshot.githubUsername, comparison.onlyRightSkills.length)}
                  </h3>
                </div>
                <span className="rounded-md bg-blue-50 px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-blue-800">
                  {comparison.onlyRightSkills.length}
                </span>
              </div>

              {comparison.onlyRightSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">{t.compare.noUniqueSkills}</p>
              ) : (
                <div className="flex flex-wrap gap-1.5">
                  {comparison.onlyRightSkills.map((skill) => (
                    <span
                      key={skill.id}
                      className="inline-flex items-center gap-1.5 rounded-lg border border-blue-200/80 bg-blue-50/55 px-2.5 py-1 text-xs text-foreground"
                    >
                      <SkillLogo skillId={skill.id} size={15} />
                      <span className="font-medium">{skill.name}</span>
                      <span className="font-mono text-[10px] text-blue-800 tabular-nums">
                        {skill.xp}
                      </span>
                    </span>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
        );
      })()}
      </div>
    </section>
  );
}
