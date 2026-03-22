import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

export async function uploadCourtImage(file) {
  try {
    const fd = new FormData();
    fd.append("file", file);

    const res = await http.post("/api/uploads", fd);
    const details = unwrapDetails(res?.data);

    return {
      success: true,
      data: {
        ...details,
        url: String(details?.url || ""),
      },
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}