"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import {
  AlertCircle,
  ArrowLeftRight,
  CheckCircle2,
  GitCompareArrows,
  Loader2,
  Search,
  Sparkles,
  Trophy,
  X,
} from "lucide-react";
import {
  ApiClientError,
  fetchPublicTechTree,
  runPublicScan,
} from "@/lib/api-client";
import { getGitHubAvatarUrl } from "@/lib/avatar-fetcher";
import { computeDeveloperComparison } from "@/lib/compare-and-delta";
import {
  DEMO_PRESETS,
  findDemoPresetByLeaderboardHandle,
} from "@/lib/demo-presets";
import { validateGitHubUsername } from "@/lib/github-username";
import { SkillLogo } from "@/lib/skill-icons";
import type {
  CharacterRankCode,
  TechTreeSnapshotResponse,
} from "@/lib/techtree-types";

interface ComparePanelProps {
  leftSnapshot: TechTreeSnapshotResponse;
  rightSnapshot: TechTreeSnapshotResponse | null;
  onSelectRightSnapshot: (snapshot: TechTreeSnapshotResponse | null) => void;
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

const QUICK_DEMO_HANDLES: { handle: string; label: string }[] = [
  { handle: "octocat", label: "Grand Arch." },
  { handle: "torvalds", label: "Diamond" },
  { handle: "gaearon", label: "Platinum" },
  { handle: "sindresorhus", label: "Gold" },
  { handle: "addyosmani", label: "Silver" },
  { handle: "tj", label: "Bronze" },
];

function formatXp(xp: number): string {
  return new Intl.NumberFormat("tr-TR").format(xp);
}

function CompareSkeleton() {
  return (
    <div className="space-y-4" aria-busy="true" aria-label="Karşılaştırma yükleniyor">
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
}: ComparePanelProps) {
  const [rightInput, setRightInput] = useState(
    rightSnapshot?.githubUsername ?? ""
  );
  const [inputError, setInputError] = useState<string | null>(null);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [isLoadingRight, setIsLoadingRight] = useState(false);

  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    if (rightSnapshot) {
      setRightInput(rightSnapshot.githubUsername);
      setLoadError(null);
      setInputError(null);
    }
  }, [rightSnapshot]);

  const loadTargetUser = async (rawHandle: string) => {
    setLoadError(null);
    const validation = validateGitHubUsername(rawHandle);
    if (!validation.valid || !validation.value) {
      setInputError(validation.error ?? "Geçersiz GitHub kullanıcı adı.");
      inputRef.current?.focus();
      return;
    }
    setInputError(null);
    const username = validation.value;

    // Check Demo preset / handle shortcut
    const demoPreset = findDemoPresetByLeaderboardHandle(username);
    if (demoPreset) {
      onSelectRightSnapshot({
        ...demoPreset.snapshot,
        githubUsername: username,
        canonicalUsername: username.toLowerCase(),
      });
      return;
    }

    setIsLoadingRight(true);
    try {
      // Try cached public tree first; if not yet scanned (404), run a fresh public scan
      try {
        const cached = await fetchPublicTechTree(username);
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
          ? ` (${err.retryAfterSeconds} sn sonra tekrar deneyin)`
          : "";
        setLoadError(`${err.title}: ${err.message}${retryHint}`);
      } else {
        setLoadError(`@${username} profili karşılaştırma için yüklenemedi.`);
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
    if (!rightSnapshot) return null;
    return computeDeveloperComparison(leftSnapshot, rightSnapshot);
  }, [leftSnapshot, rightSnapshot]);

  const leftBadge = RANK_BADGE_STYLE[leftSnapshot.characterRank.code];
  const rightBadge = rightSnapshot
    ? RANK_BADGE_STYLE[rightSnapshot.characterRank.code]
    : null;

  const sameUserWarning =
    rightSnapshot !== null &&
    leftSnapshot.canonicalUsername === rightSnapshot.canonicalUsername;

  return (
    <section aria-label="İki Geliştiriciyi Karşılaştır" className="space-y-5">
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
                Geliştirici Karşılaştırma (@{leftSnapshot.githubUsername} vs @rakip)
              </h2>
            </div>
            <p className="text-xs text-muted-foreground">
              Sağ tarafa herhangi bir GitHub kullanıcı adı yazarak yetenek ağacı, kategori derinliği ve XP farkını kıyaslayın.
            </p>
          </div>

          {/* Target @userB Search Form */}
          <form
            onSubmit={handleSubmit}
            noValidate
            className="w-full max-w-md space-y-1.5 lg:shrink-0"
          >
            <label htmlFor="compare-target-input" className="sr-only">
              Karşılaştırılacak GitHub kullanıcı adı
            </label>
            <div className="flex items-center gap-2 rounded-xl border border-input bg-[#F6F5F0] p-1.5 focus-within:border-emerald-600 focus-within:bg-card focus-within:ring-2 focus-within:ring-emerald-600/15">
              <span
                aria-hidden="true"
                className="pl-2 font-mono text-xs text-muted-foreground"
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
                placeholder="karşılaştırılacak kullanıcı..."
                aria-invalid={Boolean(inputError)}
                className="min-h-[34px] w-full bg-transparent text-xs text-foreground placeholder:text-muted-foreground/75 focus:outline-none sm:text-sm"
              />
              {rightSnapshot && (
                <button
                  type="button"
                  onClick={() => {
                    onSelectRightSnapshot(null);
                    setRightInput("");
                    setLoadError(null);
                  }}
                  aria-label="Karşılaştırmayı temizle"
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
                    <span>Yükleniyor</span>
                  </>
                ) : (
                  <>
                    <Search className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
                    <span>Kıyasla</span>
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

        {/* Quick Demo Handles */}
        <div className="flex flex-wrap items-center gap-1.5 border-t border-border/70 pt-3">
          <span className="mr-1 text-[11px] font-medium text-muted-foreground">
            Hızlı Demo Kıyas:
          </span>
          {QUICK_DEMO_HANDLES.map((item) => {
            const preset = DEMO_PRESETS.find(
              (p) => p.labelTr === item.label || (item.label === "Grand Arch." && p.key === "grand-architect")
            );
            const isSelected =
              rightSnapshot?.canonicalUsername === item.handle.toLowerCase();
            return (
              <button
                key={item.handle}
                type="button"
                onClick={() => {
                  setRightInput(item.handle);
                  loadTargetUser(item.handle);
                }}
                className={`tactile-press focus-ring inline-flex min-h-[28px] items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-[11px] font-medium transition-colors ${
                  isSelected
                    ? "border-[#16181D] bg-[#16181D] text-white"
                    : "border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground"
                }`}
              >
                {preset && (
                  <span
                    aria-hidden="true"
                    className={`h-1.5 w-1.5 rounded-full ${preset.accentDot}`}
                  />
                )}
                <span className="font-mono">@{item.handle}</span>
                <span className="opacity-70">({item.label})</span>
              </button>
            );
          })}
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

      {/* Loading State */}
      {isLoadingRight && <CompareSkeleton />}

      {/* Empty State when @userB not chosen yet */}
      {!isLoadingRight && !rightSnapshot && (
        <div className="surface-paper flex flex-col items-center justify-center gap-3 rounded-2xl bg-card p-10 text-center">
          <span className="flex h-11 w-11 items-center justify-center rounded-2xl border border-border bg-[#F6F5F0] text-emerald-700">
            <ArrowLeftRight className="h-5 w-5" strokeWidth={1.8} aria-hidden="true" />
          </span>
          <div className="max-w-md space-y-1">
            <p className="font-display text-base font-bold text-foreground">
              Karşılaştırmak için ikinci geliştiriciyi seçin
            </p>
            <p className="text-xs leading-relaxed text-muted-foreground">
              Yukarıdaki arama kutusuna bir GitHub kullanıcı adı yazın, hızlı demo profillerinden birini seçin ya da Leaderboard üzerinden birini inceleyip{" "}
              <strong className="font-semibold text-foreground">Kendi Profilimle Karşılaştır</strong>{" "}
              butonuna tıklayın.
            </p>
          </div>
        </div>
      )}

      {/* Full Side-by-Side Comparison */}
      {!isLoadingRight && rightSnapshot && comparison && rightBadge && (
        <div className="space-y-5">
          {sameUserWarning && (
            <div className="rounded-xl border border-amber-300/70 bg-amber-50/80 px-4 py-2 text-xs text-amber-900">
              Aynı kullanıcı adını karşılaştırıyorsunuz; farklı bir geliştirici seçerek yetenek farklarını görebilirsiniz.
            </div>
          )}

          {/* Top Summary Cards + Center Diff Strip */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-[1fr_auto_1fr] lg:items-stretch">
            {/* Left Developer Card (@userA) */}
            <div className="surface-paper flex flex-col justify-between rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-3">
                <div className="flex min-w-0 items-center gap-3">
                  {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                  <img
                    src={getGitHubAvatarUrl(leftSnapshot.githubUsername, 88)}
                    alt=""
                    width={46}
                    height={46}
                    referrerPolicy="no-referrer"
                    className="h-11 w-11 shrink-0 rounded-full object-cover ring-2 ring-emerald-600/35"
                  />
                  <div className="min-w-0">
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">
                      Aktif Profil
                    </span>
                    <p className="truncate font-mono text-sm font-bold text-foreground">
                      @{leftSnapshot.githubUsername}
                    </p>
                  </div>
                </div>
                <span
                  className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${leftBadge.badge}`}
                >
                  <span aria-hidden="true" className={`h-1.5 w-1.5 rounded-full ${leftBadge.dot}`} />
                  <span>{leftSnapshot.characterRank.titleTr}</span>
                </span>
              </div>

              <div className="grid grid-cols-3 gap-2 rounded-xl border border-border bg-[#F6F5F0] p-3 text-center">
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Toplam XP</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    {formatXp(leftSnapshot.totalXp)}
                  </p>
                </div>
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Seviye</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    Lv. {leftSnapshot.level}
                  </p>
                </div>
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Yetkinlik</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    {leftSnapshot.unlockedNodesCount}/{leftSnapshot.totalNodesCount}
                  </p>
                </div>
              </div>
              <p className="text-[11px] text-muted-foreground tabular-nums">
                Taranan depo: <strong className="font-semibold text-foreground">{leftSnapshot.scannedRepositories.length}</strong>
              </p>
            </div>

            {/* Center VS + XP Diff Pill */}
            <div className="flex flex-row items-center justify-center gap-3 lg:flex-col lg:px-2">
              <span className="inline-flex h-9 w-9 items-center justify-center rounded-full border border-border bg-card font-display text-xs font-bold text-foreground shadow-xs">
                VS
              </span>
              <div className="surface-paper rounded-xl bg-card px-3 py-2 text-center">
                <p className="text-[10px] font-medium uppercase tracking-wider text-muted-foreground">
                  XP Farkı
                </p>
                {comparison.xpDiff === 0 ? (
                  <p className="mt-0.5 font-mono text-xs font-bold text-foreground">Eşit</p>
                ) : (
                  <p className="mt-0.5 font-mono text-xs font-bold tabular-nums text-emerald-700">
                    {comparison.xpDiff > 0
                      ? `@${leftSnapshot.githubUsername} +${formatXp(comparison.xpDiff)}`
                      : `@${rightSnapshot.githubUsername} +${formatXp(Math.abs(comparison.xpDiff))}`}
                  </p>
                )}
              </div>
            </div>

            {/* Right Developer Card (@userB) */}
            <div className="surface-paper flex flex-col justify-between rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-3">
                <div className="flex min-w-0 items-center gap-3">
                  {/* eslint-disable-next-line @next/next/no-img-element -- GitHub avatar */}
                  <img
                    src={getGitHubAvatarUrl(rightSnapshot.githubUsername, 88)}
                    alt=""
                    width={46}
                    height={46}
                    referrerPolicy="no-referrer"
                    className="h-11 w-11 shrink-0 rounded-full object-cover ring-2 ring-blue-500/35"
                  />
                  <div className="min-w-0">
                    <span className="text-[10px] font-semibold uppercase tracking-wider text-blue-700">
                      Karşılaştırılan
                    </span>
                    <p className="truncate font-mono text-sm font-bold text-foreground">
                      @{rightSnapshot.githubUsername}
                    </p>
                  </div>
                </div>
                <span
                  className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${rightBadge.badge}`}
                >
                  <span aria-hidden="true" className={`h-1.5 w-1.5 rounded-full ${rightBadge.dot}`} />
                  <span>{rightSnapshot.characterRank.titleTr}</span>
                </span>
              </div>

              <div className="grid grid-cols-3 gap-2 rounded-xl border border-border bg-[#F6F5F0] p-3 text-center">
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Toplam XP</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    {formatXp(rightSnapshot.totalXp)}
                  </p>
                </div>
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Seviye</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    Lv. {rightSnapshot.level}
                  </p>
                </div>
                <div>
                  <p className="text-[10px] uppercase tracking-wide text-muted-foreground">Yetkinlik</p>
                  <p className="mt-0.5 font-mono text-sm font-bold tabular-nums text-foreground">
                    {rightSnapshot.unlockedNodesCount}/{rightSnapshot.totalNodesCount}
                  </p>
                </div>
              </div>
              <p className="text-[11px] text-muted-foreground tabular-nums">
                Taranan depo: <strong className="font-semibold text-foreground">{rightSnapshot.scannedRepositories.length}</strong>
              </p>
            </div>
          </div>

          {/* Category-by-Category Strength Comparison */}
          <div className="surface-paper rounded-2xl bg-card p-5 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2">
                <Trophy className="h-4 w-4 text-emerald-700" strokeWidth={1.85} aria-hidden="true" />
                <h3 className="font-display text-sm font-bold text-foreground">
                  Kategori Bazlı Güçlü Yönler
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
              {comparison.categories.map((cat) => {
                const maxCatXp = Math.max(1, cat.leftXp, cat.rightXp);
                const leftPct = Math.round((cat.leftXp / maxCatXp) * 100);
                const rightPct = Math.round((cat.rightXp / maxCatXp) * 100);

                return (
                  <div
                    key={cat.category}
                    className="rounded-xl border border-border bg-[#F6F5F0] p-3.5 space-y-2.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-xs font-semibold text-foreground">
                        {cat.labelTr}
                      </span>
                      <span className="text-[11px] font-medium text-muted-foreground">
                        {cat.leader === "left" ? (
                          <span className="text-emerald-700 font-semibold">
                            @{leftSnapshot.githubUsername} önde
                          </span>
                        ) : cat.leader === "right" ? (
                          <span className="text-blue-700 font-semibold">
                            @{rightSnapshot.githubUsername} önde
                          </span>
                        ) : (
                          <span>Dengede</span>
                        )}
                      </span>
                    </div>

                    <div className="space-y-1.5 text-[11px] font-mono tabular-nums">
                      <div className="flex items-center gap-2">
                        <span className="w-16 shrink-0 truncate text-muted-foreground">
                          {cat.leftUnlocked}/{cat.totalInCategory} dal
                        </span>
                        <div className="h-2 flex-1 overflow-hidden rounded-full bg-secondary">
                          <div
                            className="h-full rounded-full bg-emerald-600 transition-[width] duration-400 ease-out"
                            style={{ width: `${leftPct}%` }}
                          />
                        </div>
                        <span className="w-16 text-right font-semibold text-foreground">
                          {formatXp(cat.leftXp)} XP
                        </span>
                      </div>

                      <div className="flex items-center gap-2">
                        <span className="w-16 shrink-0 truncate text-muted-foreground">
                          {cat.rightUnlocked}/{cat.totalInCategory} dal
                        </span>
                        <div className="h-2 flex-1 overflow-hidden rounded-full bg-secondary">
                          <div
                            className="h-full rounded-full bg-blue-600 transition-[width] duration-400 ease-out"
                            style={{ width: `${rightPct}%` }}
                          />
                        </div>
                        <span className="w-16 text-right font-semibold text-foreground">
                          {formatXp(cat.rightXp)} XP
                        </span>
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </div>

          {/* 3 Skill Intersection Groups */}
          <div className="grid grid-cols-1 gap-4 lg:grid-cols-3">
            {/* Shared Skills */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4 text-emerald-600" strokeWidth={2} aria-hidden="true" />
                  <h3 className="font-display text-sm font-bold text-foreground">
                    Ortak Yetkinlikler
                  </h3>
                </div>
                <span className="rounded-md bg-secondary px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-foreground">
                  {comparison.sharedSkills.length}
                </span>
              </div>

              {comparison.sharedSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">Ortak açık yetkinlik yok.</p>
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

            {/* Only Left User */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 min-w-0">
                  <Sparkles className="h-4 w-4 shrink-0 text-emerald-700" strokeWidth={1.9} aria-hidden="true" />
                  <h3 className="truncate font-display text-sm font-bold text-foreground">
                    Yalnızca @{leftSnapshot.githubUsername}
                  </h3>
                </div>
                <span className="rounded-md bg-emerald-50 px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-emerald-800">
                  {comparison.onlyLeftSkills.length}
                </span>
              </div>

              {comparison.onlyLeftSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">Ekstra ayrışan yetkinlik yok.</p>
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

            {/* Only Right User */}
            <div className="surface-paper rounded-2xl bg-card p-5 space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-1.5 min-w-0">
                  <Sparkles className="h-4 w-4 shrink-0 text-blue-700" strokeWidth={1.9} aria-hidden="true" />
                  <h3 className="truncate font-display text-sm font-bold text-foreground">
                    Yalnızca @{rightSnapshot.githubUsername}
                  </h3>
                </div>
                <span className="rounded-md bg-blue-50 px-2 py-0.5 font-mono text-xs font-semibold tabular-nums text-blue-800">
                  {comparison.onlyRightSkills.length}
                </span>
              </div>

              {comparison.onlyRightSkills.length === 0 ? (
                <p className="text-xs text-muted-foreground">Ekstra ayrışan yetkinlik yok.</p>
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
      )}
    </section>
  );
}
