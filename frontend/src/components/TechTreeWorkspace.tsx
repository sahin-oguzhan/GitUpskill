"use client";

import { useEffect, useRef, useState } from "react";
import { useSearchParams } from "next/navigation";
import {
  Activity,
  AlertCircle,
  GitBranch,
  Loader2,
  Play,
  Search,
  Sparkles,
  UserCheck,
} from "lucide-react";
import {
  ApiClientError,
  fetchAuthStatus,
  fetchUserActivity,
  getApiBaseUrl,
  runPublicScan,
  type AuthStatusResponse,
} from "@/lib/api-client";
import {
  DEMO_PRESETS,
  findDemoPreset,
  type DemoPresetKey,
} from "@/lib/demo-presets";
import { validateGitHubUsername } from "@/lib/github-username";
import type { ActivityEntry, TechTreeSnapshotResponse } from "@/lib/techtree-types";
import { BossQuestsPanel } from "./BossQuestsPanel";
import { HolographicCard } from "./HolographicCard";
import { ReadmeEmbedCard } from "./ReadmeEmbedCard";
import { SkillTreeMap } from "./SkillTreeMap";

export function TechTreeWorkspace() {
  const searchParams = useSearchParams();
  const initialDemoKey = (findDemoPreset(searchParams.get("demo"))?.key ??
    "gold") as DemoPresetKey;
  const defaultPreset =
    DEMO_PRESETS.find((p) => p.key === initialDemoKey) ?? DEMO_PRESETS[2];

  const initialQueryUser = searchParams.get("user") ?? "";
  const validQueryUser = validateGitHubUsername(initialQueryUser);
  const initialSnapshot =
    validQueryUser.valid && validQueryUser.value
      ? {
          ...defaultPreset.snapshot,
          githubUsername: validQueryUser.value,
          canonicalUsername: validQueryUser.canonical ?? validQueryUser.value.toLowerCase(),
        }
      : defaultPreset.snapshot;

  const [usernameInput, setUsernameInput] = useState(initialQueryUser);
  const [inputError, setInputError] = useState<string | null>(null);
  const [scanError, setScanError] = useState<string | null>(null);
  const [isScanning, setIsScanning] = useState(false);

  const [activeDemoKey, setActiveDemoKey] = useState<DemoPresetKey | null>(
    defaultPreset.key
  );
  const [snapshot, setSnapshot] = useState<TechTreeSnapshotResponse>(
    initialSnapshot
  );
  const [activities, setActivities] = useState<ActivityEntry[]>(
    defaultPreset.activities
  );
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(
    "spring-boot"
  );
  const [authStatus, setAuthStatus] = useState<AuthStatusResponse | null>(null);
  const [liveStatusMessage, setLiveStatusMessage] = useState("");

  const inputRef = useRef<HTMLInputElement>(null);
  const skillTreeRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    let active = true;
    fetchAuthStatus().then((status) => {
      if (active && status) {
        setAuthStatus(status);
      }
    });
    return () => {
      active = false;
    };
  }, []);

  const handleSelectDemoPreset = (key: DemoPresetKey) => {
    const preset = DEMO_PRESETS.find((p) => p.key === key);
    if (!preset) return;
    const typedCheck = validateGitHubUsername(usernameInput);
    const previewUsername =
      typedCheck.valid && typedCheck.value
        ? typedCheck.value
        : preset.snapshot.githubUsername;

    setActiveDemoKey(preset.key);
    setSnapshot({
      ...preset.snapshot,
      githubUsername: previewUsername,
      canonicalUsername: previewUsername.toLowerCase(),
    });
    setActivities(preset.activities);
    setScanError(null);
    setInputError(null);
    const firstUnlocked = preset.snapshot.nodes.find((n) => n.status === "UNLOCKED");
    setSelectedNodeId(firstUnlocked?.id ?? preset.snapshot.nodes[0]?.id ?? null);
    setLiveStatusMessage(
      `Demo Modu güncellendi: ${preset.labelTr} (@${previewUsername}, ${preset.snapshot.totalXp} XP, Seviye ${preset.snapshot.level}).`
    );
  };

  const handleScanSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setScanError(null);

    const validation = validateGitHubUsername(usernameInput);
    if (!validation.valid || !validation.value) {
      setInputError(validation.error ?? "Geçersiz GitHub kullanıcı adı.");
      inputRef.current?.focus();
      return;
    }

    setInputError(null);

    // If user typed one of the Demo preset handles, switch immediately without backend dependency
    const maybePreset = findDemoPreset(validation.value);
    if (maybePreset) {
      handleSelectDemoPreset(maybePreset.key);
      return;
    }

    setIsScanning(true);
    setLiveStatusMessage(`${validation.value} için GitHub depoları taranıyor...`);

    try {
      const result = await runPublicScan(validation.value);
      setActiveDemoKey(null);
      setSnapshot(result);
      const firstUnlocked = result.nodes.find((n) => n.status === "UNLOCKED");
      setSelectedNodeId(firstUnlocked?.id ?? result.nodes[0]?.id ?? null);

      const feed = await fetchUserActivity(result.githubUsername);
      setActivities(feed?.entries ?? []);
      setLiveStatusMessage(
        `${result.githubUsername} tarandı: Seviye ${result.level} ${result.characterRank.titleTr}, ${result.totalXp} XP.`
      );
    } catch (err) {
      if (err instanceof ApiClientError) {
        const retryHint = err.retryAfterSeconds
          ? ` (${err.retryAfterSeconds} sn sonra tekrar deneyin)`
          : "";
        setScanError(`${err.title}: ${err.message}${retryHint}`);
      } else {
        setScanError("Tarama sırasında beklenmeyen bir hata oluştu.");
      }
    } finally {
      setIsScanning(false);
    }
  };

  const handleJumpToNode = (skillId: string) => {
    setSelectedNodeId(skillId);
    skillTreeRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  return (
    <div className="min-h-screen bg-background text-foreground">
      {/* Skip-to-content link as first focusable element per better-accessibility */}
      <a
        href="#main-content"
        className="focus-ring sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-lg focus:bg-foreground focus:px-4 focus:py-2 focus:text-sm focus:font-semibold focus:text-background"
      >
        İçeriğe atla
      </a>

      {/* Header */}
      <header className="border-b border-border bg-card/60 backdrop-blur-sm">
        <div className="mx-auto flex max-w-7xl flex-wrap items-center justify-between gap-3 px-4 py-3.5 sm:px-6">
          <div className="flex items-center gap-2.5">
            <span className="flex h-9 w-9 items-center justify-center rounded-lg border border-border bg-secondary text-sky-300">
              <GitBranch className="h-4 w-4" strokeWidth={1.75} aria-hidden="true" />
            </span>
            <div>
              <span className="font-display text-base font-bold tracking-tight text-foreground">
                TechTree
              </span>
              <p className="font-mono text-[11px] text-muted-foreground">
                Open-Source GitHub Skill Graph
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <span
              className={`inline-flex items-center gap-1.5 rounded-full border px-3 py-1 font-mono text-xs ${
                activeDemoKey
                  ? "border-amber-400/35 bg-amber-950/50 text-amber-200"
                  : "border-emerald-500/35 bg-emerald-950/50 text-emerald-200"
              }`}
            >
              <Sparkles className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
              <span>{activeDemoKey ? "Kurulumsuz Demo Modu" : "Canlı GitHub Taraması"}</span>
            </span>

            {authStatus?.authenticated && authStatus.user ? (
              <span className="inline-flex items-center gap-1.5 rounded-full border border-sky-400/35 bg-sky-950/50 px-3 py-1 font-mono text-xs text-sky-200">
                <UserCheck className="h-3.5 w-3.5" strokeWidth={1.75} aria-hidden="true" />
                <span>@{authStatus.user.githubUsername}</span>
              </span>
            ) : authStatus?.oauthEnabled ? (
              <a
                href={`${getApiBaseUrl()}/api/v1/auth/github/login`}
                className="tactile-press focus-ring inline-flex min-h-[36px] items-center rounded-lg border border-border bg-secondary px-3 py-1.5 text-xs font-medium text-foreground hover:bg-accent"
              >
                GitHub Bağla (Opsiyonel)
              </a>
            ) : null}
          </div>
        </div>
      </header>

      <main id="main-content" className="mx-auto max-w-7xl space-y-10 px-4 py-8 sm:px-6">
        {/* Hero Search + Zero-Setup Demo Switcher */}
        <section aria-labelledby="hero-heading" className="surface-elevated rounded-2xl bg-card p-6 sm:p-8">
          <div className="grid grid-cols-1 gap-6 lg:grid-cols-[1.25fr_1fr] lg:items-end">
            <div className="space-y-3">
              <p className="font-mono text-xs font-semibold uppercase tracking-widest text-sky-300">
                Oturumsuz Hızlı Analiz • pom.xml • package.json • Dockerfile • k8s • *.tf
              </p>
              <h1
                id="hero-heading"
                className="font-display text-3xl font-bold tracking-tight text-foreground sm:text-4xl"
              >
                GitHub Repolarından Canlı Skill Tree ve Holografik Kart Üret
              </h1>
              <p className="max-w-2xl text-sm leading-relaxed text-muted-foreground">
                Giriş yapmadan yalnızca bir <code className="font-mono text-foreground">githubUsername</code> girerek
                açık depolarınızı tarayın; gerçek GitHub avatarınızla 6 aşamalı çerçeve evrimini (Bronze → Grand Architect)
                ve kilitli düğümler için Boss Quest görevlerinizi anında oluşturun.
              </p>
            </div>

            {/* Scan Form — submit stays enabled and validates on submit per better-accessibility */}
            <form onSubmit={handleScanSubmit} noValidate className="space-y-2.5">
              <label
                htmlFor="github-username-input"
                className="block text-xs font-medium text-foreground"
              >
                GitHub Kullanıcı Adı
              </label>
              <div className="flex flex-col gap-2 sm:flex-row">
                <div className="relative flex-1">
                  <Search
                    className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-muted-foreground"
                    strokeWidth={1.75}
                    aria-hidden="true"
                  />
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
                    aria-describedby={inputError ? "username-error" : "username-hint"}
                    placeholder="örn. sahin-oguzhan veya torvalds"
                    className="focus-ring min-h-[44px] w-full rounded-xl border border-input bg-background pl-9 pr-3 text-base text-foreground placeholder:text-muted-foreground sm:text-sm"
                  />
                </div>
                <button
                  type="submit"
                  disabled={isScanning}
                  className="tactile-press focus-ring inline-flex min-h-[44px] shrink-0 items-center justify-center gap-2 rounded-xl bg-foreground px-5 py-2.5 text-sm font-semibold text-background hover:bg-foreground/90 disabled:opacity-60"
                >
                  {isScanning ? (
                    <>
                      <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                      <span>Taranıyor...</span>
                    </>
                  ) : (
                    <span>Ağacı Tara</span>
                  )}
                </button>
              </div>

              {inputError ? (
                <p id="username-error" role="alert" className="text-xs font-medium text-red-400">
                  {inputError}
                </p>
              ) : (
                <p id="username-hint" className="text-xs text-muted-foreground">
                  1–39 karakter; yalnızca harf, rakam ve tekli tire (<code className="font-mono">-</code>).
                </p>
              )}
            </form>
          </div>

          {/* Live Error State with Instant Demo Recovery */}
          {scanError && (
            <div
              role="alert"
              className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-red-500/35 bg-red-950/30 px-4 py-3 text-xs text-red-200"
            >
              <div className="flex items-center gap-2">
                <AlertCircle className="h-4 w-4 shrink-0" strokeWidth={1.75} aria-hidden="true" />
                <span>{scanError}</span>
              </div>
              <button
                type="button"
                onClick={() => handleSelectDemoPreset("grand-architect")}
                className="tactile-press focus-ring inline-flex min-h-[36px] items-center gap-1.5 rounded-lg border border-red-400/40 bg-red-900/40 px-3 py-1 font-medium text-red-100 hover:bg-red-900/60"
              >
                <Play className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
                <span>Demo Moduna Geç</span>
              </button>
            </div>
          )}

          {/* Zero-Setup Demo Mode Bar (6-Tier Frame Evolution: Bronze -> Silver -> Gold -> Platinum -> Diamond -> Grand Architect) */}
          <div className="mt-6 border-t border-border pt-5">
            <div className="space-y-3">
              <div className="flex flex-wrap items-baseline justify-between gap-2">
                <p className="font-mono text-[11px] font-semibold uppercase tracking-wider text-muted-foreground">
                  Kurulumsuz Demo Modu — 6 Aşamalı Çerçeve Evrimi Önizlemesi
                </p>
                <p className="text-xs text-muted-foreground">
                  Yukarıya kendi kullanıcı adınızı yazıp 6 çerçeveyi gerçek GitHub avatarınızla anında önizleyebilirsiniz.
                </p>
              </div>
              <div
                role="group"
                aria-label="6 aşamalı demo çerçeve seçimi"
                className="grid grid-cols-2 gap-2 sm:grid-cols-3 lg:grid-cols-6"
              >
                {DEMO_PRESETS.map((preset) => {
                  const isActive = activeDemoKey === preset.key;
                  return (
                    <button
                      key={preset.key}
                      type="button"
                      aria-pressed={isActive}
                      onClick={() => handleSelectDemoPreset(preset.key)}
                      className={`tactile-press focus-ring flex min-h-[48px] flex-col items-start justify-center rounded-xl border px-3 py-1.5 text-left ${
                        isActive
                          ? "border-sky-400/60 bg-sky-950/40 text-foreground"
                          : "border-border bg-background/60 text-muted-foreground hover:text-foreground"
                      }`}
                    >
                      <span className="inline-flex items-center gap-1.5 font-display text-xs font-semibold">
                        <span
                          aria-hidden="true"
                          className={`h-2 w-2 rounded-full ${preset.accentDot}`}
                        />
                        <span>{preset.labelTr}</span>
                      </span>
                      <span className="mt-0.5 font-mono text-[10px] opacity-80">
                        {preset.levelRangeTr}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </section>

        {/* Top Fold: 3D Holographic Card + README Embed & Activity Feed */}
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-[1.1fr_0.9fr]">
          <HolographicCard snapshot={snapshot} demoKey={activeDemoKey} />

          <div className="space-y-6">
            <ReadmeEmbedCard
              githubUsername={snapshot.githubUsername}
              demoKey={activeDemoKey}
            />

            {/* Kafka Domain Activity Feed */}
            <section
              aria-labelledby="activity-feed-heading"
              className="surface-elevated rounded-xl bg-card p-5 space-y-3"
            >
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <Activity className="h-4 w-4 text-emerald-300" strokeWidth={1.75} aria-hidden="true" />
                  <h2
                    id="activity-feed-heading"
                    className="font-display text-base font-semibold tracking-tight"
                  >
                    Olay Akışı (Kafka Aktivite)
                  </h2>
                </div>
                <span className="tabular-nums font-mono text-[11px] text-muted-foreground">
                  {activities.length} kayıt
                </span>
              </div>

              {activities.length === 0 ? (
                <p className="text-xs text-muted-foreground">
                  Bu profil için henüz kaydedilmiş olay yok.
                </p>
              ) : (
                <ul className="space-y-2">
                  {activities.slice(0, 4).map((entry) => (
                    <li
                      key={entry.eventId}
                      className="rounded-lg border border-border bg-background/60 px-3 py-2 text-xs"
                    >
                      <div className="flex items-center justify-between gap-2 font-mono text-[10px] text-muted-foreground">
                        <span className="font-semibold text-foreground">{entry.eventType}</span>
                        <span>{new Date(entry.occurredAt).toLocaleDateString("tr-TR")}</span>
                      </div>
                      <p className="mt-1 text-muted-foreground">{entry.summary}</p>
                    </li>
                  ))}
                </ul>
              )}
            </section>
          </div>
        </div>

        {/* Interactive Skill Tree Map */}
        <div ref={skillTreeRef} className="scroll-mt-6">
          <SkillTreeMap
            nodes={snapshot.nodes}
            bossQuests={snapshot.bossQuests}
            selectedNodeId={selectedNodeId}
            onSelectNode={setSelectedNodeId}
          />
        </div>

        {/* Boss Quests Section */}
        <BossQuestsPanel
          quests={snapshot.bossQuests}
          onInspectNode={handleJumpToNode}
        />
      </main>

      {/* Persistent polite live region mounted empty first per better-accessibility */}
      <div role="status" aria-live="polite" className="sr-only">
        {liveStatusMessage}
      </div>
    </div>
  );
}
