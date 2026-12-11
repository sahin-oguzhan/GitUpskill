import type { Metadata } from "next";
import type { WorkspaceTab } from "@/components/GitUpskillWorkspace";
import { WorkspaceShell } from "@/components/WorkspaceShell";
import { buildPageMetadata } from "@/lib/metadata";

interface ProfilePageProps {
  params: Promise<{
    username: string;
  }>;
  searchParams: Promise<{
    tab?: string;
    title?: string;
    lang?: string;
  }>;
}

function resolveProfileTab(rawTab?: string): WorkspaceTab {
  if (rawTab === "quests" || rawTab === "card") {
    return rawTab;
  }
  return "tree";
}

export async function generateMetadata({
  params,
  searchParams,
}: ProfilePageProps): Promise<Metadata> {
  const { username } = await params;
  const query = await searchParams;
  return buildPageMetadata({
    user: decodeURIComponent(username),
    titleId: query.title,
    lang: query.lang,
    section: "profile",
  });
}

export default async function ProfilePage({
  params,
  searchParams,
}: ProfilePageProps) {
  const { username } = await params;
  const query = await searchParams;
  return (
    <WorkspaceShell
      initialUsername={decodeURIComponent(username)}
      initialTab={resolveProfileTab(query.tab)}
    />
  );
}
