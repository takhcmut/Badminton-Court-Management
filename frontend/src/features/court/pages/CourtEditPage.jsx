import { useEffect, useState } from "react";
import { useLocation, useParams } from "react-router-dom";
import CourtUpsertLayout from "../components/CourtUpsertLayout";
import { updateCourt } from "../api/courtCommandApi";
import { uploadCourtImage } from "../api/courtUploadApi";
import { getCourtDetail } from "../api/publicCourtApi";

export default function CourtEditPage() {
  const params = useParams();
  const id = params.id ?? params.courtId ?? params.court_id;
  const location = useLocation();

  const [initialValues, setInitialValues] = useState(null);
  const [loading, setLoading] = useState(true);

  function toEditInitialValues(x) {
    const v = x?.raw ?? x ?? {};

    const amenities = v?.amenities && typeof v.amenities === "object" ? v.amenities : {};

    const photos = Array.isArray(v?.photos) ? v.photos.filter(Boolean) : [];
    const cover = typeof v?.coverPhotoUrl === "string" ? v.coverPhotoUrl.trim() : "";
    const imageUrl = typeof v?.imageUrl === "string" ? v.imageUrl.trim() : "";
    const image = typeof v?.image === "string" ? v.image.trim() : "";

    const photosNormalized = uniqKeepOrder([
      ...(cover ? [cover] : []),
      ...(imageUrl ? [imageUrl] : []),
      ...(image ? [image] : []),
      ...photos,
    ]);

    const hourlyRate = v?.hourlyRate ?? v?.baseHourlyRate ?? 0;

    return {
      id: v?.id ?? id ?? null,
      ownerUserId: v?.ownerUserId ?? v?.owner_user_id ?? v?.ownerId ?? null,

      name: v?.name ?? "",
      addressLine: v?.addressLine ?? "",

      city: v?.city ?? "",
      provinceCode: v?.provinceCode ?? v?.province_code ?? "",
      district: v?.district ?? "",
      districtCode: v?.districtCode ?? v?.district_code ?? "",
      ward: v?.ward ?? "",
      wardCode: v?.wardCode ?? v?.ward_code ?? "",

      latitude: v?.latitude ?? null,
      longitude: v?.longitude ?? null,

      hourlyRate,
      openTime: v?.openTime ?? "06:00",
      closeTime: v?.closeTime ?? "22:00",

      isPublic: v?.isPublic ?? true,
      status: v?.status ?? "ACTIVE",

      amenities,
      photos: photosNormalized,
      coverPhotoUrl: cover || photosNormalized[0] || "",
      imageUrl: imageUrl || cover || photosNormalized[0] || "",
    };
  }

  useEffect(() => {
    let mounted = true;

    (async () => {
      const fromState = location.state?.initialValues;
      const fallbackValues = fromState ? toEditInitialValues(fromState) : null;

      try {
        setLoading(true);

        if (fallbackValues) {
          if (!mounted) return;
          setInitialValues(fallbackValues);
        }

        if (!id) {
          if (!mounted) return;
          setInitialValues(null);
          return;
        }

        const res = await getCourtDetail(id);
        if (!res?.success) {
          throw new Error(res?.message || "Unable to load court detail.");
        }
        const payload = res?.details ?? res?.data ?? res?.result ?? res?.raw ?? res;

        if (!mounted) return;
        setInitialValues(toEditInitialValues(payload));
      } catch (e) {
        if (!mounted) return;
        setInitialValues(fallbackValues);
      } finally {
        if (mounted) setLoading(false);
      }
    })();

    return () => {
      mounted = false;
    };
  }, [id, location.state]);

  const onSubmit = async (backendPayload) => {
    const res = await updateCourt(id, backendPayload);
    return res;
  };

  if (loading) {
    return <div style={{ padding: 24 }}>Loading...</div>;
  }

  if (!initialValues) {
    return <div style={{ padding: 24 }}>No data available.</div>;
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

        return up.data?.url || "";
      }}
      allowStatusEdit
    />
  );
}

function uniqKeepOrder(list) {
  const seen = new Set();
  const out = [];
  for (const item of list || []) {
    const key = String(item ?? "").trim();
    if (!key) continue;
    if (seen.has(key)) continue;
    seen.add(key);
    out.push(key);
  }
  return out;
}
