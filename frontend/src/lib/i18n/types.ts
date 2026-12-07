export type Locale = "tr" | "en";

export const DEFAULT_LOCALE: Locale = "tr";
export const LOCALE_STORAGE_KEY = "gitupskill.locale";

export function isLocale(value: string | null | undefined): value is Locale {
  return value === "tr" || value === "en";
}

export function getNumberLocale(locale: Locale): string {
  return locale === "en" ? "en-US" : "tr-TR";
}

export function formatLocaleNumber(value: number, locale: Locale): string {
  return new Intl.NumberFormat(getNumberLocale(locale)).format(value);
}

export function formatLocaleDate(
  isoOrDate: string | Date,
  locale: Locale,
  options?: Intl.DateTimeFormatOptions
): string {
  const date = typeof isoOrDate === "string" ? new Date(isoOrDate) : isoOrDate;
  return date.toLocaleDateString(getNumberLocale(locale), options);
}
