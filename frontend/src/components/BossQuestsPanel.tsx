"use client";

import { ArrowUpRight, Flame, Lock, Shield, Swords } from "lucide-react";
import type { BossQuest } from "@/lib/techtree-types";

interface BossQuestsPanelProps {
  quests: BossQuest[];
  onInspectNode: (skillId: string) => void;
}

const DIFFICULTY_STYLES: Record<
  BossQuest["difficulty"],
  { label: string; badge: string }
> = {
  NORMAL: {
    label: "Normal",
    badge: "bg-emerald-950/80 text-emerald-200 border-emerald-500/35",
  },
  EPIC: {
    label: "Epic",
    badge: "bg-sky-950/80 text-sky-200 border-sky-400/35",
  },
  LEGENDARY: {
    label: "Legendary",
    badge: "bg-amber-950/80 text-amber-200 border-amber-400/40",
  },
};

export function BossQuestsPanel({ quests, onInspectNode }: BossQuestsPanelProps) {
  return (
    <section aria-labelledby="boss-quests-heading" className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h2 id="boss-quests-heading" className="font-display text-xl font-semibold tracking-tight">
            Boss Quest Görevleri
          </h2>
          <p className="text-xs text-muted-foreground">
            Kilitli yetkinlik düğümlerini açmak ve bir üst aşama çerçevesine (Bronze → Grand Architect) yükselmek için üretilen somut mühendislik görevleri.
          </p>
        </div>
        <span className="tabular-nums rounded-full border border-border bg-secondary px-3 py-1 font-mono text-xs text-muted-foreground">
          {quests.length} Aktif Görev
        </span>
      </div>

      {quests.length === 0 ? (
        <div className="surface-elevated rounded-xl bg-card p-6 text-center">
          <p className="font-display text-sm font-semibold text-foreground">
            Tüm Skill Tree Düğümleri Açıldı
          </p>
          <p className="mt-1 text-xs text-muted-foreground">
            Katalogdaki her yetkinlik kanıtlandı — Grand Architect ustalığına ulaştınız.
          </p>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          {quests.map((quest) => {
            const diff = DIFFICULTY_STYLES[quest.difficulty];
            return (
              <article
                key={quest.questId}
                className="surface-elevated flex flex-col justify-between rounded-xl bg-card p-4"
              >
                <div className="space-y-3">
                  <div className="flex items-center justify-between gap-2">
                    <span
                      className={`inline-flex items-center gap-1 rounded-full border px-2.5 py-0.5 font-mono text-[10px] font-semibold uppercase ${diff.badge}`}
                    >
                      {quest.difficulty === "LEGENDARY" ? (
                        <Flame className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                      ) : quest.difficulty === "EPIC" ? (
                        <Swords className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                      ) : (
                        <Shield className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                      )}
                      <span>{diff.label}</span>
                    </span>
                    <span className="tabular-nums font-mono text-xs font-semibold text-amber-300">
                      +{quest.xpReward} XP
                    </span>
                  </div>

                  <div>
                    <h3 className="font-display text-base font-semibold text-foreground">
                      {quest.bossTitle}
                    </h3>
                    <p className="mt-0.5 font-mono text-[11px] text-muted-foreground">
                      Hedef: {quest.targetSkillName}
                    </p>
                  </div>

                  <p className="text-xs leading-relaxed text-muted-foreground">
                    {quest.brief}
                  </p>

                  <div className="rounded-lg border border-border bg-background/60 px-2.5 py-2 font-mono text-[11px] text-foreground">
                    Teslim Dosyası: <span className="text-sky-300">{quest.deliverableArtifact}</span>
                  </div>

                  <ul className="space-y-1 text-xs text-muted-foreground">
                    {quest.acceptanceCriteria.map((item) => (
                      <li key={item} className="flex items-start gap-2">
                        <span
                          aria-hidden="true"
                          className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-muted-foreground/60"
                        />
                        <span>{item}</span>
                      </li>
                    ))}
                  </ul>
                </div>

                <div className="mt-4 flex items-center justify-between gap-2 border-t border-border pt-3">
                  <span className="inline-flex items-center gap-1 font-mono text-[11px] text-muted-foreground">
                    {quest.prerequisitesMet ? (
                      <span className="text-emerald-300">Önkoşullar hazır</span>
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
                    className="tactile-press focus-ring inline-flex min-h-[36px] items-center gap-1 rounded-lg border border-border bg-secondary px-2.5 py-1 text-xs font-medium text-foreground hover:bg-accent"
                  >
                    <span>Düğümü Gör</span>
                    <ArrowUpRight className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}
    </section>
  );
}
