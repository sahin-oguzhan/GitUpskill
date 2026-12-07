import type {
  ActivityFeedResponse,
  CharacterRankCode,
  LeaderboardResponse,
  GitUpskillSnapshotResponse,
} from "./gitupskill-types";

export interface AuthStatusResponse {
  mode: "PUBLIC_ONLY" | "OAUTH_OPTIONAL";
  oauthEnabled: boolean;
  authenticated: boolean;
  rateLimitTier: "ANONYMOUS" | "AUTHENTICATED";
  user: {
    githubUsername: string;
    avatarUrl: string | null;
  } | null;
}

export class ApiClientError extends Error {
  readonly status: number;
  readonly title: string;
  readonly retryAfterSeconds?: number;

  constructor(
    status: number,
    title: string,
    detail: string,
    retryAfterSeconds?: number
  ) {
    super(detail);
    this.status = status;
    this.title = title;
    this.retryAfterSeconds = retryAfterSeconds;
  }
}

export function getApiBaseUrl(): string {
  const configured = process.env.NEXT_PUBLIC_API_URL?.trim();
  return configured ? configured.replace(/\/+$/, "") : "http://localhost:8080";
}

async function parseError(response: Response): Promise<ApiClientError> {
  const retryHeader = response.headers.get("Retry-After");
  const retryAfter = retryHeader ? Number.parseInt(retryHeader, 10) : undefined;
  try {
    const body = (await response.json()) as {
      title?: string;
      detail?: string;
      retryAfterSeconds?: number;
    };
    return new ApiClientError(
      response.status,
      body.title || "İstek Başarısız",
      body.detail || `Sunucu ${response.status} hata kodu döndürdü.`,
      body.retryAfterSeconds ?? (Number.isFinite(retryAfter) ? retryAfter : undefined)
    );
  } catch {
    return new ApiClientError(
      response.status,
      "Bağlantı Hatası",
      `Sunucu ${response.status} yanıtı döndürdü.`,
      Number.isFinite(retryAfter) ? retryAfter : undefined
    );
  }
}

export async function fetchAuthStatus(): Promise<AuthStatusResponse | null> {
  try {
    const res = await fetch(`${getApiBaseUrl()}/api/v1/auth/status`, {
      credentials: "include",
      cache: "no-store",
    });
    if (!res.ok) return null;
    return (await res.json()) as AuthStatusResponse;
  } catch {
    return null;
  }
}

export async function runPublicScan(
  githubUsername: string
): Promise<GitUpskillSnapshotResponse> {
  let res: Response;
  try {
    res = await fetch(`${getApiBaseUrl()}/api/v1/scans`, {
      method: "POST",
      credentials: "include",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ githubUsername }),
    });
  } catch {
    throw new ApiClientError(
      0,
      "Backend Erişilemiyor",
      "Backend API bağlantısı kurulamadı. Yerel sunucu kapalıysa Kurulumsuz Demo Modu ile tüm özellikleri anında inceleyebilirsiniz."
    );
  }
  if (!res.ok) {
    throw await parseError(res);
  }
  return (await res.json()) as GitUpskillSnapshotResponse;
}

export async function fetchUserActivity(
  githubUsername: string
): Promise<ActivityFeedResponse | null> {
  try {
    const res = await fetch(
      `${getApiBaseUrl()}/api/v1/public/github/${encodeURIComponent(githubUsername)}/activity`,
      { credentials: "include", cache: "no-store" }
    );
    if (!res.ok) return null;
    return (await res.json()) as ActivityFeedResponse;
  } catch {
    return null;
  }
}

export async function fetchPublicGitUpskill(
  githubUsername: string
): Promise<GitUpskillSnapshotResponse> {
  let res: Response;
  try {
    res = await fetch(
      `${getApiBaseUrl()}/api/v1/public/github/${encodeURIComponent(githubUsername)}/tree`,
      { credentials: "include", cache: "no-store" }
    );
  } catch {
    throw new ApiClientError(
      0,
      "Backend Erişilemiyor",
      "Sunucuya ulaşılamadığı için kayıtlı profil yüklenemedi."
    );
  }
  if (!res.ok) {
    throw await parseError(res);
  }
  return (await res.json()) as GitUpskillSnapshotResponse;
}

export interface FetchLeaderboardParams {
  rank?: CharacterRankCode | "ALL";
  q?: string;
  page?: number;
  size?: number;
  me?: string;
  signal?: AbortSignal;
}

export async function fetchPublicLeaderboard(
  params: FetchLeaderboardParams = {}
): Promise<LeaderboardResponse> {
  const searchParams = new URLSearchParams();
  if (params.rank && params.rank !== "ALL") {
    searchParams.set("rank", params.rank);
  }
  if (params.q && params.q.trim().length > 0) {
    searchParams.set("q", params.q.trim());
  }
  if (typeof params.page === "number" && params.page >= 0) {
    searchParams.set("page", String(params.page));
  }
  if (typeof params.size === "number" && params.size > 0) {
    searchParams.set("size", String(params.size));
  }
  if (params.me && params.me.trim().length > 0) {
    searchParams.set("me", params.me.trim());
  }

  const query = searchParams.toString();
  const url = `${getApiBaseUrl()}/api/v1/public/leaderboard${query ? `?${query}` : ""}`;

  let res: Response;
  try {
    res = await fetch(url, {
      credentials: "include",
      cache: "no-store",
      signal: params.signal,
    });
  } catch (err) {
    if (err instanceof DOMException && err.name === "AbortError") {
      throw err;
    }
    throw new ApiClientError(
      0,
      "Backend Erişilemiyor",
      "Liderlik tablosu alınamadı. Yerel sunucu kapalı olabilir."
    );
  }

  if (!res.ok) {
    throw await parseError(res);
  }
  return (await res.json()) as LeaderboardResponse;
}
