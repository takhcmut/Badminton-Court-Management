import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function createCourt(courtRequest) {
  try {
    const res = await http.post("/api/courts", courtRequest);
    return { success: true, data: unwrapDetails(res?.data) };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

export async function updateCourt(id, courtRequest) {
  try {
    const res = await http.put(`/api/courts/${id}`, courtRequest);
    return { success: true, data: unwrapDetails(res?.data) };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}

export async function deleteCourt(id) {
  try {
    await http.delete(`/api/courts/${id}`);
    return { success: true, data: true };
  } catch (err) {
    return { success: false, message: extractErrorMessage(err) };
  }
}