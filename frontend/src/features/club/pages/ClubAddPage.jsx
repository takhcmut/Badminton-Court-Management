import { useNavigate } from "react-router-dom";
import { createClub } from "../api/clubApi";
import { ClubUpsertLayout } from "../components/ClubUpsertLayout";
import { uploadCourtImage } from "../../court/api/courtUploadApi";

export default function ClubAddPage() {
  const navigate = useNavigate();

  return (
    <ClubUpsertLayout
      title="Add Club"
      subtitle="Create your club information"
      submitText="Create Club"
      onSubmit={createClub}
      onSuccess={async (data) => {
        if (data?.id) {
          navigate(`/clubs/${data.id}/manage`);
          return;
        }

        navigate("/my-clubs");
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
