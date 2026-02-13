import { http } from "../../../shared/api/http";

/**
 * Guest/Player
 * @param {{ q?: string, role?: "PLAYER"|"OWNER"|"STAFF", page?: number, limit?: number }} params
 */
export async function getCourts(params) {
  const res = await http.get("/courts", { params });
  return res.data;
}

/**
 * Owner
 * @param {{ q?: string, page?: number, limit?: number }} params
 * @returns {Promise<{success:boolean, data:{items:any[], total:number, page:number, limit:number}, message?:string}>}
 */
export async function getOwnerCourts(params) {
  const res = await http.get("/owner/courts", { params });
  return res.data;
}
