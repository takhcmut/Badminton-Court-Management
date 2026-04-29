import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function getMembershipSnapshot() {
  try {
    const res = await http.get("/api/users/me/membership");
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: null,
    };
  }
}

export async function getXpActivities() {
  try {
    const res = await http.get("/api/users/me/xp-activities");
    return {
      success: true,
      data: unwrapDetails(res?.data) || [],
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
      data: [],
    };
  }
}
