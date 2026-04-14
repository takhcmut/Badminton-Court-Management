import { http } from "../../../shared/api/http";
import { extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";
import { normalizeStoredMediaPath } from "../../../shared/utils/media";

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
        url: normalizeStoredMediaPath(details?.url),
      },
    };
  } catch (err) {
    return {
      success: false,
      message: extractErrorMessage(err),
    };
  }
}
