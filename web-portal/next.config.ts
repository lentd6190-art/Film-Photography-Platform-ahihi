import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  /* config options here */
  async rewrites() {
    return [
      {
        source: "/api/identity/:path*",
        destination: "http://localhost:5000/api/identity/:path*",
      },
      {
        source: "/api/resource/:path*",
        destination: "http://localhost:5000/api/resource/:path*",
      },
    ];
  },
  cacheComponents: true,
  partialPrefetching: true,
  async rewrites() {
    return [
      {
        source: "/api/resource/:path*",
        destination: "http://localhost:5000/api/resource/:path*",
      },
    ];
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
