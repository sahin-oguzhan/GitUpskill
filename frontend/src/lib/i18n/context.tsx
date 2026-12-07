"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { DICTIONARIES, type Dictionary } from "./dictionaries";
import {
  DEFAULT_LOCALE,
  formatLocaleDate,
  formatLocaleNumber,
  isLocale,
  LOCALE_STORAGE_KEY,
  type Locale,
} from "./types";

interface I18nContextValue {
  locale: Locale;
  setLocale: (locale: Locale) => void;
  t: Dictionary;
  formatNumber: (value: number) => string;
  formatDate: (
    isoOrDate: string | Date,
    options?: Intl.DateTimeFormatOptions
  ) => string;
}

const I18nContext = createContext<I18nContextValue | null>(null);

export function I18nProvider({ children }: { children: ReactNode }) {
  const [locale, setLocaleState] = useState<Locale>(DEFAULT_LOCALE);

  useEffect(() => {
    if (typeof window === "undefined") return;
    const params = new URLSearchParams(window.location.search);
    const queryLang = params.get("lang")?.toLowerCase();
    if (isLocale(queryLang)) {
      setLocaleState(queryLang);
      document.documentElement.lang = queryLang;
      return;
    }

    try {
      const saved = window.localStorage.getItem(LOCALE_STORAGE_KEY);
      if (isLocale(saved)) {
        setLocaleState(saved);
        document.documentElement.lang = saved;
      }
    } catch {
      // Ignore storage access errors in restricted browsing contexts.
    }
  }, []);

  const setLocale = useCallback((nextLocale: Locale) => {
    setLocaleState(nextLocale);
    if (typeof window !== "undefined") {
      document.documentElement.lang = nextLocale;
      try {
        window.localStorage.setItem(LOCALE_STORAGE_KEY, nextLocale);
      } catch {
        // Ignore storage access errors.
      }
    }
  }, []);

  const value = useMemo<I18nContextValue>(
    () => ({
      locale,
      setLocale,
      t: DICTIONARIES[locale],
      formatNumber: (v: number) => formatLocaleNumber(v, locale),
      formatDate: (d: string | Date, options?: Intl.DateTimeFormatOptions) =>
        formatLocaleDate(d, locale, options),
    }),
    [locale, setLocale]
  );

  return <I18nContext.Provider value={value}>{children}</I18nContext.Provider>;
}

export function useI18n(): I18nContextValue {
  const ctx = useContext(I18nContext);
  if (!ctx) {
    throw new Error("useI18n must be used within an I18nProvider");
  }
  return ctx;
}
