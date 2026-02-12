import { courts, courtStaffAssignments, mockCurrentUser } from "./mockDb";

const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function normalizePath(url = "") {
  const pure = String(url).split("?")[0];
  return pure.startsWith("/") ? pure : `/${pure}`;
}

function includesText(haystack, needle) {
  if (!needle) return true;
  return String(haystack || "").toLowerCase().includes(String(needle).toLowerCase());
}

function filterByRole(inputCourts, role, userId) {
  if (role === "OWNER") return inputCourts.filter((c) => c.owner_user_id === userId);

  if (role === "STAFF") {
    const allowedCourtIds = new Set(
      courtStaffAssignments
        .filter((a) => a.user_id === userId && a.is_active)
        .map((a) => a.court_id)
    );
    return inputCourts.filter((c) => allowedCourtIds.has(c.id));
  }

  // PLAYER: public + active + not deleted
  return inputCourts.filter((c) => c.is_public && c.status === "ACTIVE" && !c.deleted_at);
}

function listCourts(params = {}) {
  const { q = "", role = "PLAYER", page = 1, limit = 12, city, district } = params;

  const roleFiltered = filterByRole(courts, role, mockCurrentUser.id);

  const textFiltered = roleFiltered.filter((c) => {
    const addr = `${c.address_line} ${c.ward || ""} ${c.district || ""} ${c.city || ""}`;
    return includesText(c.name, q) || includesText(addr, q);
  });

  const locationFiltered = textFiltered.filter((c) => {
    const okCity = city ? includesText(c.city, city) : true;
    const okDistrict = district ? includesText(c.district, district) : true;
    return okCity && okDistrict;
  });

  const total = locationFiltered.length;
  const p = Number(page) || 1;
  const l = Number(limit) || 12;
  const start = (p - 1) * l;
  const items = locationFiltered.slice(start, start + l);

  return {
    success: true,
    data: { items, total, page: p, limit: l },
  };
}

const routes = {
  "get /courts": ({ params }) => listCourts(params),
};

export function createMockAdapter({ delayMs = 450 } = {}) {
  return async function mockAdapter(config) {
    const method = (config.method || "get").toLowerCase();
    const path = normalizePath(config.url || "");
    const key = `${method} ${path}`;

    await sleep(delayMs);

    const handler = routes[key];
    if (!handler) {
      throw new Error(`Mock route not found: ${key}`);
    }

    const data = handler({
      params: config.params || {},
      body: config.data,
      headers: config.headers,
    });

    return {
      data,
      status: 200,
      statusText: "OK",
      headers: { "x-mock": "true" },
      config,
      request: {},
    };
  };
}
