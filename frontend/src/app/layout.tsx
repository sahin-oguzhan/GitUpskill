import type { Metadata } from "next";
import { Geist, JetBrains_Mono } from "next/font/google";
import { AnalyticsProvider } from "@/components/AnalyticsProvider";
import { I18nProvider } from "@/lib/i18n";
import "./globals.css";

const geistSans = Geist({
  subsets: ["latin", "latin-ext"],
  variable: "--font-geist-sans",
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin", "latin-ext"],
  variable: "--font-jetbrains-mono",
  display: "swap",
});

export const metadata: Metadata = {
  metadataBase: new URL(
    process.env.NEXT_PUBLIC_SITE_URL?.trim() || "https://gitupskill.dev"
  ),
  title: "GitUpskill — GitHub Yetenek Ağacı ve Geliştirici Kartı",
  description:
    "GitHub repolarından otomatik bağlı Skill Tree haritası, Boss Quest görevleri ve 6 aşamalı çerçeve evrimi geliştirici kartı üretin.",
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="tr"
      className={`${geistSans.variable} ${jetbrainsMono.variable}`}
      suppressHydrationWarning
    >
      <body className="min-h-screen bg-background text-foreground antialiased">
        <AnalyticsProvider>
          <I18nProvider>{children}</I18nProvider>
        </AnalyticsProvider>
      </body>
    </html>
  );
}
