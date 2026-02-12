import axios from "axios";
import { attachInterceptors } from "./interceptors";
import { createMockAdapter } from "./mock/mockServer";

const baseURL = import.meta.env.VITE_API_BASE_URL || "/api";
const useMock = import.meta.env.VITE_USE_MOCK !== "false";

export const http = axios.create({
  baseURL,
  adapter: useMock ? createMockAdapter({ delayMs: 500 }) : undefined,
});

attachInterceptors(http);
