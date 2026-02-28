import { useEffect, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { updateCourt, uploadCourtImage } from "../api/courtApi";

export default function CourtEditPage() {
  const params = useParams();
  const id = params.id ?? params.courtId ?? params.court_id;
  const navigate = useNavigate();
  const location = useLocation();

  const [initialValues, setInitialValues] = useState(null);

  function toEditInitialValues(x) {
    const v = x?.raw ?? x ?? {};

    const amenities = v?.amenities && typeof v.amenities === "object" ? v.amenities : {};

    const photos = Array.isArray(v?.photos) ? v.photos.filter(Boolean) : [];
    const cover = v?.coverPhotoUrl ? String(v.coverPhotoUrl) : "";
    const photosNormalized = cover && !photos.includes(cover) ? [cover, ...photos] : photos;

    const hourlyRate = v?.hourlyRate ?? v?.baseHourlyRate ?? 0;

    return {
      ownerUserId: v?.ownerUserId ?? v?.owner_user_id ?? v?.ownerId ?? null,

      name: v?.name ?? "",
      addressLine: v?.addressLine ?? "",

      city: v?.city ?? "",
      district: v?.district ?? "",
      ward: v?.ward ?? "",

      latitude: v?.latitude ?? null,
      longitude: v?.longitude ?? null,

      hourlyRate: hourlyRate,

      openTime: v?.openTime ?? null,
      closeTime: v?.closeTime ?? null,

      isPublic: v?.isPublic ?? true,
      status: v?.status ?? "ACTIVE",

      amenities,
      photos: photosNormalized,
    };
  }

  useEffect(() => {
    const fromState = location.state?.initialValues;
    if (fromState) setInitialValues(toEditInitialValues(fromState));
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