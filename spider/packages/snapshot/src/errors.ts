/** 快照失败的三类原因：抓取、转换、写盘。调用方按 kind 决定重试还是暴露。 */
export const SnapshotErrorKind = {
  FETCH: "FETCH",
  CONVERT: "CONVERT",
  IO: "IO",
} as const;
export type SnapshotErrorKind = (typeof SnapshotErrorKind)[keyof typeof SnapshotErrorKind];

export class SnapshotError extends Error {
  readonly kind: SnapshotErrorKind;
  readonly url: string | undefined;

  constructor(kind: SnapshotErrorKind, message: string, url?: string, options?: { cause?: unknown }) {
    super(message, options);
    this.name = "SnapshotError";
    this.kind = kind;
    this.url = url;
  }
}