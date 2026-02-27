import { useNavigate } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { createCourt } from "../api/courtApi";

// đọc file ảnh -> base64 data URL
function fileToDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("read failed"));
    reader.onload = () => resolve(String(reader.result || ""));
    reader.readAsDataURL(file);
  });
}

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
        return await fileToDataUrl(file);
      }}
    />
  );
}