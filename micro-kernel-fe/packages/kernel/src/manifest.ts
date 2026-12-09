/**
 * 不可信清单校验：schema、semver、ID、URL 规范化与可信 origin 限制。
 * 拒绝 userinfo、协议相对 URL、反斜杠、编码路径穿越和重复 ID。
 */

import { valid, validRange, satisfies } from 'semver';
import {
  DISCOVERY_SCHEMA_VERSION,
  KERNEL_API_VERSION,
  isValidPluginId,
  isSemverVersion,
  type PluginDescriptor,
  type PluginDiscovery,
} from '@micro-kernel-fe/contracts';
import { PluginError } from '@micro-kernel-fe/contracts';

export interface ManifestValidationOptions {
  /** 部署配置的可信 origin 列表；同 origin 始终允许。 */
  trustedOrigins: readonly string[];
  /** 当前页面 origin（同源判断基准）。 */
  currentOrigin: string;
}

export interface ValidatedManifest {
  schemaVersion: number;
  revision: string;
  plugins: PluginDescriptor[];
}

/** 校验并规范化整个发现清单。 */
export function validateDiscovery(
  raw: unknown,
  options: ManifestValidationOptions,
): ValidatedManifest {
  if (typeof raw !== 'object' || raw === null) {
    throw new PluginError({
      pluginId: 'registry',
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'discovery document must be an object',
    });
  }
  const doc = raw as Partial<PluginDiscovery>;
  if (doc.schemaVersion !== DISCOVERY_SCHEMA_VERSION) {
    throw new PluginError({
      pluginId: 'registry',
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: `unsupported schemaVersion ${String(doc.schemaVersion)}; expected ${DISCOVERY_SCHEMA_VERSION}`,
    });
  }
  if (typeof doc.revision !== 'string' || doc.revision.length === 0 || doc.revision.length > 128) {
    throw new PluginError({
      pluginId: 'registry',
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'revision must be a non-empty string',
    });
  }
  if (!Array.isArray(doc.plugins)) {
    throw new PluginError({
      pluginId: 'registry',
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'plugins must be an array',
    });
  }

  const seen = new Set<string>();
  const plugins: PluginDescriptor[] = [];
  for (const item of doc.plugins) {
    const descriptor = validateDescriptor(item, options);
    if (seen.has(descriptor.id)) {
      throw new PluginError({
        pluginId: descriptor.id,
        phase: 'discover',
        code: 'SCHEMA_INVALID',
        message: `duplicate plugin id "${descriptor.id}"`,
      });
    }
    seen.add(descriptor.id);
    plugins.push(descriptor);
  }
  return { schemaVersion: DISCOVERY_SCHEMA_VERSION, revision: doc.revision, plugins };
}

function validateDescriptor(
  raw: unknown,
  options: ManifestValidationOptions,
): PluginDescriptor {
  if (typeof raw !== 'object' || raw === null) {
    throw new PluginError({
      pluginId: 'unknown',
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'plugin descriptor must be an object',
    });
  }
  const d = raw as Partial<PluginDescriptor>;
  const pluginId = typeof d.id === 'string' ? d.id : 'unknown';

  if (!isValidPluginId(String(d.id))) {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: `invalid plugin id ${JSON.stringify(d.id)}`,
    });
  }
  if (typeof d.version !== 'string' || !isSemverVersion(d.version)) {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: `invalid semver version ${JSON.stringify(d.version)}`,
    });
  }
  if (typeof d.kernelApi !== 'string' || validRange(d.kernelApi) === null) {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: `invalid kernelApi range ${JSON.stringify(d.kernelApi)}`,
    });
  }
  if (!satisfies(KERNEL_API_VERSION, d.kernelApi)) {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'VERSION_INCOMPATIBLE',
      message: `kernelApi ${d.kernelApi} incompatible with host ${KERNEL_API_VERSION}`,
    });
  }
  if (typeof d.entry !== 'string') {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'entry must be a string URL',
    });
  }
  const entry = validateEntryUrl(d.entry, pluginId, options);
  if (d.dependencies !== undefined) {
    if (!Array.isArray(d.dependencies)) {
      throw new PluginError({
        pluginId,
        phase: 'discover',
        code: 'SCHEMA_INVALID',
        message: 'dependencies must be an array',
      });
    }
    for (const dep of d.dependencies) {
      if (
        typeof dep !== 'object' ||
        dep === null ||
        !isValidPluginId(String((dep as { id?: unknown }).id)) ||
        typeof (dep as { range?: unknown }).range !== 'string' ||
        validRange(String((dep as { range?: unknown }).range)) === null
      ) {
        throw new PluginError({
          pluginId,
          phase: 'discover',
          code: 'SCHEMA_INVALID',
          message: 'invalid dependency declaration',
        });
      }
    }
  }
  if (
    d.requiredPermissions !== undefined &&
    (!Array.isArray(d.requiredPermissions) ||
      d.requiredPermissions.some((p) => typeof p !== 'string' || p.length === 0))
  ) {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'invalid requiredPermissions',
    });
  }
  if (d.enabled !== undefined && typeof d.enabled !== 'boolean') {
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'enabled must be boolean',
    });
  }
  if (valid(d.version) === null) {
    // isSemverVersion 已校验，此处防御性
    throw new PluginError({
      pluginId,
      phase: 'discover',
      code: 'SCHEMA_INVALID',
      message: 'version not valid semver',
    });
  }
  return {
    id: d.id as string,
    version: d.version as string,
    kernelApi: d.kernelApi as string,
    entry,
    dependencies: d.dependencies,
    requiredPermissions: d.requiredPermissions,
    enabled: d.enabled,
  };
}

function validateEntryUrl(
  entry: string,
  pluginId: string,
  options: ManifestValidationOptions,
): string {
  if (entry.includes('\\')) {
    throw reject(pluginId, entry, 'backslash not allowed');
  }
  if (entry.startsWith('//')) {
    throw reject(pluginId, entry, 'protocol-relative URL rejected');
  }
  if (/%2e|%2f|%5c/i.test(entry)) {
    throw reject(pluginId, entry, 'encoded traversal characters rejected');
  }
  let url: URL;
  try {
    url = new URL(entry, options.currentOrigin);
  } catch {
    throw reject(pluginId, entry, 'unparseable URL');
  }
  if (url.protocol !== 'https:' && url.protocol !== 'http:') {
    throw reject(pluginId, entry, `protocol ${url.protocol} not allowed`);
  }
  if (url.username || url.password) {
    throw reject(pluginId, entry, 'userinfo not allowed');
  }
  if (url.pathname.includes('..')) {
    throw reject(pluginId, entry, 'path traversal rejected');
  }
  const allowed =
    url.origin === options.currentOrigin ||
    options.trustedOrigins.some((origin) => url.origin === origin);
  if (!allowed) {
    throw reject(pluginId, entry, `origin ${url.origin} is not trusted`);
  }
  if (!url.pathname.endsWith('mf-manifest.json')) {
    throw reject(pluginId, entry, 'entry must point to mf-manifest.json');
  }
  return url.toString();
}

function reject(pluginId: string, entry: string, reason: string): PluginError {
  return new PluginError({
    pluginId,
    phase: 'discover',
    code: 'URL_REJECTED',
    message: `entry rejected (${reason}): ${redactUrl(entry)}`,
  });
}

function redactUrl(url: string): string {
  return url.length > 160 ? `${url.slice(0, 157)}...` : url;
}
