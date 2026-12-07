import type { Locale } from "./i18n/types";

/**
 * Official GitHub username validation contract shared with the backend:
 * 1-39 chars, alphanumeric or single internal hyphens, no leading/trailing/double hyphens.
 */
export const GITHUB_USERNAME_MAX_LENGTH = 39;

const GITHUB_USERNAME_PATTERN =
  /^[a-zA-Z0-9](?:[a-zA-Z0-9]|-(?=[a-zA-Z0-9])){0,38}$/;

export interface GitHubUsernameValidationResult {
  valid: boolean;
  value?: string;
  canonical?: string;
  error?: string;
}

export function validateGitHubUsername(
  raw: string,
  locale: Locale = "en"
): GitHubUsernameValidationResult {
  const trimmed = raw.trim();
  if (trimmed.length === 0) {
    return {
      valid: false,
      error:
        locale === "tr"
          ? "GitHub kullanıcı adı gerekli."
          : "GitHub username is required.",
    };
  }
  if (
    trimmed.length > GITHUB_USERNAME_MAX_LENGTH ||
    !GITHUB_USERNAME_PATTERN.test(trimmed)
  ) {
    return {
      valid: false,
      error:
        locale === "tr"
          ? "1-39 karakter uzunluğunda alfanümerik karakterler veya tek tire kullanın (başta, sonda veya ardışık tire olamaz)."
          : "Use 1-39 alphanumeric characters or single hyphens (no leading, trailing, or consecutive hyphens).",
    };
  }
  return {
    valid: true,
    value: trimmed,
    canonical: trimmed.toLowerCase(),
  };
}
