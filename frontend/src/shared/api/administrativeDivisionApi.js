import { http } from "./http";
import { extractError, extractErrorMessage, unwrapDetails } from "../utils/courtApiHelper";

const EXTERNAL_ADMIN_DIVISION_ENDPOINTS = [
  "https://provinces.open-api.vn/api/?depth=3",
  "https://provinces.open-api.vn/api/v2/?depth=3",
];

async function fetchExternalAdministrativeDivisions(url) {
  const response = await fetch(url, {
    method: "GET",
    headers: {
      Accept: "application/json",
    },
  });

  if (!response.ok) {
    throw new Error(`Administrative division API returned status ${response.status}`);
  }

  const payload = await response.json();
  return Array.isArray(payload) ? payload : [];
}

export async function getAdministrativeDivisions() {
  let lastError = null;

  try {
    const res = await http.get("/api/administrative-divisions");
    const details = unwrapDetails(res?.data);

    return {
      success: true,
      data: Array.isArray(details) ? details : [],
    };
  } catch (err) {
    lastError = err;
  }

  for (const endpoint of EXTERNAL_ADMIN_DIVISION_ENDPOINTS) {
    try {
      const data = await fetchExternalAdministrativeDivisions(endpoint);
      return {
        success: true,
        data,
      };
    } catch (err) {
      lastError = err;
    }
  }

  return {
    success: false,
    message: extractErrorMessage(lastError),
    error: extractError(lastError),
    data: [],
  };
}
