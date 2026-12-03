"use client";

import { useEffect, useState } from "react";
import { ArrowUpRight, ChevronDown, ChevronUp, Flame, Lock, Shield, Swords } from "lucide-react";
import type { BossQuest } from "@/lib/techtree-types";

interface BossQuestsPanelProps {
  quests: BossQuest[];
  onInspectNode: (skillId: string) => void;
}

const PAGE_SIZE = 6;

const DIFFICULTY_STYLES: Record<
  BossQuest["difficulty"],
  { label: string; badgeClass: string }
> = {
  NORMAL: { label: "Normal", badgeClass: "bg-emerald-50 text-emerald-700" },
  EPIC: { label: "Epic", badgeClass: "bg-blue-50 text-blue-700" },
  LEGENDARY: { label: "Legendary", badgeClass: "bg-amber-50 text-amber-800" },
};

export function BossQuestsPanel({ quests, onInspectNode }: BossQuestsPanelProps) {
  const [visibleCount, setVisibleCount] = useState(PAGE_SIZE);
  const [revealFromIndex, setRevealFromIndex] = useState(0);

  const listSignature = quests.map((q) => q.questId).join(",");

  useEffect(() => {
    setVisibleCount(PAGE_SIZE);
    setRevealFromIndex(0);
  }, [listSignature]);

  if (quests.length === 0) {
    return (
      <div className="surface-paper rounded-2xl bg-white p-10 text-center">
        <p className="font-display text-base font-bold text-foreground">
          Tüm Skill Tree Düğümleri Açıldı
        </p>
        <p className="mt-1 text-xs text-muted-foreground">
          Katalogdaki her yetkinlik kanıtlandı — Grand Architect ustalığına ulaştınız.
        </p>
      </div>
    );
  }

  const clampedVisible = Math.min(visibleCount, quests.length);
  const visibleQuests = quests.slice(0, clampedVisible);
  const remaining = quests.length - clampedVisible;
  const nextBatch = Math.min(PAGE_SIZE, remaining);

  const handleShowMore = () => {
    setRevealFromIndex(clampedVisible);
    setVisibleCount((prev) => Math.min(quests.length, prev + PAGE_SIZE));
  };

  const handleShowAll = () => {
    setRevealFromIndex(clampedVisible);
    setVisibleCount(quests.length);
  };

  const handleCollapse = () => {
    setRevealFromIndex(0);
    setVisibleCount(PAGE_SIZE);
  };

  return (
    <section aria-label="Boss Quest Görevleri" className="space-y-5">
      <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
        {visibleQuests.map((quest, index) => {
          const diff = DIFFICULTY_STYLES[quest.difficulty];
          const isNewlyRevealed = index >= revealFromIndex;
          const staggerMs = isNewlyRevealed
            ? Math.min(240, (index - revealFromIndex) * 40)
            : 0;

          return (
            <article
              key={quest.questId}
              style={
                isNewlyRevealed
                  ? { animationDelay: `${staggerMs}ms` }
                  : undefined
              }
              className={`surface-paper flex flex-col justify-between rounded-2xl bg-white p-5 ${
                isNewlyRevealed ? "quest-card-enter" : ""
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
                    <span>{diff.label}</span>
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
                  {quest.brief}
                </p>

                <div className="rounded-xl border border-border bg-[#FAFAF7] px-3 py-2 font-mono text-[11px] text-muted-foreground">
                  Hedef dosya:{" "}
                  <span className="font-semibold text-foreground">
                    {quest.deliverableArtifact}
                  </span>
                </div>

                <ul className="space-y-1.5 text-xs text-muted-foreground">
                  {quest.acceptanceCriteria.map((item) => (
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
                    <span className="font-medium text-emerald-700">Başlamaya hazır</span>
                  ) : (
                    <>
                      <Lock className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                      <span>Önkoşul gerekli</span>
                    </>
                  )}
                </span>

                <button
                  type="button"
                  onClick={() => onInspectNode(quest.targetSkillId)}
                  className="tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1 rounded-lg border border-border bg-[#FAFAF7] px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary"
                >
                  <span>Ağaçta Gör</span>
                  <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                </button>
              </div>
            </article>
          );
        })}
      </div>

      {/* Progressive Reveal Controls */}
      {quests.length > PAGE_SIZE && (
        <div className="flex flex-wrap items-center justify-center gap-2.5 pt-1">
          {remaining > 0 && (
            <button
              type="button"
              onClick={handleShowMore}
              className="tactile-press focus-ring inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border border-border bg-white px-4 py-2 text-xs font-semibold text-foreground shadow-xs hover:bg-secondary"
            >
              <span>
                {nextBatch} Görev Daha Göster (Kalan: {remaining})
              </span>
              <ChevronDown className="h-3.5 w-3.5 text-muted-foreground" strokeWidth={2} aria-hidden="true" />
            </button>
          )}

          {remaining > PAGE_SIZE && (
            <button
              type="button"
              onClick={handleShowAll}
              className="tactile-press focus-ring inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border border-border bg-[#FAFAF7] px-3.5 py-2 text-xs font-medium text-muted-foreground hover:bg-secondary hover:text-foreground"
            >
              <span>Tümünü Göster ({quests.length})</span>
            </button>
          )}

          {clampedVisible > PAGE_SIZE && (
            <button
              type="button"
              onClick={handleCollapse}
              className="tactile-press focus-ring inline-flex min-h-[38px] items-center gap-1.5 rounded-xl border border-border bg-[#FAFAF7] px-3.5 py-2 text-xs font-medium text-muted-foreground hover:bg-secondary hover:text-foreground"
            >
              <span>Daralt</span>
              <ChevronUp className="h-3.5 w-3.5" strokeWidth={2} aria-hidden="true" />
            </button>
          )}
        </div>
      )}
    </section>
  );
}
