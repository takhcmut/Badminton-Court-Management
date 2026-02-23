import { useNavigate } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { createCourt } from "../api/courtApi";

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
    />
  );
}
