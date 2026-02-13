import { mockDb } from "./mockDb";

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function normalizePath(url = "") {
  const pure = String(url).split("?")[0];
  return pure.startsWith("/") ? pure : `/${pure}`;
}

function includesText(haystack, needle) {
  if (!needle) return true;
  return String(haystack || "").toLowerCase().includes(String(needle).toLowerCase());
}

function safeInt(v, fallback) {
  const n = Number(v);
  return Number.isFinite(n) && n > 0 ? Math.floor(n) : fallback;
}

function paginate(list, params = {}) {
  const { page = 1, limit = 12 } = params;
  const p = safeInt(page, 1);
  const l = safeInt(limit, 12);
  const start = (p - 1) * l;
  const items = list.slice(start, start + l);
  return { items, total: list.length, page: p, limit: l };
}

function ok(data) {
  return Promise.resolve({
    data,
    status: 200,
    statusText: "OK",
    headers: {},
    config: {},
  });
}

function notFound(method, url) {
  return Promise.reject({
    response: {
      status: 404,
      statusText: "Not Found",
      data: { success: false, message: `No mock route for ${method.toUpperCase()} ${url}` },
    },
  });
}

export function createMockAdapter({ delayMs = 250 } = {}) {
  return async (config) => {
    const { method = "get", url = "", params = {} } = config;
    await sleep(delayMs);

    const path = normalizePath(url);
    const m = method.toLowerCase();

    // Guest/Player: /courts (hoặc bạn có thể dùng /courts/browse)
    if (m === "get" && path === "/courts") {
      const q = params.q || "";
      const list = mockDb.courts.filter(
        (c) => includesText(c.name, q) || includesText(c.address, q)
      );
      return ok({ success: true, data: paginate(list, params) });
    }

    // Owner: /owner/courts
    if (m === "get" && path === "/owner/courts") {
      const q = params.q || "";
      const list = mockDb.ownerCourts.filter(
        (c) => includesText(c.name, q) || includesText(c.address, q)
      );
      return ok({ success: true, data: paginate(list, params) });
    }

    return notFound(method, url);
  };
}

export function setupMockServer(http) {
  http.defaults.adapter = createMockAdapter();
}
