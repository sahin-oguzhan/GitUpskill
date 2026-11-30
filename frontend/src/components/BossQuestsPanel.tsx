"use client";

import { ArrowUpRight, Flame, Lock, Shield, Swords } from "lucide-react";
import type { BossQuest } from "@/lib/techtree-types";

interface BossQuestsPanelProps {
  quests: BossQuest[];
  onInspectNode: (skillId: string) => void;
}

const DIFFICULTY_STYLES: Record<
  BossQuest["difficulty"],
  { label: string; badgeClass: string }
> = {
  NORMAL: { label: "Normal", badgeClass: "bg-emerald-50 text-emerald-700" },
  EPIC: { label: "Epic", badgeClass: "bg-blue-50 text-blue-700" },
  LEGENDARY: { label: "Legendary", badgeClass: "bg-amber-50 text-amber-800" },
};

export function BossQuestsPanel({ quests, onInspectNode }: BossQuestsPanelProps) {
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

  return (
    <section
      aria-label="Boss Quest Görevleri"
      className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3"
    >
      {quests.map((quest) => {
        const diff = DIFFICULTY_STYLES[quest.difficulty];
        return (
          <article
            key={quest.questId}
            className="surface-paper flex flex-col justify-between rounded-2xl bg-white p-5"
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
    </section>
  );
}
