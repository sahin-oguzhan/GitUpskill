"use client";

import { useEffect, useMemo, useState } from "react";
import {
  ArrowRight,
  Check,
  CircleDashed,
  FileCode2,
  Lock,
  ShieldAlert,
  X,
} from "lucide-react";
import type {
  BossQuest,
  CharacterRankCode,
  CharacterRankView,
  EvaluatedSkillNode,
  NodeStatus,
  SkillEdge,
} from "@/lib/gitupskill-types";
import {
  getLocalizedQuestBrief,
  getLocalizedSkillSummary,
  useI18n,
} from "@/lib/i18n";

export interface SkillTreeLevelSummary {
  level: number;
  characterRank: CharacterRankView;
  totalXp: number;
  currentLevelFloorXp: number;
  nextLevelXp: number;
  progressPercent: number;
}

interface SkillTreeMapProps {
  nodes: EvaluatedSkillNode[];
  edges: SkillEdge[];
  bossQuests: BossQuest[];
  selectedNodeId: string | null;
  onSelectNode: (nodeId: string | null) => void;
  levelSummary?: SkillTreeLevelSummary;
}

const RANK_PROGRESS_STYLE: Record<
  CharacterRankCode,
  { badge: string; dot: string; bar: string; pctText: string }
> = {
  GRAND_ARCHITECT: {
    badge: "border-purple-300/70 bg-purple-50/80 text-purple-800",
    dot: "bg-purple-600",
    bar: "bg-purple-600",
    pctText: "text-purple-800",
  },
  DIAMOND: {
    badge: "border-blue-400/75 bg-blue-50/90 text-[#1E40AF]",
    dot: "bg-[#1D4ED8]",
    bar: "bg-[#2563EB]",
    pctText: "text-[#1E40AF]",
  },
  PLATINUM: {
    badge: "border-[#5EEAD4]/85 bg-[#F0FDFA]/90 text-[#0F766E]",
    dot: "bg-[#14B8A6]",
    bar: "bg-[#14B8A6]",
    pctText: "text-[#0F766E]",
  },
  GOLD: {
    badge: "border-amber-300/80 bg-amber-50/80 text-amber-800",
    dot: "bg-amber-500",
    bar: "bg-amber-500",
    pctText: "text-amber-800",
  },
  SILVER: {
    badge: "border-slate-300/80 bg-slate-100/80 text-slate-700",
    dot: "bg-slate-400",
    bar: "bg-slate-500",
    pctText: "text-slate-700",
  },
  BRONZE: {
    badge: "border-[#D9A782]/70 bg-[#FBF2EB] text-[#8E4B23]",
    dot: "bg-[#B87344]",
    bar: "bg-[#B87344]",
    pctText: "text-[#8E4B23]",
  },
};

const CANVAS_W = 760;
const CANVAS_H = 1004;
const NODE_W = 204;
const NODE_H = 54;

const COL_X = [18, 278, 538] as const;

/**
 * Hand-crafted zero-crossing 31-node DAG layout across 3 depth columns (Root -> Core -> Advanced).
 * Keeps every prerequisite branch crystal-clear and readable across all 6 verticals.
 */
const NODE_POSITIONS: Record<string, { x: number; y: number }> = {
  // Backend & API (10 nodes)
  "java-core": { x: COL_X[0], y: 34 },
  "spring-boot": { x: COL_X[1], y: 34 },
  "api-security": { x: COL_X[2], y: 34 },
  "python-core": { x: COL_X[0], y: 100 },
  "python-web": { x: COL_X[1], y: 100 },
  "graphql-grpc": { x: COL_X[2], y: 100 },
  "nodejs-backend": { x: COL_X[0], y: 166 },
  "go-backend": { x: COL_X[1], y: 166 },
  "dotnet-backend": { x: COL_X[2], y: 166 },
  "rust-systems": { x: COL_X[0], y: 232 },

  // Frontend & Mobile (9 nodes — clean zero-crossing fan from TypeScript)
  typescript: { x: COL_X[0], y: 324 },
  react: { x: COL_X[1], y: 324 },
  nextjs: { x: COL_X[2], y: 324 },
  "vue-nuxt": { x: COL_X[1], y: 390 },
  "state-data-layer": { x: COL_X[2], y: 390 },
  angular: { x: COL_X[1], y: 456 },
  "tailwind-css": { x: COL_X[2], y: 456 },
  svelte: { x: COL_X[1], y: 522 },
  "mobile-cross": { x: COL_X[2], y: 522 },

  // Veri & Mesajlaşma (5 nodes)
  postgresql: { x: COL_X[0], y: 614 },
  redis: { x: COL_X[1], y: 614 },
  "apache-kafka": { x: COL_X[2], y: 614 },
  mongodb: { x: COL_X[0], y: 680 },
  "search-vector-db": { x: COL_X[1], y: 680 },

  // Konteyner & Bulut IaC (5 nodes)
  docker: { x: COL_X[0], y: 772 },
  kubernetes: { x: COL_X[1], y: 772 },
  "aws-cloud": { x: COL_X[2], y: 772 },
  terraform: { x: COL_X[1], y: 838 },
  "gcp-azure-cloud": { x: COL_X[2], y: 838 },

  // CI/CD & Test (2 nodes)
  "github-actions": { x: COL_X[0], y: 930 },
  "automated-testing": { x: COL_X[1], y: 930 },
};

const LANE_BANDS = [
  { key: "BACKEND", labelTr: "Backend & API", labelEn: "Backend & API", y: 14 },
  { key: "FRONTEND", labelTr: "Frontend & Mobile", labelEn: "Frontend & Mobile", y: 304 },
  { key: "DATA_MESSAGING", labelTr: "Veri & Mesajlaşma", labelEn: "Data & Messaging", y: 594 },
  { key: "CONTAINERS_CLOUD", labelTr: "Konteyner & Bulut", labelEn: "Containers & Cloud", y: 752 },
  { key: "CICD_QUALITY", labelTr: "CI/CD & Test", labelEn: "CI/CD & Quality", y: 910 },
] as const;

export function SkillTreeMap({
  nodes,
  edges,
  bossQuests,
  selectedNodeId,
  onSelectNode,
  levelSummary,
}: SkillTreeMapProps) {
  const { locale, t, formatNumber } = useI18n();
  const [statusFilter, setStatusFilter] = useState<NodeStatus | "ALL">("ALL");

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

  const statusCounts = useMemo(
    () => ({
      ALL: nodes.length,
      UNLOCKED: nodes.filter((n) => n.status === "UNLOCKED").length,
      AVAILABLE: nodes.filter((n) => n.status === "AVAILABLE").length,
      LOCKED: nodes.filter((n) => n.status === "LOCKED").length,
    }),
    [nodes]
  );

  // Connected edges touching the currently selected node for crisp visual focus
  const highlightedEdgeKeys = useMemo(() => {
    if (!selectedNodeId) return new Set<string>();
    const set = new Set<string>();
    for (const edge of edges) {
      if (edge.fromNodeId === selectedNodeId || edge.toNodeId === selectedNodeId) {
        set.add(`${edge.fromNodeId}->${edge.toNodeId}`);
      }
    }
    return set;
  }, [edges, selectedNodeId]);

  const renderStatusBadgeIcon = (status: NodeStatus) => {
    if (status === "UNLOCKED") {
      return (
        <span className="inline-grid h-5 w-5 shrink-0 place-items-center rounded-full bg-emerald-600 text-white leading-none">
          <Check className="block h-3 w-3 translate-y-[0.5px]" strokeWidth={2.75} aria-hidden="true" />
        </span>
      );
    }
    if (status === "AVAILABLE") {
      return (
        <span className="inline-grid h-5 w-5 shrink-0 place-items-center rounded-full bg-blue-50 text-blue-600 ring-1 ring-inset ring-blue-500/50 leading-none">
          <CircleDashed className="block h-3.5 w-3.5" strokeWidth={2.25} aria-hidden="true" />
        </span>
      );
    }
    return (
      <span className="inline-grid h-5 w-5 shrink-0 place-items-center rounded-full bg-[#EAE9E4] text-[#8B8E95] leading-none">
        <Lock className="block h-2.5 w-2.5" strokeWidth={2.25} aria-hidden="true" />
      </span>
    );
  };

  const xpSummary = levelSummary
    ? (() => {
        const clampedPct = Math.max(0, Math.min(100, levelSummary.progressPercent));
        const remainingXp = Math.max(0, levelSummary.nextLevelXp - levelSummary.totalXp);
        const style = RANK_PROGRESS_STYLE[levelSummary.characterRank.code];
        return { clampedPct, remainingXp, style };
      })()
    : null;

  return (
    <section aria-label={t.skillTree.mapAria} className="space-y-4">
      {/* Level & XP Progress Strip */}
      {levelSummary && xpSummary && (
        <div className="surface-paper rounded-2xl bg-card px-4 py-3.5 space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex flex-wrap items-center gap-2">
              <span
                className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-semibold ${xpSummary.style.badge}`}
              >
                <span
                  aria-hidden="true"
                  className={`h-1.5 w-1.5 rounded-full ${xpSummary.style.dot}`}
                />
                <span>
                  {locale === "en"
                    ? levelSummary.characterRank.titleEn
                    : levelSummary.characterRank.titleTr}
                </span>
              </span>
              <span className="font-display text-sm font-bold text-foreground tabular-nums">
                {t.skillTree.levelLabel(levelSummary.level)}
              </span>
              <span className="text-muted-foreground" aria-hidden="true">
                ·
              </span>
              <span className="font-mono text-xs tabular-nums text-muted-foreground">
                <strong className="font-semibold text-foreground">
                  {formatNumber(levelSummary.totalXp)}
                </strong>{" "}
                / {formatNumber(levelSummary.nextLevelXp)} XP
              </span>
            </div>

            <div className="flex items-center gap-2.5 text-xs tabular-nums">
              <span className="text-muted-foreground">
                {xpSummary.remainingXp > 0
                  ? t.skillTree.nextLevelXp(formatNumber(xpSummary.remainingXp))
                  : t.skillTree.maxRankReached}
              </span>
              <span className={`font-mono font-bold ${xpSummary.style.pctText}`}>
                {locale === "en"
                  ? `${xpSummary.clampedPct}%`
                  : `%${xpSummary.clampedPct}`}
              </span>
            </div>
          </div>

          <div
            role="progressbar"
            aria-valuenow={xpSummary.clampedPct}
            aria-valuemin={0}
            aria-valuemax={100}
            aria-label={t.skillTree.levelProgressAria}
            className="h-2 w-full overflow-hidden rounded-full bg-secondary"
          >
            <div
              className={`h-full rounded-full transition-[width] duration-400 ease-out ${xpSummary.style.bar}`}
              style={{ width: `${xpSummary.clampedPct}%` }}
            />
          </div>
        </div>
      )}

      {/* Compact Toolbar: Status Filter + Legend */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div
          role="group"
          aria-label={t.skillTree.legendAria}
          className="inline-flex flex-wrap items-center gap-1 rounded-xl border border-border bg-card p-1"
        >
          {(
            [
              { key: "ALL", label: t.leaderboard.allRanks },
              { key: "UNLOCKED", label: t.statuses.UNLOCKED },
              { key: "AVAILABLE", label: t.statuses.AVAILABLE },
              { key: "LOCKED", label: t.statuses.LOCKED },
            ] as const
          ).map((item) => {
            const active = statusFilter === item.key;
            return (
              <button
                key={item.key}
                type="button"
                aria-pressed={active}
                onClick={() => setStatusFilter(item.key)}
                className={`tactile-press focus-ring inline-flex min-h-[34px] items-center gap-1.5 rounded-lg px-3 py-1 text-xs font-medium ${
                  active
                    ? "bg-[#16181D] text-white"
                    : "text-muted-foreground hover:bg-secondary hover:text-foreground"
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

        {/* Minimal Map Legend */}
        <div className="flex flex-wrap items-center gap-4 text-xs leading-none text-muted-foreground">
          <span className="inline-flex items-center gap-1.5">
            <span aria-hidden="true" className="inline-block h-2.5 w-2.5 shrink-0 rounded-full bg-emerald-600" />
            <span>{t.statuses.UNLOCKED}</span>
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span aria-hidden="true" className="inline-block h-2.5 w-2.5 shrink-0 rounded-full border-[1.5px] border-dashed border-blue-600 bg-blue-50" />
            <span>{t.statuses.AVAILABLE}</span>
          </span>
          <span className="inline-flex items-center gap-1.5">
            <span aria-hidden="true" className="inline-block h-2.5 w-2.5 shrink-0 rounded-full bg-[#C9C7BE]" />
            <span>{t.statuses.LOCKED}</span>
          </span>
        </div>
      </div>

      {/* Main Layout: Connected Visual Tree Canvas + Calm Sticky Inspector */}
      <div className="grid grid-cols-1 gap-5 xl:grid-cols-[1fr_320px]">
        {/* Interactive Connected Tree Canvas */}
        <div className="surface-paper skill-canvas-grid overflow-x-auto rounded-2xl p-3 sm:p-4">
          <p className="mb-2 text-center text-[11px] font-medium text-muted-foreground md:hidden">
            {locale === "en"
              ? "Swipe horizontally to explore the map ↔"
              : "Haritayı görmek için yatay kaydırabilirsin ↔"}
          </p>
          <div
            className="relative mx-auto min-w-[660px]"
            style={{ aspectRatio: `${CANVAS_W} / ${CANVAS_H}` }}
          >
            {/* Subtle Swimlane Labels & Horizontal Dividers */}
            <svg
              viewBox={`0 0 ${CANVAS_W} ${CANVAS_H}`}
              aria-hidden="true"
              className="pointer-events-none absolute inset-0 h-full w-full"
            >
              {/* Track labels & quiet separator lines */}
              {LANE_BANDS.map((lane, idx) => (
                <g key={lane.key}>
                  {idx > 0 && (
                    <line
                      x1="14"
                      y1={lane.y - 10}
                      x2={CANVAS_W - 14}
                      y2={lane.y - 10}
                      stroke="#E3E1DA"
                      strokeWidth="1"
                    />
                  )}
                  <text
                    x="18"
                    y={lane.y + 8}
                    fill="#7A7F8A"
                    fontFamily="var(--font-jetbrains-mono), monospace"
                    fontSize="10"
                    fontWeight="600"
                    letterSpacing="0.06em"
                  >
                    {(locale === "en" ? lane.labelEn : lane.labelTr).toUpperCase()}
                  </text>
                </g>
              ))}

              {/* Smooth Cubic Bézier Branch Connectors between Prerequisite Nodes */}
              {edges.map((edge) => {
                const fromPos = NODE_POSITIONS[edge.fromNodeId];
                const toPos = NODE_POSITIONS[edge.toNodeId];
                if (!fromPos || !toPos) return null;

                const fromNode = nodeById.get(edge.fromNodeId);
                const toNode = nodeById.get(edge.toNodeId);
                const key = `${edge.fromNodeId}->${edge.toNodeId}`;
                const isHighlighted = highlightedEdgeKeys.has(key);

                const x1 = fromPos.x + NODE_W;
                const y1 = fromPos.y + NODE_H / 2;
                const x2 = toPos.x;
                const y2 = toPos.y + NODE_H / 2;
                const cpx = (x1 + x2) / 2;
                const d = `M ${x1} ${y1} C ${cpx} ${y1}, ${cpx} ${y2}, ${x2} ${y2}`;

                const bothUnlocked =
                  fromNode?.status === "UNLOCKED" && toNode?.status === "UNLOCKED";
                const readyBranch =
                  fromNode?.status === "UNLOCKED" && toNode?.status === "AVAILABLE";

                let stroke = "#D0CEC6";
                let strokeWidth = 1.6;
                let dashArray: string | undefined;

                if (bothUnlocked) {
                  stroke = "#059669";
                  strokeWidth = isHighlighted ? 2.8 : 2.1;
                } else if (readyBranch) {
                  stroke = "#2563EB";
                  strokeWidth = isHighlighted ? 2.5 : 1.8;
                  dashArray = "5 4";
                } else if (isHighlighted) {
                  stroke = "#64748B";
                  strokeWidth = 2.2;
                }

                const dimByFilter =
                  statusFilter !== "ALL" &&
                  fromNode?.status !== statusFilter &&
                  toNode?.status !== statusFilter;

                return (
                  <g key={key} opacity={dimByFilter ? 0.22 : 1}>
                    <path
                      d={d}
                      fill="none"
                      stroke={stroke}
                      strokeWidth={strokeWidth}
                      strokeDasharray={dashArray}
                      strokeLinecap="round"
                    />
                    <circle cx={x1} cy={y1} r="2.5" fill={stroke} />
                    <circle cx={x2} cy={y2} r="3" fill={stroke} />
                  </g>
                );
              })}
            </svg>

            {/* Accessible Interactive Skill Nodes Positioned Directly on Tree Coordinates */}
            {nodes.map((node) => {
              const pos = NODE_POSITIONS[node.id];
              if (!pos) return null;

              const isSelected = selectedNodeId === node.id;
              const matchesFilter =
                statusFilter === "ALL" || node.status === statusFilter;

              let tileStyle =
                "border-[#DCDAD2] bg-[#FAF9F6] text-[#6B707B] hover:border-[#BDBAB0]";
              if (node.status === "UNLOCKED") {
                tileStyle =
                  "border-emerald-600/35 bg-card text-[#16181D] shadow-sm hover:border-emerald-600/70";
              } else if (node.status === "AVAILABLE") {
                tileStyle =
                  "border-dashed border-blue-500/60 bg-card text-[#16181D] hover:border-blue-600";
              }

              return (
                <button
                  key={node.id}
                  type="button"
                  aria-pressed={isSelected}
                  onClick={() => onSelectNode(isSelected ? null : node.id)}
                  style={{
                    left: `${(pos.x / CANVAS_W) * 100}%`,
                    top: `${(pos.y / CANVAS_H) * 100}%`,
                    width: `${(NODE_W / CANVAS_W) * 100}%`,
                    height: `${(NODE_H / CANVAS_H) * 100}%`,
                  }}
                  className={`tactile-press focus-ring absolute flex flex-col items-stretch justify-between rounded-xl border px-3 py-2 text-left ${tileStyle} ${
                    isSelected
                      ? "z-20 ring-2 ring-emerald-600 ring-offset-2 ring-offset-[#F3F3EF]"
                      : "z-10"
                  } ${matchesFilter ? "opacity-100" : "opacity-30"}`}
                >
                  <div className="flex w-full items-center justify-between gap-2">
                    <span className="min-w-0 truncate text-xs font-semibold leading-none">
                      {node.name}
                    </span>
                    {renderStatusBadgeIcon(node.status)}
                  </div>

                  <div className="flex w-full items-center justify-between gap-2">
                    <div
                      className="flex items-center gap-0.5"
                      aria-label={`${t.skillTree.masteryLabel} ${node.masteryLevel} / 5`}
                    >
                      {[1, 2, 3, 4, 5].map((pip) => (
                        <span
                          key={pip}
                          aria-hidden="true"
                          className={`h-1 w-2.5 rounded-full ${
                            pip <= node.masteryLevel
                              ? "bg-emerald-600"
                              : "bg-[#E2E0D8]"
                          }`}
                        />
                      ))}
                    </div>
                    <span className="tabular-nums font-mono text-[10px] text-muted-foreground">
                      {node.xp > 0 ? `${node.xp} XP` : t.statuses[node.status]}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>
        </div>

        {/* Sticky Node Inspector Card */}
        <aside
          aria-label={t.skillTree.inspectorTitle}
          className="surface-paper h-fit rounded-2xl bg-card p-5 xl:sticky xl:top-6 xl:max-h-[calc(100vh-3rem)] xl:overflow-y-auto xl:overscroll-contain"
        >
          {!selectedNode ? (
            <div className="space-y-2.5 py-8 text-center">
              <FileCode2
                className="mx-auto h-6 w-6 text-muted-foreground"
                strokeWidth={1.5}
                aria-hidden="true"
              />
              <p className="text-sm font-semibold text-foreground">
                {t.skillTree.emptyInspectorTitle}
              </p>
              <p className="text-xs leading-relaxed text-muted-foreground">
                {t.skillTree.emptyInspectorBody}
              </p>
            </div>
          ) : (
            <div className="space-y-4">
              <div className="flex items-start justify-between gap-2">
                <div>
                  <span
                    className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-[11px] font-medium ${
                      selectedNode.status === "UNLOCKED"
                        ? "bg-emerald-50 text-emerald-700"
                        : selectedNode.status === "AVAILABLE"
                          ? "bg-blue-50 text-blue-700"
                          : "bg-secondary text-muted-foreground"
                    }`}
                  >
                    <span>{t.statuses[selectedNode.status]}</span>
                    <span>·</span>
                    <span>{t.skillTree.tierLabel(selectedNode.tier)}</span>
                  </span>
                  <h3 className="mt-2 font-display text-lg font-bold tracking-tight text-foreground">
                    {selectedNode.name}
                  </h3>
                </div>
                <button
                  type="button"
                  onClick={() => onSelectNode(null)}
                  aria-label={t.skillTree.closeInspectorAria}
                  className="tactile-press focus-ring inline-flex h-8 w-8 items-center justify-center rounded-lg text-muted-foreground hover:bg-secondary hover:text-foreground"
                >
                  <X className="h-4 w-4" strokeWidth={1.75} aria-hidden="true" />
                </button>
              </div>

              <p className="text-xs leading-relaxed text-muted-foreground">
                {getLocalizedSkillSummary(selectedNode.id, selectedNode.summary, locale)}
              </p>

              {/* Node XP Progress */}
              <div className="rounded-xl border border-border bg-[#F6F5F0] p-3">
                <div className="flex items-center justify-between font-mono text-xs">
                  <span className="text-muted-foreground">{t.skillTree.xpLabel}</span>
                  <span className="tabular-nums font-semibold text-foreground">
                    {selectedNode.xp} / {selectedNode.maxXp} XP
                  </span>
                </div>
                <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-[#E6E4DC]">
                  <div
                    className="h-full rounded-full bg-emerald-600"
                    style={{
                      width: `${Math.min(100, Math.round((selectedNode.xp / Math.max(1, selectedNode.maxXp)) * 100))}%`,
                    }}
                  />
                </div>
              </div>

              {/* Prerequisites Jump Chips */}
              {selectedNode.prerequisites.length > 0 && (
                <div className="space-y-1.5">
                  <h4 className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                    {t.skillTree.prerequisitesLabel}
                  </h4>
                  <div className="flex flex-wrap gap-1.5">
                    {selectedNode.prerequisites.map((prereqId) => {
                      const prereq = nodeById.get(prereqId);
                      return (
                        <button
                          key={prereqId}
                          type="button"
                          onClick={() => onSelectNode(prereqId)}
                          className="tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1 rounded-lg border border-border bg-[#F6F5F0] px-2.5 py-1 text-xs font-medium text-foreground hover:bg-secondary"
                        >
                          <span>{prereq?.name ?? prereqId}</span>
                          <ArrowRight className="h-3 w-3 text-muted-foreground" strokeWidth={1.75} aria-hidden="true" />
                        </button>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* Repo Evidences or Unlock Quest */}
              {selectedNode.evidences.length > 0 ? (
                <div className="space-y-2">
                  <h4 className="text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                    {t.skillTree.evidencesTitle(selectedNode.evidences.length)}
                  </h4>
                  <ul className="space-y-2">
                    {selectedNode.evidences.map((ev, idx) => (
                      <li
                        key={`${ev.repositoryName}-${ev.filePath}-${idx}`}
                        className="rounded-xl border border-border bg-[#F6F5F0] p-3 text-xs"
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="truncate font-mono font-semibold text-foreground">
                            {ev.repositoryName}
                          </span>
                          <span className="tabular-nums shrink-0 font-mono text-[11px] font-semibold text-emerald-700">
                            +{ev.xpAwarded} XP
                          </span>
                        </div>
                        <p className="mt-0.5 truncate font-mono text-[11px] text-muted-foreground">
                          {ev.filePath}
                        </p>
                      </li>
                    ))}
                  </ul>
                </div>
              ) : (
                <div className="space-y-2 rounded-xl border border-amber-300/70 bg-amber-50/70 p-3.5">
                  <div className="flex items-center gap-1.5 text-xs font-semibold text-amber-900">
                    <ShieldAlert className="h-4 w-4 shrink-0 text-amber-700" strokeWidth={1.75} aria-hidden="true" />
                    <span>
                      {matchingQuest ? matchingQuest.bossTitle : t.statuses.LOCKED}
                    </span>
                  </div>
                  {matchingQuest ? (
                    <>
                      <p className="text-xs leading-relaxed text-amber-950/80">
                        {getLocalizedQuestBrief(
                          matchingQuest.targetSkillId,
                          matchingQuest.brief,
                          locale
                        )}
                      </p>
                      <p className="font-mono text-[11px] font-semibold text-amber-900">
                        {matchingQuest.deliverableArtifact} · +{matchingQuest.xpReward} XP
                      </p>
                    </>
                  ) : (
                    <p className="text-xs text-amber-950/80">
                      {t.skillTree.noEvidences}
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
