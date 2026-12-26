import axios from "axios";

export function extractApiError(error: unknown, fallback = "Operation failed"): string {
  if (axios.isAxiosError(error)) {
    const data = error.response?.data as
      | { detail?: string; title?: string; errors?: Array<{ field?: string; message?: string }> }
      | undefined;
    if (data?.errors && data.errors.length > 0) {
      return data.errors.map((e) => (e.field ? `${e.field}: ${e.message}` : e.message)).join("; ");
    }
    if (data?.detail) return data.detail;
    if (data?.title) return data.title;
    return error.message || fallback;
  }
  if (error instanceof Error) return error.message;
  return fallback;
}
