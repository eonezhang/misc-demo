import { defineConfig } from "tsdown";

export default defineConfig({
  entry: ["src/index.ts", "src/msw-node.ts", "src/msw-browser.ts"],
  format: ["esm"],
  platform: "neutral",
  dts: {
    sourcemap: true,
  },
  sourcemap: true,
  clean: true,
});
