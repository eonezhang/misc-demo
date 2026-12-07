interface ImportMetaEnv {
  readonly DEV: boolean;
  readonly VITE_ENABLE_MSW?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
