"use client";

import type { CSSProperties } from "react";
import { useEffect, useMemo, useRef, useState } from "react";
import {
  ArrowUpRight,
  CheckCircle2,
  ChevronDown,
  ChevronsDown,
  ChevronUp,
  Flame,
  Lock,
  Shield,
  Swords,
} from "lucide-react";
import type { BossQuest, EvaluatedSkillNode } from "@/lib/gitupskill-types";
import {
  getLocalizedQuestBrief,
  getLocalizedQuestCriteria,
  useI18n,
} from "@/lib/i18n";

interface BossQuestsPanelProps {
  quests: BossQuest[];
  nodes?: EvaluatedSkillNode[];
  onInspectNode: (skillId: string) => void;
}

const INITIAL_VISIBLE_COUNT = 6;
const ROW_SIZE = 3;

const DIFFICULTY_STYLES: Record<
  BossQuest["difficulty"],
  { badgeClass: string }
> = {
  NORMAL: { badgeClass: "bg-emerald-50 text-emerald-700" },
  EPIC: { badgeClass: "bg-blue-50 text-blue-700" },
  LEGENDARY: { badgeClass: "bg-amber-50 text-amber-800" },
};

function QuestCardSkeleton({
  visible,
  colIndex,
}: {
  visible: boolean;
  colIndex: number;
}) {
  return (
    <div
      aria-hidden="true"
      style={
        visible
          ? ({ animationDelay: `${colIndex * 180}ms` } as CSSProperties)
          : undefined
      }
      className={`quest-skeleton-card pointer-events-none absolute inset-0 flex flex-col justify-between rounded-2xl border border-dashed border-[#D8D5CC] bg-card/60 p-5 transition-all duration-300 ease-out ${
        visible ? "opacity-100 scale-100" : "opacity-0 scale-[0.98]"
      }`}
    >
      <div className="space-y-3.5">
        <div className="flex items-center justify-between gap-2">
          <div className="h-5 w-16 rounded-full bg-[#E8E6DE]/85" />
          <div className="h-4 w-14 rounded-md bg-[#E8E6DE]/75" />
        </div>

        <div className="space-y-1.5">
          <div className="h-4 w-3/4 rounded-md bg-[#E4E2D9]/90" />
          <div className="h-3 w-1/3 rounded-md bg-[#EAE8E1]/80" />
        </div>

        <div className="space-y-1.5 pt-0.5">
          <div className="h-3 w-full rounded bg-[#EAE8E1]/75" />
          <div className="h-3 w-5/6 rounded bg-[#EAE8E1]/65" />
        </div>

        <div className="rounded-xl border border-border/60 bg-[#F4F3EE]/80 px-3 py-2.5">
          <div className="h-3 w-2/3 rounded bg-[#E4E2D9]/80" />
        </div>

        <div className="space-y-2 pt-0.5">
          <div className="flex items-center gap-2">
            <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-[#D8D5CC]" />
            <div className="h-2.5 w-4/5 rounded bg-[#EAE8E1]/70" />
          </div>
          <div className="flex items-center gap-2">
            <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-[#D8D5CC]" />
            <div className="h-2.5 w-3/4 rounded bg-[#EAE8E1]/65" />
          </div>
          <div className="flex items-center gap-2">
            <span className="h-1.5 w-1.5 shrink-0 rounded-full bg-[#D8D5CC]" />
            <div className="h-2.5 w-2/3 rounded bg-[#EAE8E1]/60" />
          </div>
        </div>
      </div>

      <div className="mt-5 flex items-center justify-between gap-2 border-t border-border/60 pt-3">
        <div className="h-3.5 w-24 rounded bg-[#E8E6DE]/75" />
        <div className="h-8 w-24 rounded-lg bg-[#EAE8E1]/80" />
      </div>
    </div>
  );
}

function QuestCard({
  quest,
  onInspectNode,
  state,
  delayMs,
}: {
  quest: BossQuest;
  onInspectNode: (skillId: string) => void;
  state: "static" | "hidden" | "revealed";
  delayMs: number;
}) {
  const { locale, t } = useI18n();
  const diff = DIFFICULTY_STYLES[quest.difficulty];
  const localizedBrief = getLocalizedQuestBrief(
    quest.targetSkillId,
    quest.brief,
    locale
  );
  const localizedCriteria = getLocalizedQuestCriteria(
    quest.targetSkillId,
    quest.acceptanceCriteria,
    locale
  );
  const isRevealed = state === "revealed";
  const isHidden = state === "hidden";

  const animStyle = isRevealed
    ? ({
        animationDelay: `${delayMs}ms`,
        "--sheen-delay": `${delayMs + 160}ms`,
      } as CSSProperties)
    : undefined;

  return (
    <article
      style={animStyle}
      aria-hidden={isHidden}
      className={`surface-paper flex flex-1 flex-col justify-between rounded-2xl bg-card p-5 ${
        isHidden
          ? "quest-card-hidden"
          : isRevealed
            ? "quest-card-unfurl quest-card-sheen"
            : ""
      }`}
    >
      <div className="space-y-3">
        <div className="flex items-center justify-between gap-2">
          <span
            className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-medium ${diff.badgeClass}`}
          >
            {quest.difficulty === "LEGENDARY" ? (
              <Flame className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            ) : quest.difficulty === "EPIC" ? (
              <Swords className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            ) : (
              <Shield className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
            )}
            <span>{t.difficulties[quest.difficulty]}</span>
          </span>
          <span className="tabular-nums font-mono text-xs font-semibold text-emerald-700">
            +{quest.xpReward} XP
          </span>
        </div>

        <div>
          <h3 className="font-display text-base font-bold text-foreground">
            {quest.bossTitle}
          </h3>
          <p className="mt-0.5 text-xs text-muted-foreground">
            {quest.targetSkillName}
          </p>
        </div>

        <p className="text-xs leading-relaxed text-muted-foreground">
          {localizedBrief}
        </p>

        <div className="rounded-xl border border-border bg-[#F6F5F0] px-3 py-2 font-mono text-[11px] text-muted-foreground">
          {t.bossQuests.deliverableLabel}:{" "}
          <span className="font-semibold text-foreground">
            {quest.deliverableArtifact}
          </span>
        </div>

        <ul className="space-y-1.5 text-xs text-muted-foreground">
          {localizedCriteria.map((item) => (
            <li key={item} className="flex items-start gap-2">
              <span
                aria-hidden="true"
                className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-emerald-600/60"
              />
              <span>{item}</span>
            </li>
          ))}
        </ul>
      </div>

      <div className="mt-5 flex items-center justify-between gap-2 border-t border-border pt-3">
        <span className="inline-flex items-center gap-1 text-xs text-muted-foreground">
          {quest.prerequisitesMet ? (
            <span className="font-medium text-emerald-700">{t.bossQuests.prereqReady}</span>
          ) : (
            <>
              <Lock className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
              <span>{t.bossQuests.prereqLocked}</span>
            </>
          )}
        </span>

        <button
          type="button"
          tabIndex={isHidden ? -1 : 0}
          onClick={() => onInspectNode(quest.targetSkillId)}
          className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary"
        >
          <span>{t.bossQuests.inspectInTree}</span>
          <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
        </button>
      </div>
    </article>
  );
}

export function BossQuestsPanel({
  quests,
  nodes = [],
  onInspectNode,
}: BossQuestsPanelProps) {
  const { locale, t } = useI18n();
  const [revealedCards, setRevealedCards] = useState<Set<number>>(() => new Set());
  const [forceAllRevealed, setForceAllRevealed] = useState(false);
  const [resetEpoch, setResetEpoch] = useState(0);
  const [showCompleted, setShowCompleted] = useState(false);

  const completedNodes = useMemo(
    () => nodes.filter((node) => node.status === "UNLOCKED"),
    [nodes]
  );

  const sectionRef = useRef<HTMLElement | null>(null);
  const completedSectionRef = useRef<HTMLDivElement | null>(null);
  const cardRefs = useRef<Map<number, HTMLDivElement>>(new Map());
  const collapseGuardUntilRef = useRef(0);
  const lastScrollYRef = useRef(0);

  const listSignature = quests.map((q) => q.questId).join(",");

  const rows = useMemo(() => {
    const chunks: BossQuest[][] = [];
    for (let i = 0; i < quests.length; i += ROW_SIZE) {
      chunks.push(quests.slice(i, i + ROW_SIZE));
    }
    return chunks;
  }, [quests]);

  useEffect(() => {
    setRevealedCards(new Set());
    setForceAllRevealed(false);
    setResetEpoch((e) => e + 1);
  }, [listSignature]);

  // Observe each individual quest card slot beyond the first 6.
  // Observing individual cards (instead of a 3-card row) ensures desktop reveals 3 cards in sync
  // while mobile/tablet 1-2 column layouts unfold smoothly card-by-card as you scroll down.
  useEffect(() => {
    if (quests.length <= INITIAL_VISIBLE_COUNT || forceAllRevealed) return;

    lastScrollYRef.current = window.scrollY;

    const revealCard = (cardIdx: number) => {
      setRevealedCards((prev) => {
        if (prev.has(cardIdx)) return prev;
        const next = new Set(prev);
        next.add(cardIdx);
        return next;
      });
    };

    const observer = new IntersectionObserver(
      (entries) => {
        if (Date.now() < collapseGuardUntilRef.current) return;

        for (const entry of entries) {
          if (!entry.isIntersecting) continue;
          const idxAttr = entry.target.getAttribute("data-card-index");
          if (!idxAttr) continue;
          const cardIdx = Number(idxAttr);
          if (!Number.isNaN(cardIdx)) {
            revealCard(cardIdx);
            observer.unobserve(entry.target);
          }
        }
      },
      {
        rootMargin: "0px 0px -22% 0px",
        threshold: 0.25,
      }
    );

    cardRefs.current.forEach((el, idx) => {
      if (idx >= INITIAL_VISIBLE_COUNT) {
        observer.observe(el);
      }
    });

    // Guarantee the final card(s) at the bottom of the page also reveal cleanly
    const handleScroll = () => {
      const currentY = window.scrollY;
      const scrollingDown = currentY > lastScrollYRef.current;
      lastScrollYRef.current = currentY;

      if (!scrollingDown || Date.now() < collapseGuardUntilRef.current) return;

      const nearBottom =
        window.innerHeight + currentY >=
        document.documentElement.scrollHeight - 40;
      if (!nearBottom) return;

      cardRefs.current.forEach((el, idx) => {
        if (idx < INITIAL_VISIBLE_COUNT) return;
        const rect = el.getBoundingClientRect();
        if (rect.top < window.innerHeight - 24) {
          revealCard(idx);
        }
      });
    };

    window.addEventListener("scroll", handleScroll, { passive: true });
    return () => {
      observer.disconnect();
      window.removeEventListener("scroll", handleScroll);
    };
  }, [quests.length, forceAllRevealed, listSignature, resetEpoch]);

  const completedSection = completedNodes.length > 0 && (
    <div ref={completedSectionRef} className="pt-2">
      <button
        type="button"
        aria-expanded={showCompleted}
        onClick={() => setShowCompleted((prev) => !prev)}
        className="surface-paper tactile-press focus-ring flex w-full items-center justify-between gap-3 rounded-2xl bg-card px-4 py-3 text-left transition-colors hover:bg-secondary/50"
      >
        <span className="inline-flex items-center gap-2 text-xs font-semibold text-foreground sm:text-sm">
          <CheckCircle2
            className="h-4 w-4 shrink-0 text-emerald-600"
            strokeWidth={2}
            aria-hidden="true"
          />
          <span>{t.bossQuests.completedToggle(completedNodes.length)}</span>
        </span>
        <ChevronDown
          className={`h-4 w-4 shrink-0 text-muted-foreground transition-transform duration-200 motion-reduce:transition-none ${
            showCompleted ? "rotate-180" : ""
          }`}
          strokeWidth={2}
          aria-hidden="true"
        />
      </button>

      {showCompleted && (
        <div className="mt-3 grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {completedNodes.map((node) => {
            const repoCount = new Set(
              node.evidences.map((ev) => ev.repositoryName)
            ).size;
            return (
              <article
                key={node.id}
                className="surface-paper flex flex-col justify-between rounded-2xl bg-card/85 p-5"
              >
                <div className="space-y-3">
                  <div className="flex items-center justify-between gap-2">
                    <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-200/80 bg-emerald-50 px-2.5 py-0.5 text-xs font-medium text-emerald-700">
                      <CheckCircle2
                        className="h-3.5 w-3.5"
                        strokeWidth={2}
                        aria-hidden="true"
                      />
                      <span>{t.bossQuests.completedBadge}</span>
                    </span>
                    <span className="tabular-nums font-mono text-xs font-semibold text-emerald-700">
                      +{node.xp} XP
                    </span>
                  </div>

                  <div>
                    <h3 className="font-display text-base font-bold text-foreground">
                      {node.name}
                    </h3>
                    <p className="mt-0.5 text-xs text-muted-foreground">
                      {t.categories[node.category]}
                    </p>
                  </div>

                  <p className="text-xs leading-relaxed text-muted-foreground">
                    {t.bossQuests.completedReposCount(repoCount)}
                  </p>
                </div>

                <div className="mt-5 flex items-center justify-end border-t border-border pt-3">
                  <button
                    type="button"
                    onClick={() => onInspectNode(node.id)}
                    className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary"
                  >
                    <span>{t.bossQuests.inspectInTree}</span>
                    <ArrowUpRight
                      className="h-3.5 w-3.5"
                      strokeWidth={1.75}
                      aria-hidden="true"
                    />
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </div>
  );

  if (quests.length === 0) {
    return (
      <section aria-label={t.bossQuests.heading} className="space-y-4">
        <div className="surface-paper rounded-2xl bg-card p-10 text-center">
          <p className="font-display text-base font-bold text-foreground">
            {t.bossQuests.emptyTitle}
          </p>
          <p className="mt-1 text-xs text-muted-foreground">
            {t.bossQuests.emptyBody}
          </p>
        </div>
        {completedSection}
      </section>
    );
  }

  const revealedQuestCount = forceAllRevealed
    ? quests.length
    : Math.min(INITIAL_VISIBLE_COUNT, quests.length) + revealedCards.size;

  const hasExpandedCards = forceAllRevealed || revealedCards.size > 0;
  const remaining = Math.max(0, quests.length - revealedQuestCount);
  const progressPct = Math.round((revealedQuestCount / quests.length) * 100);

  const handleRevealAll = () => {
    setForceAllRevealed(true);
    const allExtra = new Set<number>();
    for (let i = INITIAL_VISIBLE_COUNT; i < quests.length; i++) {
      allExtra.add(i);
    }
    setRevealedCards(allExtra);

    const lastCardEl = cardRefs.current.get(quests.length - 1);
    if (lastCardEl) {
      const prefersReduced =
        typeof window !== "undefined" &&
        window.matchMedia("(prefers-reduced-motion: reduce)").matches;
      setTimeout(() => {
        lastCardEl.scrollIntoView({
          behavior: prefersReduced ? "auto" : "smooth",
          block: "end",
        });
      }, 60);
    }
  };

  const handleJumpToCompleted = () => {
    setShowCompleted(true);
    const prefersReduced =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    setTimeout(() => {
      completedSectionRef.current?.scrollIntoView({
        behavior: prefersReduced ? "auto" : "smooth",
        block: "start",
      });
    }, 60);
  };

  const handleScrollToNextCard = () => {
    let nextIdx = -1;
    for (let i = INITIAL_VISIBLE_COUNT; i < quests.length; i++) {
      if (!revealedCards.has(i)) {
        nextIdx = i;
        break;
      }
    }
    if (nextIdx === -1) return;
    const nextEl = cardRefs.current.get(nextIdx);
    if (!nextEl) return;

    const prefersReduced =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    nextEl.scrollIntoView({
      behavior: prefersReduced ? "auto" : "smooth",
      block: "center",
    });
  };

  const handleCollapseToTop = () => {
    collapseGuardUntilRef.current = Date.now() + 800;
    setForceAllRevealed(false);
    setRevealedCards(new Set());
    setResetEpoch((e) => e + 1);

    const prefersReduced =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    sectionRef.current?.scrollIntoView({
      behavior: prefersReduced ? "auto" : "smooth",
      block: "start",
    });
  };

  return (
    <section ref={sectionRef} aria-label={t.bossQuests.heading} className="space-y-4">
      {rows.map((rowQuests, rowIdx) => (
        <div
          key={`quest-row-${rowIdx}-${resetEpoch}`}
          className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3"
        >
          {rowQuests.map((quest, colIdx) => {
            const globalIdx = rowIdx * ROW_SIZE + colIdx;
            const isInitial = globalIdx < INITIAL_VISIBLE_COUNT;
            const isRevealed =
              !isInitial && (forceAllRevealed || revealedCards.has(globalIdx));
            const cardState = isInitial
              ? "static"
              : isRevealed
                ? "revealed"
                : "hidden";

            return (
              <div
                key={quest.questId}
                data-card-index={globalIdx}
                ref={(el) => {
                  if (el) {
                    cardRefs.current.set(globalIdx, el);
                  } else {
                    cardRefs.current.delete(globalIdx);
                  }
                }}
                className="relative flex flex-col"
              >
                <QuestCard
                  quest={quest}
                  onInspectNode={onInspectNode}
                  state={cardState}
                  delayMs={colIdx * 100}
                />
                {!isInitial && (
                  <QuestCardSkeleton
                    visible={cardState === "hidden"}
                    colIndex={colIdx}
                  />
                )}
              </div>
            );
          })}
        </div>
      ))}

      {/* Sticky Scroll-to-Reveal Action Pill — floats at viewport bottom while more quests await */}
      {quests.length > INITIAL_VISIBLE_COUNT && (
        <div className="pointer-events-none sticky bottom-4 z-20 flex justify-center pt-2 sm:bottom-5">
          <div className="pointer-events-auto inline-flex max-w-[calc(100vw-2rem)] flex-wrap items-center justify-center gap-2 rounded-2xl border border-border bg-card/92 px-3 py-2 shadow-[0_10px_30px_-10px_rgba(20,18,14,0.16)] backdrop-blur-md sm:px-3.5">
            {remaining > 0 ? (
              <>
                <button
                  type="button"
                  onClick={handleScrollToNextCard}
                  className="group tactile-press focus-ring inline-flex min-h-[34px] items-center gap-2 rounded-xl bg-emerald-50/90 px-3 py-1.5 text-xs font-semibold text-emerald-900 transition-colors hover:bg-emerald-100/90"
                >
                  <ChevronsDown
                    className="quest-scroll-cue h-4 w-4 text-emerald-700"
                    strokeWidth={2.2}
                    aria-hidden="true"
                  />
                  <span>
                    {locale === "en"
                      ? `Scroll down · ${remaining} more`
                      : `Aşağı kaydır · ${remaining} görev daha`}
                  </span>
                </button>

                <div className="hidden items-center gap-2 px-1 text-[11px] font-medium text-muted-foreground sm:flex">
                  <span className="tabular-nums">
                    {revealedQuestCount}/{quests.length}
                  </span>
                  <div
                    aria-hidden="true"
                    className="h-1.5 w-16 overflow-hidden rounded-full bg-secondary"
                  >
                    <div
                      className="h-full rounded-full bg-emerald-600 transition-[width] duration-400 ease-out"
                      style={{ width: `${progressPct}%` }}
                    />
                  </div>
                </div>

                <button
                  type="button"
                  onClick={handleRevealAll}
                  className="tactile-press focus-ring inline-flex min-h-[34px] items-center rounded-xl border border-border bg-[#F6F5F0] px-2.5 py-1.5 text-xs font-medium text-muted-foreground transition-colors hover:bg-secondary hover:text-foreground"
                >
                  {t.bossQuests.showMore(remaining)}
                </button>
              </>
            ) : (
              <span className="px-1 text-xs font-medium text-emerald-800">
                {locale === "en"
                  ? `All ${quests.length} quests revealed`
                  : `Tüm ${quests.length} görev açıldı`}
              </span>
            )}

            {hasExpandedCards && (
              <button
                type="button"
                onClick={handleCollapseToTop}
                className="group tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1 rounded-xl border border-border bg-[#F6F5F0] px-2.5 py-1.5 text-xs font-medium text-muted-foreground transition-colors hover:bg-secondary hover:text-foreground"
              >
                <span>{t.bossQuests.showLess}</span>
                <ChevronUp
                  className="h-3.5 w-3.5 transition-transform duration-200 group-hover:-translate-y-0.5"
                  strokeWidth={2}
                  aria-hidden="true"
                />
              </button>
            )}

            {completedNodes.length > 0 && (
              <button
                type="button"
                onClick={handleJumpToCompleted}
                className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1.5 rounded-xl border border-emerald-200/80 bg-emerald-50/75 px-2.5 py-1.5 text-xs font-medium text-emerald-800 transition-colors hover:bg-emerald-100/80"
              >
                <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" strokeWidth={2} aria-hidden="true" />
                <span>
                  {locale === "en"
                    ? `Completed (${completedNodes.length})`
                    : `Tamamlananlar (${completedNodes.length})`}
                </span>
              </button>
            )}
          </div>
        </div>
      )}

      {completedSection}
    </section>
  );
}
