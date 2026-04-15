import axios from "axios";
import { attachInterceptors } from "./interceptors";
import { createMockAdapter } from "./mock/mockServer";
import { getAccessToken } from "../../features/auth/utils/authStorage";

function resolveBaseUrl() {
  const configuredBaseUrl = String(import.meta.env.VITE_API_BASE_URL || "").trim();
  if (configuredBaseUrl) {
    return configuredBaseUrl;
  }

  if (import.meta.env.MODE === "development") {
    return "http://localhost:8080";
  }

  if (typeof window !== "undefined" && window.location?.origin) {
    return window.location.origin;
  }

  return "https://badminton-club-wagt.onrender.com";
}

const baseURL = resolveBaseUrl();
const allowMock =
  import.meta.env.MODE === "development" &&
  import.meta.env.VITE_USE_MOCK === "true";
const mockAdapter = allowMock ? createMockAdapter({ delayMs: 500 }) : null;
const defaultAdapter = axios.defaults.adapter;

const smartAdapter = (config) => {
  if (allowMock && mockAdapter && !getAccessToken()) {
    return mockAdapter(config);
  }
  return defaultAdapter(config);
};

export const http = axios.create({
  baseURL,
  adapter: allowMock ? smartAdapter : undefined,
});

attachInterceptors(http);
