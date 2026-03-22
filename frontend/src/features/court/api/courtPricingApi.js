import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function getCourtPricingDetail(courtId) {
  try {
    const res = await http.get(`/api/courts/${courtId}/pricing`);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function saveCourtPricing(courtId, payload) {
  try {
    const res = await http.put(`/api/courts/${courtId}/pricing`, payload);
    return {
      success: true,
      data: unwrapDetails(res?.data),
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}