import path from "path";
import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  outputFileTracingRoot: path.join(__dirname),
  serverExternalPackages: ["@resvg/resvg-js"],
  reactStrictMode: true,
};

export default nextConfig;
