import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function getDashboard(params = {}) {
  try {
    const res = await http.get("/api/dashboard", { params });
    return { success: true, data: unwrapDetails(res?.data) };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: { role: "USER", summary: {} },
    };
  }
}
