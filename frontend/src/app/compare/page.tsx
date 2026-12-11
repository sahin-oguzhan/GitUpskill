import type { Metadata } from "next";
import { WorkspaceShell } from "@/components/WorkspaceShell";
import { buildPageMetadata } from "@/lib/metadata";

interface ComparePageProps {
  searchParams: Promise<{
    lang?: string;
  }>;
}

export async function generateMetadata({
  searchParams,
}: ComparePageProps): Promise<Metadata> {
  const query = await searchParams;
  return buildPageMetadata({
    lang: query.lang,
    section: "compare",
  });
}

export default function ComparePage() {
  return <WorkspaceShell initialTab="compare" />;
}
