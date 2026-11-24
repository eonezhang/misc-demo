import { readdirSync, rmSync } from "node:fs";
import { join } from "node:path";

const targets = new Set(process.argv.slice(2));
const SKIP_DESCENT = new Set([".git", "node_modules", ".nx"]);

if (targets.size === 0) {
  targets.add("dist");
  targets.add("node_modules");
  targets.add(".nx");
}

function removeTargets(directory) {
  let entries;

  try {
    entries = readdirSync(directory, { withFileTypes: true });
  } catch {
    return;
  }

  for (const entry of entries) {
    if (!entry.isDirectory() || entry.name === ".git") {
      continue;
    }

    const path = join(directory, entry.name);

    if (targets.has(entry.name)) {
      rmSync(path, {
        recursive: true,
        force: true,
        maxRetries: 3,
        retryDelay: 100,
      });
    } else if (!SKIP_DESCENT.has(entry.name)) {
      removeTargets(path);
    }
  }
}

removeTargets(process.cwd());
