"use client";

import posthog from "posthog-js";

const POSTHOG_KEY = process.env.NEXT_PUBLIC_POSTHOG_KEY?.trim() || "";
const POSTHOG_HOST =
  process.env.NEXT_PUBLIC_POSTHOG_HOST?.trim() || "https://us.i.posthog.com";

let initialized = false;

/**
 * Initializes PostHog in privacy-friendly, cookieless memory mode.
 * Silently remains a no-op when NEXT_PUBLIC_POSTHOG_KEY is unset.
 */
export function initAnalytics(): void {
  if (typeof window === "undefined" || initialized || !POSTHOG_KEY) {
    return;
  }

  posthog.init(POSTHOG_KEY, {
    api_host: POSTHOG_HOST,
    persistence: "memory",
    person_profiles: "identified_only",
    autocapture: false,
    capture_pageview: true,
    capture_pageleave: true,
    disable_session_recording: true,
    respect_dnt: true,
  });

  initialized = true;
}

export function trackEvent(
  eventName: string,
  properties?: Record<string, string | number | boolean | null | undefined>
): void {
  if (typeof window === "undefined" || !POSTHOG_KEY) {
    return;
  }
  if (!initialized) {
    initAnalytics();
  }
  if (!initialized) {
    return;
  }
  posthog.capture(eventName, properties);
}
