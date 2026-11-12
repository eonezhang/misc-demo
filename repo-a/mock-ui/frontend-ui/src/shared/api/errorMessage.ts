import type { SerializedError } from '@reduxjs/toolkit';
import type { FetchBaseQueryError } from '@reduxjs/toolkit/query';

export function errorMessage(
  error: FetchBaseQueryError | SerializedError | undefined,
  fallback: string
): string {
  if (!error) return fallback;
  if ('status' in error) {
    return typeof error.status === 'number' ? `HTTP Error ${error.status}` : error.error;
  }
  return error.message || fallback;
}
