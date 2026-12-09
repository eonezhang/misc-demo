/**
 * 统一错误契约。所有插件生命周期错误归一化为 PluginError，
 * 携带 pluginId/phase/code/retryable；UI 只显示安全摘要与诊断 ID。
 */

export type PluginPhase =
  | 'discover'
  | 'registered'
  | 'loading'
  | 'loaded'
  | 'activating'
  | 'active'
  | 'deactivating'
  | 'inactive';

export type PluginErrorCode =
  | 'SCHEMA_INVALID'
  | 'URL_REJECTED'
  | 'VERSION_INCOMPATIBLE'
  | 'DEPENDENCY_MISSING'
  | 'DEPENDENCY_CYCLE'
  | 'DEPENDENCY_BLOCKED'
  | 'MODULE_INVALID'
  | 'IDENTITY_MISMATCH'
  | 'CONTRIBUTION_INVALID'
  | 'CONTRIBUTION_CONFLICT'
  | 'ACTIVATION_FAILED'
  | 'DEACTIVATION_FAILED'
  | 'LOAD_TIMEOUT'
  | 'NETWORK'
  | 'ABORTED'
  | 'UNKNOWN';

/** 错误码 → 是否默认可重试。 */
const RETRYABLE_CODES: ReadonlySet<PluginErrorCode> = new Set<PluginErrorCode>([
  'LOAD_TIMEOUT',
  'NETWORK',
]);

export class PluginError extends Error {
  override readonly name = 'PluginError';
  readonly pluginId: string;
  readonly phase: PluginPhase;
  readonly code: PluginErrorCode;
  /** 内核可依据失败阶段调整重试语义（如加载幂等失败标记可重试）。 */
  retryable: boolean;
  /** 稳定诊断 ID（用于 UI 展示与日志关联）。 */
  readonly diagnostic: string;
  override readonly cause?: unknown;

  constructor(options: {
    pluginId: string;
    phase: PluginPhase;
    code: PluginErrorCode;
    message: string;
    cause?: unknown;
    retryable?: boolean;
    diagnostic?: string;
  }) {
    super(`${options.code}: ${options.message}`);
    this.pluginId = options.pluginId;
    this.phase = options.phase;
    this.code = options.code;
    this.retryable = options.retryable ?? RETRYABLE_CODES.has(options.code);
    this.cause = options.cause;
    this.diagnostic =
      options.diagnostic ??
      `MKFE-${options.code}-${Math.abs(hashCode(`${options.pluginId}:${options.phase}`))
        .toString(36)
        .toUpperCase()}`;
  }

  /** 安全摘要：不泄露凭据或完整配置。 */
  toSafeSummary(): string {
    return `[${this.diagnostic}] plugin "${this.pluginId}" failed at ${this.phase} (${this.code})`;
  }
}

function hashCode(input: string): number {
  let hash = 0;
  for (let i = 0; i < input.length; i++) {
    hash = (hash << 5) - hash + input.charCodeAt(i);
    hash |= 0;
  }
  return hash;
}

/** 将未知错误归一化为 PluginError。 */
export function toPluginError(
  error: unknown,
  pluginId: string,
  phase: PluginPhase,
  code: PluginErrorCode = 'UNKNOWN',
): PluginError {
  if (error instanceof PluginError) {
    return error;
  }
  const message = error instanceof Error ? error.message : String(error);
  return new PluginError({ pluginId, phase, code, message, cause: error });
}
