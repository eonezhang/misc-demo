import { readdirSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { defineConfig } from "vitest/config";

// vitest 不读 tsconfig 的 paths，每个模块要各自把 @ 指向自己的 src。
const root = fileURLToPath(new URL(".", import.meta.url));
const modules = ["apps", "packages"].flatMap((group) =>
  readdirSync(new URL(`./${group}`, import.meta.url), { withFileTypes: true })
    .filter((entry) => entry.isDirectory())
    .map((entry) => `${group}/${entry.name}`),
);

export default defineConfig({
  test: {
    projects: modules.map((dir) => ({
      resolve: { alias: { "@": `${root}${dir}/src` } },
      test: { include: [`${dir}/src/**/*.test.ts`], environment: "node" },
    })),
  },
});