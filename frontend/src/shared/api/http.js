import axios from "axios";
import { attachInterceptors } from "./interceptors";
import { createMockAdapter } from "./mock/mockServer";

const baseURL = import.meta.env.VITE_API_BASE_URL || "http://localhost:8080";
const useMock = import.meta.env.VITE_USE_MOCK === "true"; 

export const http = axios.create({
  baseURL,
  adapter: useMock ? createMockAdapter({ delayMs: 500 }) : undefined,
});

attachInterceptors(http);
