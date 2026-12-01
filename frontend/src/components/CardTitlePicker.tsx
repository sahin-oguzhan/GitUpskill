"use client";

import { useState } from "react";
import { Award, Check, ChevronDown, Lock } from "lucide-react";
import type { DeveloperTitleOption } from "@/lib/developer-titles";

interface CardTitlePickerProps {
  titles: DeveloperTitleOption[];
  selectedTitleId: string | null;
  onSelectTitle: (titleId: string | null) => void;
}

export function CardTitlePicker({
  titles,
  selectedTitleId,
  onSelectTitle,
}: CardTitlePickerProps) {
  const [showLocked, setShowLocked] = useState(false);

  const unlockedTitles = titles.filter((t) => t.unlocked);
  const lockedTitles = titles.filter((t) => !t.unlocked);

  return (
    <section
      aria-labelledby="card-title-picker-heading"
      className="surface-paper rounded-2xl bg-white p-5 space-y-3.5"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Award className="h-4 w-4 text-amber-600" strokeWidth={1.75} aria-hidden="true" />
          <h2
            id="card-title-picker-heading"
            className="font-display text-sm font-semibold tracking-tight text-foreground"
          >
            Kart Ünvanı (Title)
          </h2>
        </div>
        <span className="tabular-nums rounded-md bg-secondary px-2 py-0.5 font-mono text-[11px] font-medium text-muted-foreground">
          {unlockedTitles.length}/{titles.length} Açık
        </span>
      </div>

      <p className="text-xs text-muted-foreground">
        Derece ve başarımlarına göre açılan ünvanlardan birini seç; kartında ve README çıktında anında görünsün.
      </p>

      {/* Unlocked Title Pills */}
      <div
        role="radiogroup"
        aria-label="Kart ünvanı seçenekleri"
        className="flex flex-wrap gap-1.5"
      >
        <button
          type="button"
          role="radio"
          aria-checked={selectedTitleId === null}
          onClick={() => onSelectTitle(null)}
          className={`tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors ${
            selectedTitleId === null
              ? "border-[#16181D] bg-[#16181D] text-white"
              : "border-border bg-[#FAFAF7] text-muted-foreground hover:bg-secondary hover:text-foreground"
          }`}
        >
          <span>Ünvansız</span>
        </button>

        {unlockedTitles.map((title) => {
          const isSelected = selectedTitleId === title.id;
          return (
            <button
              key={title.id}
              type="button"
              role="radio"
              aria-checked={isSelected}
              title={title.requirementTr}
              onClick={() => onSelectTitle(title.id)}
              className={`tactile-press focus-ring inline-flex min-h-[32px] items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors ${
                isSelected
                  ? "border-[#16181D] bg-[#16181D] text-white shadow-xs"
                  : "border-border bg-[#FAFAF7] text-foreground hover:bg-secondary"
              }`}
            >
              {isSelected ? (
                <Check className="h-3 w-3 shrink-0 text-emerald-400" strokeWidth={2.5} aria-hidden="true" />
              ) : (
                <span
                  aria-hidden="true"
                  className={`h-1.5 w-1.5 shrink-0 rounded-full ${
                    title.category === "rank" ? "bg-amber-500" : "bg-emerald-500"
                  }`}
                />
              )}
              <span className="font-mono text-[11px]">
                <span className={isSelected ? "text-emerald-300/80" : "text-muted-foreground/70"}>
                  &lt;
                </span>
                {title.label}
                <span className={isSelected ? "text-emerald-300/80" : "text-muted-foreground/70"}>
                  {" "}/&gt;
                </span>
              </span>
            </button>
          );
        })}
      </div>

      {/* Collapsible Locked Titles Preview (Motivation) */}
      {lockedTitles.length > 0 && (
        <div className="border-t border-border pt-2.5">
          <button
            type="button"
            aria-expanded={showLocked}
            onClick={() => setShowLocked((prev) => !prev)}
            className="focus-ring inline-flex items-center gap-1.5 rounded-md text-[11px] font-medium text-muted-foreground hover:text-foreground"
          >
            <Lock className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
            <span>Kilitli Ünvanlar ({lockedTitles.length})</span>
            <ChevronDown
              className={`h-3.5 w-3.5 transition-transform duration-200 ${
                showLocked ? "rotate-180" : ""
              }`}
              strokeWidth={1.75}
              aria-hidden="true"
            />
          </button>

          {showLocked && (
            <ul className="mt-2 flex flex-wrap gap-1.5">
              {lockedTitles.map((title) => (
                <li
                  key={title.id}
                  title={`Kilitli · ${title.requirementTr}`}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-dashed border-border bg-[#FAFAF7]/70 px-2.5 py-1 text-[11px] text-muted-foreground/80"
                >
                  <Lock className="h-2.5 w-2.5 shrink-0 opacity-70" strokeWidth={2} aria-hidden="true" />
                  <span className="font-mono text-[10.5px]">
                    &lt;{title.label} /&gt;
                  </span>
                  <span className="text-[10px] text-muted-foreground/65">
                    · {title.requirementTr}
                  </span>
                </li>
              ))}
            </ul>
          )}
        </div>
      )}
    </section>
  );
}
