import { useEffect, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { updateCourt } from "../api/courtApi";

// đọc file ảnh -> base64 data URL
function fileToDataUrl(file) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onerror = () => reject(new Error("read failed"));
    reader.onload = () => resolve(String(reader.result || ""));
    reader.readAsDataURL(file);
  });
}

export default function CourtEditPage() {
  const params = useParams();
  const id = params.id ?? params.courtId ?? params.court_id;
  const navigate = useNavigate();
  const location = useLocation();

  const [initialValues, setInitialValues] = useState(null);

  useEffect(() => {
    const fromState = location.state?.initialValues;
    if (fromState) setInitialValues(fromState);
  }, [location.state]);

  const onSubmit = async (backendPayload) => {
    const res = await updateCourt(id, backendPayload);
    if (!res.success) return res;
    navigate(-1);
    return res;
  };

  if (!initialValues) {
    return <div style={{ padding: 24 }}>Không có dữ liệu.</div>;
  }

  return (
    <CourtUpsertLayout
      title="Edit Court"
      subtitle="Update court information and settings"
      submitText="Update Court"
      initialValues={initialValues}
      onSubmit={onSubmit}
      uploadImage={async (file) => {
        // local demo: trả về base64 string để gửi BE
        // (khuyến nghị: giới hạn kích thước ảnh để khỏi quá nặng)
        if (file.size > 2 * 1024 * 1024) {
          alert("Ảnh quá lớn (>2MB). Hãy chọn ảnh nhỏ hơn.");
          return "";
        }
        return await fileToDataUrl(file);
      }}
    />
  );
}