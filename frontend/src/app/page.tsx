import type { Metadata } from "next";
import { WorkspaceShell } from "@/components/WorkspaceShell";
import { buildPageMetadata } from "@/lib/metadata";

interface HomePageProps {
  searchParams: Promise<{
    user?: string;
    title?: string;
    lang?: string;
  }>;
}

export async function generateMetadata({
  searchParams,
}: HomePageProps): Promise<Metadata> {
  const params = await searchParams;
  return buildPageMetadata({
    user: params.user,
    titleId: params.title,
    lang: params.lang,
    section: "home",
  });
}

export default function HomePage() {
  return <WorkspaceShell />;
}
