/**
 * @jest-environment node
 */
import fs from "fs";
import path from "path";

import nextConfig from "../../next.config";

type Rewrite = { source: string; destination: string };

const controllersDir = path.join(
  __dirname,
  "../../../../backend/atendimento/src/main/java/br/org/apae/atendimento/controllers",
);

async function loadRewrites(backendUrl?: string): Promise<Rewrite[]> {
  const previous = process.env.BACKEND_URL;
  if (backendUrl === undefined) {
    delete process.env.BACKEND_URL;
  } else {
    process.env.BACKEND_URL = backendUrl;
  }
  try {
    const rewrites = await nextConfig.rewrites!();
    if (!Array.isArray(rewrites)) {
      throw new Error("rewrites deve retornar uma lista simples");
    }
    return rewrites as Rewrite[];
  } finally {
    if (previous === undefined) {
      delete process.env.BACKEND_URL;
    } else {
      process.env.BACKEND_URL = previous;
    }
  }
}

function controllerResources(): string[] {
  return fs
    .readdirSync(controllersDir)
    .filter((file) => file.endsWith(".java"))
    .flatMap((file) => {
      const source = fs.readFileSync(path.join(controllersDir, file), "utf8");
      const match = source.match(/@RequestMapping\(\s*"\/([^"/]+)"\s*\)/);
      return match ? [match[1]] : [];
    })
    .sort();
}

function matches(rewrite: Rewrite, requestPath: string): boolean {
  const prefix = rewrite.source.replace("/:path*", "");
  return requestPath === prefix || requestPath.startsWith(`${prefix}/`);
}

describe("rewrites do Next.js para a API de Atendimento", () => {
  it("encaminha somente os controllers da API, sem endpoints operacionais", async () => {
    const rewrites = await loadRewrites("http://atendimento:8080/");

    for (const rewrite of rewrites) {
      expect(rewrite.source).toMatch(/^\/api\/[a-z-]+\/:path\*$/);
      const resource = rewrite.source.split("/")[2];
      expect(rewrite.destination).toBe(`http://atendimento:8080/atendimento/${resource}/:path*`);
    }
    for (const blocked of ["/api/actuator", "/api/actuator/health", "/api/error", "/api", "/api/"]) {
      expect(rewrites.some((rewrite) => matches(rewrite, blocked))).toBe(false);
    }
    expect(rewrites.some((rewrite) => matches(rewrite, "/api/auth/login"))).toBe(true);
    expect(rewrites.some((rewrite) => matches(rewrite, "/api/pacientes"))).toBe(true);
  });

  it("cobre todos os @RequestMapping dos controllers do backend", async () => {
    const resources = (await loadRewrites()).map((rewrite) => rewrite.source.split("/")[2]).sort();
    const controllers = controllerResources();

    expect(controllers.length).toBeGreaterThan(0);
    expect(resources).toEqual(controllers);
  });

  it("usa a porta local do Spring quando BACKEND_URL nao esta definido", async () => {
    const [first] = await loadRewrites();

    expect(first.destination.startsWith(`http://localhost:${process.env.SERVER_PORT || "8080"}/atendimento/`)).toBe(true);
  });
});
