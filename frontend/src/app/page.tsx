import { GitBranch } from "lucide-react";

export default function HomePage() {
  return (
    <main className="flex min-h-screen flex-col items-center justify-center px-6 text-center">
      <div className="inline-flex items-center gap-2 font-mono text-xs text-muted-foreground">
        <GitBranch className="h-4 w-4" aria-hidden="true" />
        <span>techtree / phase-1-skeleton</span>
      </div>
      <h1 className="mt-3 font-display text-3xl font-semibold tracking-tight">
        TechTree
      </h1>
      <p className="mt-2 max-w-md text-sm text-muted-foreground">
        Monorepo frontend foundation initialized.
      </p>
    </main>
  );
}
