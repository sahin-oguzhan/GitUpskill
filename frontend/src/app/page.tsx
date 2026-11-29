import { Suspense } from "react";
import { TechTreeWorkspace } from "@/components/TechTreeWorkspace";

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

export default function HomePage() {
  return (
    <Suspense fallback={<WorkspaceSkeleton />}>
      <TechTreeWorkspace />
    </Suspense>
  );
}
