import { http } from "../../../shared/api/http";
import {
  extractErrorMessage,
  unwrapDetails,
} from "../../../shared/utils/courtApiHelper";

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