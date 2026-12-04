import type { NextConfig } from "next";
import path from "path";

// Forward the application API controllers without publishing Spring's operational endpoints.
const apiResources = [
  "agendamento",
  "arquivo",
  "atendimentos",
  "auth",
  "pacientes",
  "pressigned",
  "profissionais",
];

const nextConfig: NextConfig = {
  basePath: "/atendimento",
  output: "standalone",
  turbopack: {
    root: path.join(__dirname),
  },
  async rewrites() {
    const backendUrl = (
      process.env.BACKEND_URL ||
      `http://localhost:${process.env.SERVER_PORT || "8080"}`
    ).replace(/\/+$/, "");

    return apiResources.map((resource) => ({
      source: `/api/${resource}/:path*`,
      destination: `${backendUrl}/atendimento/${resource}/:path*`,
    }));
  },
};

export default nextConfig;
