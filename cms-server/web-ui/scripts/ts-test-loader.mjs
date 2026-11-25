import { existsSync, statSync } from 'node:fs';
import { registerHooks } from 'node:module';
import { dirname, resolve as resolvePath } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const CANDIDATE_SUFFIXES = [
  '.ts',
  '.tsx',
  '.mts',
  '.js',
  '.mjs',
  '/index.ts',
  '/index.tsx',
  '/index.js',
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
    if (specifier.startsWith('./') || specifier.startsWith('../')) {
      const parentDir = context.parentURL ? dirname(fileURLToPath(context.parentURL)) : process.cwd();
      const hit = tryResolveFile(resolvePath(parentDir, specifier));
      if (hit) {
        return nextResolve(hit, context);
      }
    } else if (specifier.startsWith('@/') && context.parentURL) {
      const parentPath = fileURLToPath(context.parentURL);
      const srcIndex = parentPath.lastIndexOf('/src/');
      if (srcIndex !== -1) {
        const srcRoot = parentPath.slice(0, srcIndex + 4);
        const hit = tryResolveFile(resolvePath(srcRoot, specifier.slice(2)));
        if (hit) {
          return nextResolve(hit, context);
        }
      }
    }
    return nextResolve(specifier, context);
  },
});
