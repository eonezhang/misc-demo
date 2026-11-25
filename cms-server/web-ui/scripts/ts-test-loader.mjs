import { existsSync, readFileSync, statSync } from "node:fs";
import { registerHooks } from "node:module";
import { dirname, resolve as resolvePath } from "node:path";
import { fileURLToPath, pathToFileURL } from "node:url";

const CANDIDATE_SUFFIXES = [
  ".ts",
  ".tsx",
  ".mts",
  ".js",
  ".mjs",
  "/index.ts",
  "/index.tsx",
  "/index.js",
];

function tryResolveFile(basePath) {
  if (existsSync(basePath) && statSync(basePath).isFile()) {
    return pathToFileURL(basePath).href;
  }
  for (const suffix of CANDIDATE_SUFFIXES) {
    const candidate = `${basePath}${suffix}`;
    if (existsSync(candidate) && statSync(candidate).isFile()) {
      return pathToFileURL(candidate).href;
    }
  }
  return null;
}

registerHooks({
  resolve(specifier, context, nextResolve) {
    if (specifier.startsWith("./") || specifier.startsWith("../")) {
      const parentDir = context.parentURL
        ? dirname(fileURLToPath(context.parentURL))
        : process.cwd();
      const hit = tryResolveFile(resolvePath(parentDir, specifier));
      if (hit) {
        return nextResolve(hit, context);
      }
    } else if (specifier.startsWith("@/") && context.parentURL) {
      let currentDir = dirname(fileURLToPath(context.parentURL));

      while (true) {
        const tsconfigPath = resolvePath(currentDir, "tsconfig.json");
        if (existsSync(tsconfigPath)) {
          try {
            const tsconfig = JSON.parse(readFileSync(tsconfigPath, "utf8"));
            const targets = tsconfig.compilerOptions?.paths?.["@/*"];
            if (Array.isArray(targets)) {
              for (const target of targets) {
                const aliasedPath = target.replace("*", specifier.slice(2));
                const hit = tryResolveFile(resolvePath(currentDir, aliasedPath));
                if (hit) {
                  return nextResolve(hit, context);
                }
              }
            }
          } catch {
            // Continue to a parent tsconfig if this one cannot be parsed.
          }
        }

        const parentDir = dirname(currentDir);
        if (parentDir === currentDir) {
          break;
        }
        currentDir = parentDir;
      }
    }
    return nextResolve(specifier, context);
  },
});
