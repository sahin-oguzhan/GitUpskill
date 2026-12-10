"use client";

import { useEffect, useState } from "react";
import { CheckCircle2, Loader2 } from "lucide-react";

interface ScanProgressStepsProps {
  steps: readonly string[];
}

const STEP_ADVANCE_MS = [3000, 3500, 4000];

export function ScanProgressSteps({ steps }: ScanProgressStepsProps) {
  const [visibleCount, setVisibleCount] = useState(1);

  useEffect(() => {
    const timers: ReturnType<typeof setTimeout>[] = [];
    let elapsed = 0;

    for (let idx = 0; idx < Math.min(STEP_ADVANCE_MS.length, steps.length - 1); idx++) {
      elapsed += STEP_ADVANCE_MS[idx];
      const nextCount = idx + 2;
      timers.push(
        setTimeout(() => {
          setVisibleCount(nextCount);
        }, elapsed)
      );
    }

    return () => {
      for (const timer of timers) {
        clearTimeout(timer);
      }
    };
  }, [steps.length]);

  if (steps.length === 0) {
    return null;
  }

  const shownSteps = steps.slice(0, visibleCount);

  return (
    <div
      role="status"
      aria-live="polite"
      className="mt-2 rounded-xl border border-border/80 bg-card/95 px-3 py-2.5 shadow-md backdrop-blur-md lg:absolute lg:left-0 lg:right-0 lg:top-full lg:z-30"
    >
      <ul className="space-y-1">
        {shownSteps.map((label, index) => {
          const isCompleted = index < shownSteps.length - 1;
          return (
            <li
              key={label}
              className={
                isCompleted
                  ? "flex items-center gap-2 rounded-lg px-2 py-1 text-xs transition-opacity duration-200 motion-reduce:transition-none"
                  : "scan-step-liquid-glass flex items-center gap-2 rounded-lg border border-emerald-500/20 bg-emerald-500/[0.06] px-2 py-1 text-xs shadow-[inset_0_1px_0_rgba(255,255,255,0.45)] transition-opacity duration-200 motion-reduce:transition-none"
              }
            >
              {isCompleted ? (
                <CheckCircle2
                  className="relative z-10 h-3.5 w-3.5 shrink-0 text-emerald-600"
                  aria-hidden="true"
                />
              ) : (
                <Loader2
                  className="relative z-10 h-3.5 w-3.5 shrink-0 animate-spin text-emerald-600 motion-reduce:animate-none"
                  aria-hidden="true"
                />
              )}
              <span
                className={
                  isCompleted
                    ? "relative z-10 text-muted-foreground"
                    : "relative z-10 font-medium text-foreground"
                }
              >
                {label}
              </span>
            </li>
          );
        })}
      </ul>
    </div>
  );
}
