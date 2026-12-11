import type { Metadata } from "next";
import { WorkspaceShell } from "@/components/WorkspaceShell";
import { buildPageMetadata } from "@/lib/metadata";

interface LeaderboardPageProps {
  searchParams: Promise<{
    lang?: string;
  }>;
}

export async function generateMetadata({
  searchParams,
}: LeaderboardPageProps): Promise<Metadata> {
  const query = await searchParams;
  return buildPageMetadata({
    lang: query.lang,
    section: "leaderboard",
  });
}

export default function LeaderboardPage() {
  return <WorkspaceShell initialTab="leaderboard" />;
}
