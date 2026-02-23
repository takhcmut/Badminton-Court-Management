import { mockDb } from "./mockDb";

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function normalizePath(url = "") {
  const pure = String(url).split("?")[0];
  return pure.startsWith("/") ? pure : `/${pure}`;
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

function apiResponse(details, status = 200) {
  const statusText = status === 201 ? "CREATED" : status === 204 ? "NO_CONTENT" : "OK";
  return { code: `${status} ${statusText}`, status: statusText, details };
}

function ok(data, status = 200) {
  return Promise.resolve({
    data,
    status,
    statusText: status === 201 ? "Created" : status === 204 ? "No Content" : "OK",
    headers: {},
    config: {},
  });
}

export function createMockAdapter({ delayMs = 250 } = {}) {
  return async (config) => {
    const { method = "get", url = "", params = {} } = config;
    await sleep(delayMs);

    const path = normalizePath(url);
    const m = method.toLowerCase();

    // GET /api/courts
    if (m === "get" && path === "/api/courts") {
      return ok(apiResponse(mockDb.courts, 200), 200);
    }

    // GET /api/courts/owner/{ownerId}
    if (m === "get" && path.startsWith("/api/courts/owner/")) {
      const ownerId = path.split("/").pop();
      const list = mockDb.courts.filter((c) => c.owner_user_id === ownerId);
      return ok(apiResponse(list, 200), 200);
    }

    return notFound(method, url);
  };
}


export function setupMockServer(http) {
  http.defaults.adapter = createMockAdapter();
}
