import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getClubDetail, updateClub } from "../api/clubApi";
import { ClubUpsertLayout } from "../components/ClubUpsertLayout";
import { uploadCourtImage } from "../../court/api/courtUploadApi";

export default function ClubEditPage() {
  const navigate = useNavigate();
  const { clubId } = useParams();

  const [initialValues, setInitialValues] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    let cancelled = false;

    (async () => {
      setLoading(true);
      setError("");

      const result = await getClubDetail(clubId);

      if (cancelled) return;

      if (!result?.success) {
        setError(result?.message || "Unable to load club details.");
        setLoading(false);
        return;
      }

      if (!result?.data?.permissions?.canEdit) {
        setInitialValues(null);
        setError("You do not have permission to edit this club.");
        setLoading(false);
        return;
      }

      setInitialValues(result.data || null);
      setLoading(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [clubId]);

  return (
    <ClubUpsertLayout
      title="Edit Club"
      subtitle="Update your club information"
      submitText="Save Changes"
      initialValues={initialValues}
      loading={loading}
      feedback={!loading ? error || (!initialValues ? "Club not found." : "") : ""}
      feedbackTone="error"
      onSubmit={(payload) => updateClub(clubId, payload)}
      onSuccess={async () => {
        navigate(`/clubs/${clubId}/manage`);
      }}
      uploadImage={async (file) => {
        if (file.size > 5 * 1024 * 1024) {
          alert("Image is too large (> 5MB). Please choose a smaller image.");
          return "";
        }

        const result = await uploadCourtImage(file);
        if (!result?.success) {
          alert(result?.message || "Image upload failed.");
          return "";
        }

        return result?.data?.url || "";
      }}
    />
  );
}
