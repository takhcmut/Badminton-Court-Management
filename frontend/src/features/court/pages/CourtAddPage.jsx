import { useNavigate } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { createCourt, uploadCourtImage } from "../api/courtApi";

export default function CourtAddPage() {
  const navigate = useNavigate();

  const onSubmit = async (backendPayload) => {
    const res = await createCourt(backendPayload);
    if (!res.success) return res;
    navigate(-1);
    return res;
  };

  return (
    <CourtUpsertLayout
      title="Add Court"
      subtitle="Create court information and settings"
      submitText="Create Court"
      onSubmit={onSubmit}
      uploadImage={async (file) => {
        if (file.size > 2 * 1024 * 1024) {
          alert("Ảnh quá lớn (>2MB). Hãy chọn ảnh nhỏ hơn.");
          return "";
        }
        const raw = await uploadCourtImage(file);
        const resp = raw?.data ?? raw;
        const url =
          resp?.details?.url ??
          resp?.data?.details?.url ??
          resp?.url ??
          resp?.data?.url ??
          "";

        if (!url) {
          alert("Upload OK nhưng không nhận được URL. Xem tab Network -> Response của /api/uploads");
        }

        return String(url || "").trim();
      }}
    />
  );
}