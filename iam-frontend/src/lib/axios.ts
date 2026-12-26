import axios from "axios";
import { OIDC_STORAGE_KEY } from "./constants";

export const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "/api",
  withCredentials: true,
  headers: { "Content-Type": "application/json" }
});

export function hasStoredOidcAccessToken() {
  try {
    const stored = sessionStorage.getItem(OIDC_STORAGE_KEY);
    if (!stored) return false;
    const user = JSON.parse(stored) as { access_token?: unknown };
    return typeof user.access_token === "string" && user.access_token.length > 0;
  } catch {
    return false;
  }
}

http.interceptors.request.use((config) => {
  const stored = sessionStorage.getItem(OIDC_STORAGE_KEY);
  if (stored) {
    try {
      const token = (JSON.parse(stored) as { access_token?: string }).access_token;
      if (token) config.headers.Authorization = `Bearer ${token}`;
    } catch {
      sessionStorage.removeItem(OIDC_STORAGE_KEY);
    }
  }
  return config;
});

http.interceptors.response.use((response) => response, (error: unknown) => {
  if (axios.isAxiosError(error)) {
    if (error.response?.status === 401 && hasStoredOidcAccessToken()) {
      window.dispatchEvent(new CustomEvent("iam:session-expired"));
    } else if (error.response?.status === 403) {
      window.dispatchEvent(new CustomEvent("iam:forbidden"));
    }
  }
  return Promise.reject(error);
});
