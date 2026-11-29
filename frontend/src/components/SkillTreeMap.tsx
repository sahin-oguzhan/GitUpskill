"use client";

import { useEffect, useMemo, useState } from "react";
import {
  ArrowRight,
  CheckCircle2,
  FileCode2,
  Lock,
  ShieldAlert,
  Sparkles,
  X,
} from "lucide-react";
import type {
  BossQuest,
  EvaluatedSkillNode,
  NodeStatus,
  SkillCategory,
} from "@/lib/techtree-types";

interface SkillTreeMapProps {
  nodes: EvaluatedSkillNode[];
  bossQuests: BossQuest[];
  selectedNodeId: string | null;
  onSelectNode: (nodeId: string | null) => void;
}

const CATEGORY_META: Record<
  SkillCategory,
  { labelTr: string; shortTr: string; accentBorder: string }
> = {
  BACKEND: { labelTr: "Backend", shortTr: "Backend", accentBorder: "border-l-amber-400/70" },
  FRONTEND: { labelTr: "Frontend", shortTr: "Frontend", accentBorder: "border-l-sky-400/70" },
  DATA_MESSAGING: { labelTr: "Veri & Olay Akışı", shortTr: "Veri/Kafka", accentBorder: "border-l-emerald-400/70" },
  CONTAINERS_ORCHESTRATION: { labelTr: "Konteyner & K8s", shortTr: "Konteyner", accentBorder: "border-l-indigo-400/70" },
  CLOUD_IAC: { labelTr: "Bulut & Terraform", shortTr: "Bulut/IaC", accentBorder: "border-l-orange-400/70" },
  CICD_QUALITY: { labelTr: "CI/CD & Test", shortTr: "CI/CD", accentBorder: "border-l-teal-400/70" },
};

const CATEGORY_ORDER: SkillCategory[] = [
  "BACKEND",
  "FRONTEND",
  "DATA_MESSAGING",
  "CONTAINERS_ORCHESTRATION",
  "CLOUD_IAC",
  "CICD_QUALITY",
];

const STATUS_META: Record<
  NodeStatus,
  { labelTr: string; badgeClass: string; cardClass: string }
> = {
  UNLOCKED: {
    labelTr: "Açık",
    badgeClass: "bg-emerald-950/80 text-emerald-200 border-emerald-500/35",
    cardClass: "border-emerald-500/30 bg-emerald-950/15",
  },
  AVAILABLE: {
    labelTr: "Hazır",
    badgeClass: "bg-sky-950/80 text-sky-200 border-sky-400/35",
    cardClass: "border-sky-400/35 border-dashed bg-sky-950/10",
  },
  LOCKED: {
    labelTr: "Kilitli",
    badgeClass: "bg-zinc-900 text-zinc-400 border-zinc-700",
    cardClass: "border-zinc-800 bg-zinc-950/60 opacity-80",
  },
};

export function SkillTreeMap({
  nodes,
  bossQuests,
  selectedNodeId,
  onSelectNode,
}: SkillTreeMapProps) {
  const [statusFilter, setStatusFilter] = useState<NodeStatus | "ALL">("ALL");
  const [categoryFilter, setCategoryFilter] = useState<SkillCategory | "ALL">("ALL");

  const nodeById = useMemo(
    () => new Map(nodes.map((node) => [node.id, node])),
    [nodes]
  );

  const selectedNode = selectedNodeId ? nodeById.get(selectedNodeId) ?? null : null;
  const matchingQuest = selectedNode
    ? bossQuests.find((q) => q.targetSkillId === selectedNode.id) ?? null
    : null;

  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape" && selectedNodeId) {
        onSelectNode(null);
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [selectedNodeId, onSelectNode]);

  const filteredCategories = useMemo(() => {
    return CATEGORY_ORDER.filter(
      (cat) => categoryFilter === "ALL" || cat === categoryFilter
    )
      .map((category) => {
        const items = nodes
          .filter(
            (n) =>
              n.category === category &&
              (statusFilter === "ALL" || n.status === statusFilter)
          )
          .sort((a, b) => a.tier - b.tier || a.name.localeCompare(b.name));
        return { category, items };
      })
      .filter((group) => group.items.length > 0);
  }, [nodes, categoryFilter, statusFilter]);

  const statusCounts = useMemo(() => {
    return {
      ALL: nodes.length,
      UNLOCKED: nodes.filter((n) => n.status === "UNLOCKED").length,
      AVAILABLE: nodes.filter((n) => n.status === "AVAILABLE").length,
      LOCKED: nodes.filter((n) => n.status === "LOCKED").length,
    };
  }, [nodes]);

  const renderStatusIcon = (status: NodeStatus) => {
    if (status === "UNLOCKED") {
      return <CheckCircle2 className="h-3.5 w-3.5 text-emerald-300" strokeWidth={1.75} aria-hidden="true" />;
    }
    if (status === "AVAILABLE") {
      return <Sparkles className="h-3.5 w-3.5 text-sky-300" strokeWidth={1.75} aria-hidden="true" />;
    }
    return <Lock className="h-3.5 w-3.5 text-zinc-400" strokeWidth={1.75} aria-hidden="true" />;
  };

  return (
    <section aria-labelledby="skill-tree-heading" className="space-y-4">
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h2 id="skill-tree-heading" className="font-display text-xl font-semibold tracking-tight">
            Etkileşimli Skill Tree Haritası
          </h2>
          <p className="text-xs text-muted-foreground">
            Önkoşul zincirlerini, repo kanıtlarını veya Boss Quest hedeflerini görmek için herhangi bir düğümü seçin.
          </p>
        </div>

        {/* Status filter pills — instant feedback per better-ui */}
        <div role="group" aria-label="Durum filtresi" className="flex flex-wrap gap-1.5">
          {(
            [
              { key: "ALL", label: "Tümü" },
              { key: "UNLOCKED", label: "Açık" },
              { key: "AVAILABLE", label: "Hazır" },
              { key: "LOCKED", label: "Kilitli" },
            ] as const
          ).map((item) => {
            const active = statusFilter === item.key;
            return (
              <button
                key={item.key}
                type="button"
                aria-pressed={active}
                onClick={() => setStatusFilter(item.key)}
                className={`tactile-press focus-ring inline-flex min-h-[40px] items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-medium ${
                  active
                    ? "border-foreground/30 bg-foreground text-background"
                    : "border-border bg-card text-muted-foreground hover:text-foreground"
                }`}
              >
                <span>{item.label}</span>
                <span className="tabular-nums font-mono text-[11px] opacity-75">
                  {statusCounts[item.key]}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Category filter strip */}
      <div role="group" aria-label="Kulvar filtresi" className="flex flex-wrap gap-1.5">
        <button
          type="button"
          aria-pressed={categoryFilter === "ALL"}
          onClick={() => setCategoryFilter("ALL")}
          className={`tactile-press focus-ring min-h-[36px] rounded-md border px-2.5 py-1 text-xs font-medium ${
            categoryFilter === "ALL"
              ? "border-ring/60 bg-secondary text-foreground"
              : "border-border bg-transparent text-muted-foreground hover:text-foreground"
          }`}
        >
          Tüm Kulvarlar
        </button>
        {CATEGORY_ORDER.map((cat) => {
          const active = categoryFilter === cat;
          return (
            <button
              key={cat}
              type="button"
              aria-pressed={active}
              onClick={() => setCategoryFilter(cat)}
              className={`tactile-press focus-ring min-h-[36px] rounded-md border px-2.5 py-1 text-xs font-medium ${
                active
                  ? "border-ring/60 bg-secondary text-foreground"
                  : "border-border bg-transparent text-muted-foreground hover:text-foreground"
              }`}
            >
              {CATEGORY_META[cat].shortTr}
            </button>
          );
        })}
      </div>

      {/* Skill Tree DAG Grid + Node Inspector */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-[1fr_340px]">
        <div className="space-y-4">
          {filteredCategories.length === 0 ? (
            <div className="rounded-xl border border-dashed border-border bg-card/50 p-8 text-center">
              <p className="text-sm font-medium text-foreground">
                Seçili filtre kombinasyonuna uygun yetkinlik düğümü bulunamadı.
              </p>
              <button
                type="button"
                onClick={() => {
                  setStatusFilter("ALL");
                  setCategoryFilter("ALL");
                }}
                className="tactile-press focus-ring mt-3 inline-flex min-h-[40px] items-center rounded-lg border border-border bg-secondary px-3 py-1.5 text-xs font-medium text-foreground"
              >
                Filtreleri Temizle
              </button>
            </div>
          ) : (
            filteredCategories.map(({ category, items }) => (
              <div
                key={category}
                className={`surface-elevated rounded-xl bg-card/90 p-4 border-l-2 ${CATEGORY_META[category].accentBorder}`}
              >
                <div className="mb-3 flex items-center justify-between">
                  <h3 className="font-display text-sm font-semibold tracking-tight text-foreground">
                    {CATEGORY_META[category].labelTr}
                  </h3>
                  <span className="tabular-nums font-mono text-[11px] text-muted-foreground">
                    {items.filter((i) => i.status === "UNLOCKED").length}/{items.length} açık
                  </span>
                </div>

                <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2 lg:grid-cols-3">
                  {items.map((node) => {
                    const isSelected = selectedNodeId === node.id;
                    const meta = STATUS_META[node.status];
                    const prereqNames = node.prerequisites
                      .map((id) => nodeById.get(id)?.name ?? id)
                      .join(", ");

                    return (
                      <button
                        key={node.id}
                        type="button"
                        aria-pressed={isSelected}
                        onClick={() => onSelectNode(isSelected ? null : node.id)}
                        className={`tactile-press hover-lift focus-ring group flex min-h-[108px] flex-col justify-between rounded-xl border p-3.5 text-left ${
                          meta.cardClass
                        } ${isSelected ? "ring-2 ring-ring" : ""}`}
                      >
                        <div className="flex items-start justify-between gap-2">
                          <div className="min-w-0">
                            <p className="truncate font-display text-sm font-semibold text-foreground">
                              {node.name}
                            </p>
                            <p className="mt-0.5 font-mono text-[10px] uppercase tracking-wider text-muted-foreground">
                              Tier {node.tier}
                            </p>
                          </div>
                          <span
                            className={`inline-flex shrink-0 items-center gap-1 rounded-full border px-2 py-0.5 font-mono text-[10px] font-semibold ${meta.badgeClass}`}
                          >
                            {renderStatusIcon(node.status)}
                            <span>{meta.labelTr}</span>
                          </span>
                        </div>

                        {prereqNames ? (
                          <p className="mt-2 truncate font-mono text-[11px] text-muted-foreground">
                            Önkoşul: {prereqNames}
                          </p>
                        ) : (
                          <p className="mt-2 font-mono text-[11px] text-muted-foreground">
                            Kök düğüm
                          </p>
                        )}

                        <div className="mt-3 flex items-center justify-between gap-2">
                          {/* Mastery Pips (0..5) */}
                          <div
                            className="flex items-center gap-1"
                            aria-label={`Ustalık seviyesi ${node.masteryLevel} / 5`}
                          >
                            {[1, 2, 3, 4, 5].map((pip) => (
                              <span
                                key={pip}
                                aria-hidden="true"
                                className={`h-1.5 w-3.5 rounded-full ${
                                  pip <= node.masteryLevel
                                    ? "bg-emerald-400"
                                    : "bg-white/10"
                                }`}
                              />
                            ))}
                          </div>
                          <span className="tabular-nums font-mono text-[11px] text-muted-foreground">
                            {node.xp}/{node.maxXp} XP
                          </span>
                        </div>
                      </button>
                    );
                  })}
                </div>
              </div>
            ))
          )}
        </div>

        {/* Sticky Node Inspector Drawer/Panel with overscroll-behavior: contain */}
        <aside
          aria-label="Seçili düğüm detayları"
          className="surface-elevated h-fit rounded-xl bg-card p-5 xl:sticky xl:top-6 xl:max-h-[calc(100vh-3rem)] xl:overflow-y-auto xl:overscroll-contain"
        >
          {!selectedNode ? (
            <div className="space-y-3 py-4 text-center">
              <FileCode2
                className="mx-auto h-8 w-8 text-muted-foreground"
                strokeWidth={1.5}
                aria-hidden="true"
              />
              <h3 className="font-display text-sm font-semibold text-foreground">
                Düğüm İnceleyici
              </h3>
              <p className="text-xs leading-relaxed text-muted-foreground">
                Kanıt dosyalarını (<code className="font-mono">pom.xml</code>,{" "}
                <code className="font-mono">Dockerfile</code>,{" "}
                <code className="font-mono">*.tf</code>) veya kilit açma Boss Quest
                görevini görmek için haritadan bir düğüm seçin.
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span
                    className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 font-mono text-[10px] font-semibold ${STATUS_META[selectedNode.status].badgeClass}`}
                  >
                    {renderStatusIcon(selectedNode.status)}
                    <span>{STATUS_META[selectedNode.status].labelTr}</span>
                  </span>
                  <h3 className="mt-2 font-display text-lg font-semibold text-foreground">
                    {selectedNode.name}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => onSelectNode(null)}
                  aria-label="Düğüm inceleyiciyi kapat"
                  className="tactile-press focus-ring inline-flex h-10 w-10 items-center justify-center rounded-lg border border-border bg-secondary text-muted-foreground hover:text-foreground"
                >
                  <X className="h-4 w-4" strokeWidth={1.75} aria-hidden="true" />
                </button>
              </div>

              <p className="text-xs leading-relaxed text-muted-foreground">
                {selectedNode.summary}
              </p>

              {/* XP Breakdown */}
              <div className="rounded-lg border border-border bg-background/60 p-3">
                <div className="flex items-center justify-between font-mono text-xs">
                  <span className="text-muted-foreground">Düğüm XP</span>
                  <span className="tabular-nums font-semibold text-foreground">
                    {selectedNode.xp} / {selectedNode.maxXp} XP
                  </span>
                </div>
                <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                  <div
                    className="h-full rounded-full bg-emerald-400"
                    style={{
                      width: `${Math.min(100, Math.round((selectedNode.xp / Math.max(1, selectedNode.maxXp)) * 100))}%`,
                    }}
                  />
                </div>
              </div>

              {/* Prerequisites Navigation */}
              {selectedNode.prerequisites.length > 0 && (
                <div className="space-y-2">
                  <h4 className="font-mono text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                    Önkoşullar
                  </h4>
                  <div className="flex flex-wrap gap-1.5">
                    {selectedNode.prerequisites.map((prereqId) => {
                      const prereq = nodeById.get(prereqId);
                      return (
                        <button
                          key={prereqId}
                          type="button"
                          onClick={() => onSelectNode(prereqId)}
                          className="tactile-press focus-ring inline-flex min-h-[36px] items-center gap-1 rounded-md border border-border bg-secondary px-2.5 py-1 text-xs font-medium text-foreground hover:bg-accent"
                        >
                          <span>{prereq?.name ?? prereqId}</span>
                          <ArrowRight className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* Detected Repo Evidences */}
              {selectedNode.evidences.length > 0 ? (
                <div className="space-y-2">
                  <h4 className="font-mono text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                    Tespit Edilen Repo Kanıtları
                  </h4>
                  <ul className="space-y-2">
                    {selectedNode.evidences.map((ev, idx) => (
                      <li
                        key={`${ev.repositoryName}-${ev.filePath}-${idx}`}
                        className="rounded-lg border border-border bg-background/60 p-2.5 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="truncate font-mono font-semibold text-foreground">
                            {ev.repositoryName}
                          </span>
                          <span className="tabular-nums shrink-0 font-mono text-[11px] text-emerald-300">
                            +{ev.xpAwarded} XP
                          </span>
                        </div>
                        <p className="mt-0.5 truncate font-mono text-[11px] text-muted-foreground">
                          {ev.filePath}
                        </p>
                        <p className="mt-1 text-muted-foreground">{ev.summary}</p>
                      </li>
                    ))}
                  </ul>
                </div>
              ) : (
                <div className="space-y-2 rounded-lg border border-amber-500/25 bg-amber-950/15 p-3.5">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-amber-200">
                    <ShieldAlert className="h-4 w-4 shrink-0" strokeWidth={1.75} aria-hidden="true" />
                    <span>
                      {matchingQuest
                        ? `Boss Quest: ${matchingQuest.bossTitle}`
                        : "Bu düğüm henüz kilitli"}
                    </span>
                  </div>
                  {matchingQuest ? (
                    <>
                      <p className="text-xs text-muted-foreground">{matchingQuest.brief}</p>
                      <p className="font-mono text-[11px] text-amber-200">
                        Hedef Dosya: {matchingQuest.deliverableArtifact} • +{matchingQuest.xpReward} XP
                      </p>
                      <ul className="list-disc space-y-1 pl-4 text-xs text-muted-foreground">
                        {matchingQuest.acceptanceCriteria.map((criterion) => (
                          <li key={criterion}>{criterion}</li>
                        ))}
                      </ul>
                    </>
                  ) : (
                    <p className="text-xs text-muted-foreground">
                      Bu düğümü açmak için ilgili teknoloji manifestini içeren herkese açık bir depo yayınlayın.
                    </p>
                  )}
                </div>
              )}
            </div>
          )}
        </aside>
      </div>
    </section>
  );
}
