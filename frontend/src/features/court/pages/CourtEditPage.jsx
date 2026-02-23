import { useEffect, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { updateCourt } from "../api/courtApi";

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
    return (
      <div style={{ padding: 24 }}>
        Không có dữ liệu.
      </div>
    );
  }

  return (
    <CourtUpsertLayout
      title="Edit Court"
      subtitle="Update court information and settings"
      submitText="Update Court"
      initialValues={initialValues}
      onSubmit={onSubmit}
    />
  );
}
