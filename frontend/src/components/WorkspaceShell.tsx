import { Suspense } from "react";
import {
  GitUpskillWorkspace,
  type WorkspaceTab,
} from "@/components/GitUpskillWorkspace";

function WorkspaceSkeleton() {
  return (
    <main className="mx-auto max-w-7xl px-4 py-12 sm:px-6">
      <div className="h-56 rounded-2xl border border-border bg-card/60" />
      <div className="mt-6 grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="h-80 rounded-2xl border border-border bg-card/60" />
        <div className="h-80 rounded-2xl border border-border bg-card/60" />
      </div>
    </main>
  );
}

interface WorkspaceShellProps {
  initialUsername?: string;
  initialTab?: WorkspaceTab;
}

export function WorkspaceShell({
  initialUsername,
  initialTab,
}: WorkspaceShellProps) {
  return (
    <Suspense fallback={<WorkspaceSkeleton />}>
      <GitUpskillWorkspace
        initialUsername={initialUsername}
        initialTab={initialTab}
      />
    </Suspense>
  );
}
