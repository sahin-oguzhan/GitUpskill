"use client";

import { useState } from "react";
import { Award, Check, ChevronDown, Lock } from "lucide-react";
import type { DeveloperTitleOption } from "@/lib/developer-titles";
import { useI18n } from "@/lib/i18n";

interface CardTitlePickerProps {
  titles: DeveloperTitleOption[];
  selectedTitleId: string | null;
  onSelectTitle: (titleId: string | null) => void;
}

const COMPACT_UNLOCKED_COUNT = 3;

export function CardTitlePicker({
  titles,
  selectedTitleId,
  onSelectTitle,
}: CardTitlePickerProps) {
  const { locale, t } = useI18n();
  const [expanded, setExpanded] = useState(false);
  const [showLocked, setShowLocked] = useState(false);

  const unlockedTitles = titles.filter((t) => t.unlocked);
  const lockedTitles = titles.filter((t) => !t.unlocked);

  // When collapsed, show a compact preview of up to 3 unlocked titles (always including the active one)
  const visibleUnlocked = (() => {
    if (expanded || unlockedTitles.length <= COMPACT_UNLOCKED_COUNT) {
      return unlockedTitles;
    }
    const base = unlockedTitles.slice(0, COMPACT_UNLOCKED_COUNT);
    if (selectedTitleId && !base.some((t) => t.id === selectedTitleId)) {
      const activeItem = unlockedTitles.find((t) => t.id === selectedTitleId);
      if (activeItem) {
        return [activeItem, ...base.slice(0, COMPACT_UNLOCKED_COUNT - 1)];
      }
    }
    return base;
  })();

  const hiddenUnlockedCount = Math.max(0, unlockedTitles.length - visibleUnlocked.length);

  return (
    <section
      aria-labelledby="card-title-picker-heading"
      className="surface-paper rounded-2xl bg-card p-5 space-y-3"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2">
          <Award className="h-4 w-4 text-amber-600" strokeWidth={1.75} aria-hidden="true" />
          <h2
            id="card-title-picker-heading"
            className="font-display text-sm font-semibold tracking-tight text-foreground"
          >
            {t.titlePicker.heading}
          </h2>
        </div>
        <span className="tabular-nums rounded-md bg-secondary px-2 py-0.5 font-mono text-[11px] font-medium text-muted-foreground">
          {t.titlePicker.unlockedCount(unlockedTitles.length, titles.length)}
        </span>
      </div>

      {/* Compact-by-default Unlocked Title Pills */}
      <div
        role="radiogroup"
        aria-label={t.titlePicker.groupAria}
        className="flex flex-wrap gap-1.5"
      >
        <button
          type="button"
          role="radio"
          aria-checked={selectedTitleId === null}
          onClick={() => onSelectTitle(null)}
          className={`tactile-press focus-ring inline-flex min-h-[30px] items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors ${
            selectedTitleId === null
              ? "border-[#16181D] bg-[#16181D] text-white"
              : "border-border bg-[#F6F5F0] text-muted-foreground hover:bg-secondary hover:text-foreground"
          }`}
        >
          <span>{t.titlePicker.noTitle}</span>
        </button>

        {visibleUnlocked.map((title) => {
          const isSelected = selectedTitleId === title.id;
          const requirement =
            locale === "en" ? title.requirementEn : title.requirementTr;
          return (
            <button
              key={title.id}
              type="button"
              role="radio"
              aria-checked={isSelected}
              title={requirement}
              onClick={() => onSelectTitle(title.id)}
              className={`tactile-press focus-ring inline-flex min-h-[30px] items-center gap-1.5 rounded-lg border px-2.5 py-1 text-xs font-medium transition-colors ${
                isSelected
                  ? "border-[#16181D] bg-[#16181D] text-white shadow-xs"
                  : "border-border bg-[#F6F5F0] text-foreground hover:bg-secondary"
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

      {/* Expand/Collapse Controls Row */}
      {(unlockedTitles.length > COMPACT_UNLOCKED_COUNT || lockedTitles.length > 0) && (
        <div className="flex flex-wrap items-center justify-between gap-2 border-t border-border pt-2.5">
          {unlockedTitles.length > COMPACT_UNLOCKED_COUNT ? (
            <button
              type="button"
              aria-expanded={expanded}
              onClick={() => setExpanded((prev) => !prev)}
              className="focus-ring inline-flex items-center gap-1 rounded-md text-[11px] font-medium text-foreground hover:text-emerald-700"
            >
              <span>
                {expanded
                  ? t.titlePicker.showLess
                  : t.titlePicker.showAll(hiddenUnlockedCount)}
              </span>
              <ChevronDown
                className={`h-3.5 w-3.5 transition-transform duration-200 ${
                  expanded ? "rotate-180" : ""
                }`}
                strokeWidth={1.75}
                aria-hidden="true"
              />
            </button>
          ) : (
            <span />
          )}

          {lockedTitles.length > 0 && (
            <button
              type="button"
              aria-expanded={showLocked}
              onClick={() => setShowLocked((prev) => !prev)}
              className="focus-ring inline-flex items-center gap-1 rounded-md text-[11px] font-medium text-muted-foreground hover:text-foreground"
            >
              <Lock className="h-3 w-3" strokeWidth={1.75} aria-hidden="true" />
              <span>{t.titlePicker.showLocked(lockedTitles.length)}</span>
              <ChevronDown
                className={`h-3.5 w-3.5 transition-transform duration-200 ${
                  showLocked ? "rotate-180" : ""
                }`}
                strokeWidth={1.75}
                aria-hidden="true"
              />
            </button>
          )}
        </div>
      )}

      {showLocked && lockedTitles.length > 0 && (
        <ul className="flex flex-wrap gap-1.5 pt-0.5">
          {lockedTitles.map((title) => {
            const requirement =
              locale === "en" ? title.requirementEn : title.requirementTr;
            return (
              <li
                key={title.id}
                title={requirement}
                className="inline-flex items-center gap-1.5 rounded-lg border border-dashed border-border bg-[#F6F5F0]/70 px-2.5 py-1 text-[11px] text-muted-foreground/80"
              >
                <Lock className="h-2.5 w-2.5 shrink-0 opacity-70" strokeWidth={2} aria-hidden="true" />
                <span className="font-mono text-[10.5px]">
                  &lt;{title.label} /&gt;
                </span>
                <span className="text-[10px] text-muted-foreground/65">
                  · {requirement}
                </span>
              </li>
            );
          })}
        </ul>
      )}
    </section>
  );
}
