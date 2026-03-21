import { http } from "../../../shared/api/http";

function unwrapDetails(payload) {
  if (!payload) return null;
  return payload.details ?? payload.data ?? payload.result ?? payload;
}

function extractErrorMessage(err) {
  const data = err?.response?.data;

  if (typeof data?.message === "string" && data.message.trim()) {
    return data.message;
  }

  if (typeof data?.error === "string" && data.error.trim()) {
    return data.error;
  }

  if (typeof data?.details === "string" && data.details.trim()) {
    return data.details;
  }

  if (Array.isArray(data?.errors) && data.errors.length > 0) {
    const first = data.errors[0];
    if (typeof first === "string") return first;
    if (typeof first?.message === "string") return first.message;
    if (typeof first?.defaultMessage === "string") return first.defaultMessage;
  }

  return err?.message || "Something went wrong";
}

export async function login(payload) {
  try {
    const res = await http.post("/api/auth/login", {
      email: payload.email,
      password: payload.password,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Login Successful",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function register(payload) {
  try {
    const res = await http.post("/api/auth/register", {
      fullName: payload.fullName,
      email: payload.email,
      password: payload.password,
      accountType: payload.accountType,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: "Register Successful",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function requestPasswordReset(payload) {
  try {
    const res = await http.post("/api/auth/forgot-password", {
      email: payload.email,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || "Reset code sent successfully",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}

export async function resetPassword(payload) {
  try {
    const res = await http.post("/api/auth/reset-password", {
      email: payload.email,
      code: payload.code,
      newPassword: payload.newPassword,
      confirmPassword: payload.confirmPassword,
    });

    return {
      success: true,
      data: unwrapDetails(res?.data),
      message: res?.data?.message || "Password reset successfully",
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}