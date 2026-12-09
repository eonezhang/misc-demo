export { MicroKernel, type KernelOptions, type KernelSessionProvider, type KernelLogger } from './kernel.js';
export { validateDiscovery, type ManifestValidationOptions, type ValidatedManifest } from './manifest.js';
export { resolveActivationOrder, findActiveDependents } from './dependencies.js';
export { ContributionTransaction, rollbackDisposers, type ContributionPublisher, type Disposer } from './contributions.js';
export type { ModuleLoader } from '@micro-kernel-fe/contracts';
