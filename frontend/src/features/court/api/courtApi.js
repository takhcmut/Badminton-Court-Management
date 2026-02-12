import { http } from "../../../shared/api/http";

/**
 * @param {{ q?: string, role?: "PLAYER"|"OWNER"|"STAFF", page?: number, limit?: number }} params
 * @returns {Promise<import("../../../shared/api/api.types").ApiResponse<import("../../../shared/api/api.types").PageResponse<any>>>}
 */
export async function getCourts(params) {
  const res = await http.get("/courts", { params });
  return res.data;
}
