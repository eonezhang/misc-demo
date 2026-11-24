## Commands to check the code

- `pnpm install`：Install packages
- `pnpm run format:check`：Check code style
- `pnpm run lint`：Lint code style
- `pnpm exec tsc -b --force`：typescript check
- `pnpm exec lerna run typecheck --skip-nx-cache`: typescript check
- `pnpm exec lerna run build --skip-nx-cache`: build check

- `pnpm --filter @cms/portal-ui add -D tailwindcss @tailwindcss/vite`: add package to module

- `pnpm outdated --recursive`: check package version need to be updated
