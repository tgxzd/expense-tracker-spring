import { HttpErrorResponse } from '@angular/common/http';

export function errorMessage(error: unknown, fallback: string): string {
  if (!(error instanceof HttpErrorResponse)) return fallback;
  const body = error.error as { message?: string; fields?: Record<string, string> } | null;
  if (body?.fields && Object.keys(body.fields).length) {
    return Object.entries(body.fields).map(([field, message]) => `${field}: ${message}`).join(' · ');
  }
  return body?.message || fallback;
}
