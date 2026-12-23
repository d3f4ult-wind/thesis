import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: "standalone",
  async rewrites() {
    const minioUrl = (process.env.MINIO_URL ?? "http://localhost:9000").replace(/\/$/, "");
    return [{ source: "/files/:path*", destination: `${minioUrl}/thesis/:path*` }];
  },
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
