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
          alert("Image is too large (> 2MB). Please choose a smaller image.");
          return "";
        }

        const up = await uploadCourtImage(file);

        if (!up.success) {
          alert(up.message || "Image upload failed.");
          return "";
        }

        return up.details?.url || "";
      }}
    />
  );
}