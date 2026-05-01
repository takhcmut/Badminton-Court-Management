import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

function ok(data) {
  return { success: true, data };
}

function fail(err, fallback) {
  return { success: false, message: extractErrorMessage(err), data: fallback };
}

export async function getMembershipPackages() {
  try {
    const res = await http.get("/api/membership-packages");
    const details = unwrapDetails(res?.data);
    return ok(Array.isArray(details) ? details : []);
  } catch (err) {
    return fail(err, []);
  }
}

export async function getMyMembershipSubscriptions() {
  try {
    const res = await http.get("/api/membership-subscriptions/me");
    const details = unwrapDetails(res?.data);
    return ok(Array.isArray(details) ? details : []);
  } catch (err) {
    return fail(err, []);
  }
}

export async function subscribeMembershipPackage(packageId) {
  try {
    const res = await http.post(`/api/membership-packages/${packageId}/subscribe`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function cancelMembershipSubscription(subscriptionId) {
  try {
    const res = await http.post(`/api/membership-subscriptions/${subscriptionId}/cancel`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function getOwnerMembershipPackages() {
  try {
    const res = await http.get("/api/owner/membership-packages");
    const details = unwrapDetails(res?.data);
    return ok(Array.isArray(details) ? details : []);
  } catch (err) {
    return fail(err, []);
  }
}

export async function createOwnerMembershipPackage(payload) {
  try {
    const res = await http.post("/api/owner/membership-packages", payload);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}

export async function deleteOwnerMembershipPackage(packageId) {
  try {
    const res = await http.delete(`/api/owner/membership-packages/${packageId}`);
    return ok(unwrapDetails(res?.data));
  } catch (err) {
    return fail(err, null);
  }
}
