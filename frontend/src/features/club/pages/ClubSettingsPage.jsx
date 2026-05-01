import { useEffect, useRef, useState } from "react";
import { ArrowLeft, Upload } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { uploadCourtImage } from "../../court/api/courtUploadApi";
import { getClubImageUrl, normalizeStoredMediaPath } from "../../../shared/utils/media";
import { ProvinceSelect } from "../../../shared/components/ProvinceSelect";
import { useAdministrativeDivisions } from "../../../shared/hooks/useAdministrativeDivisions";
import { getClubDetail, updateClub } from "../api/clubApi";
import { SKILL_LEVEL_OPTIONS } from "../components/ClubSkillBadge";
import styles from "./ClubSettingsPage.module.css";

const JOIN_APPROVAL_OPTIONS = [
  {
    value: "MANUAL",
    label: "Manual approval",
    helper: "Managers review each join request before the player becomes a member.",
  },
  {
    value: "AUTO_APPROVE_ALL",
    label: "Auto approve all requests",
    helper: "Players become members immediately after submitting a join request.",
  },
  {
    value: "AUTO_APPROVE_BY_SKILL",
    label: "Auto approve by player skill level",
    helper:
      "Players are approved automatically when their displayed Player Skill Level matches or exceeds this club's skill requirement. This is separate from paid memberships and XP-based Player Progress.",
  },
];

export function ClubSettingsPage() {
  const navigate = useNavigate();
  const { clubId } = useParams();
  const fileInputRef = useRef(null);
  const submitFeedbackRef = useRef(null);
  const {
    provinces,
    loading: divisionLoading,
    error: divisionError,
    findProvinceCodeByName,
    resolveProvinceName,
  } = useAdministrativeDivisions();
  const [form, setForm] = useState({
    name: "",
    description: "",
    city: "",
    district: "",
    provinceCode: "",
    skillLevel: "",
    joinApprovalMode: "MANUAL",
    scheduleText: "",
    contactInfo: "",
    clubRules: "",
    imageUrl: "",
  });
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);
  const [pageError, setPageError] = useState("");
  const [submitError, setSubmitError] = useState("");
  const [success, setSuccess] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});

  useEffect(() => {
    let cancelled = false;

    async function loadClub() {
      setLoading(true);
      setPageError("");

      const result = await getClubDetail(clubId);
      if (cancelled) return;

      if (!result?.success) {
        setPageError(result?.message || "Unable to load club settings.");
        setLoading(false);
        return;
      }

      if (!result?.data?.permissions?.canEdit) {
        setPageError("Only club admins can edit club settings.");
        setLoading(false);
        return;
      }

      setForm({
        name: result.data?.name || "",
        description: result.data?.description || "",
        city: result.data?.city || "",
        district: result.data?.district || "",
        provinceCode: "",
        skillLevel: result.data?.skillLevel || "",
        joinApprovalMode: result.data?.joinApprovalMode || "MANUAL",
        scheduleText: result.data?.scheduleText || "",
        contactInfo: result.data?.contactInfo || "",
        clubRules: result.data?.clubRules || "",
        imageUrl: normalizeStoredMediaPath(result.data?.imageUrl),
      });
      setLoading(false);
    }

    loadClub();
    return () => {
      cancelled = true;
    };
  }, [clubId]);

  useEffect(() => {
    if (!provinces.length) return;
    if (form.provinceCode) return;
    if (!form.city && !form.district) return;

    const provinceCode = findProvinceCodeByName(form.city);

    setForm((current) => ({
      ...current,
      provinceCode,
      district: current.district || "",
    }));
  }, [
    provinces,
    form.city,
    form.district,
    form.provinceCode,
    findProvinceCodeByName,
  ]);

  const setField = (field) => (event) => {
    const value = event.target.value;
    setForm((current) => {
      if (field === "provinceCode") {
        return {
          ...current,
          provinceCode: value,
          city: resolveProvinceName(value),
          district: "",
        };
      }

      return { ...current, [field]: value };
    });
    setFieldErrors((current) => {
      if (field === "provinceCode") {
        return { ...current, provinceCode: "", district: "" };
      }
      return { ...current, [field]: "" };
    });
    setSubmitError("");
    setSuccess("");
  };

  const validate = () => {
    const nextErrors = {};
    if (!form.name.trim()) nextErrors.name = "Club name is required.";
    if (!form.description.trim()) nextErrors.description = "Description is required.";
    if (!form.provinceCode.trim()) nextErrors.provinceCode = "Province is required.";
    if (!form.skillLevel.trim()) nextErrors.skillLevel = "Skill level is required.";
    if (!JOIN_APPROVAL_OPTIONS.some((option) => option.value === form.joinApprovalMode)) {
      nextErrors.joinApprovalMode = "Choose a valid member approval workflow.";
    }
    return nextErrors;
  };

  const handleUploadClick = () => {
    fileInputRef.current?.click();
  };

  const handleFilePicked = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file) return;

    setUploading(true);
    setSubmitError("");
    const result = await uploadCourtImage(file);
    setUploading(false);

    if (!result?.success || !result?.data?.url) {
      setSubmitError(result?.message || "Unable to upload club image.");
      return;
    }

    setForm((current) => ({
      ...current,
      imageUrl: normalizeStoredMediaPath(result.data.url),
    }));
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    const nextErrors = validate();
    setFieldErrors(nextErrors);
    if (Object.keys(nextErrors).length > 0) return;

    setSaving(true);
    setSubmitError("");
    setSuccess("");

    const result = await updateClub(clubId, {
      name: form.name.trim(),
      description: form.description.trim(),
      city: resolveProvinceName(form.provinceCode),
      district: form.district.trim(),
      skillLevel: form.skillLevel.trim(),
      joinApprovalMode: form.joinApprovalMode,
      scheduleText: form.scheduleText.trim(),
      contactInfo: form.contactInfo.trim(),
      clubRules: form.clubRules.trim(),
      imageUrl: normalizeStoredMediaPath(form.imageUrl),
    });

    setSaving(false);

    if (!result?.success) {
      setSubmitError(result?.message || "Unable to save club settings.");
      return;
    }

    setSuccess("Club settings saved successfully.");
    submitFeedbackRef.current?.scrollIntoView({
      behavior: "smooth",
      block: "nearest",
    });
  };
  const selectedJoinApproval =
    JOIN_APPROVAL_OPTIONS.find((option) => option.value === form.joinApprovalMode) || JOIN_APPROVAL_OPTIONS[0];

  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <main className={styles.content}>
        <button type="button" className={styles.backButton} onClick={() => navigate("/my-clubs")}>
          <ArrowLeft className={styles.backIcon} />
          <span>Back to My Clubs</span>
        </button>

        <div className={styles.heading}>
          <h1 className={styles.title}>Settings</h1>
          <p className={styles.subtitle}>
            Manage your club details, approval workflow, and member-facing information in one place.
          </p>
        </div>

        {loading ? <div className={styles.feedback}>Loading club settings...</div> : null}
        {!loading && pageError ? <div className={styles.feedbackError}>{pageError}</div> : null}

        {!loading && !pageError ? (
          <form className={styles.form} onSubmit={handleSubmit}>
            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Club Information</h2>

              <div className={styles.field}>
                <label className={styles.label}>Club Name</label>
                <input className={styles.input} value={form.name} onChange={setField("name")} />
                {fieldErrors.name ? <div className={styles.error}>{fieldErrors.name}</div> : null}
              </div>

              <div className={styles.gridTwo}>
                <ProvinceSelect
                  label="Province"
                  required
                  value={form.provinceCode}
                  onChange={setField("provinceCode")}
                  options={provinces}
                  loading={divisionLoading}
                  error={fieldErrors.provinceCode || divisionError}
                  classNames={{
                    field: styles.field,
                    label: styles.label,
                    control: styles.input,
                    error: styles.error,
                    required: styles.required,
                  }}
                />

                <div className={styles.field}>
                  <label className={styles.label} htmlFor="club-settings-district">
                    District
                  </label>
                  <input
                    id="club-settings-district"
                    className={styles.input}
                    value={form.district}
                    onChange={setField("district")}
                    placeholder="Optional"
                  />
                  {fieldErrors.district ? <div className={styles.error}>{fieldErrors.district}</div> : null}
                </div>
              </div>

              <div className={styles.field}>
                <label className={styles.label}>Required Player Skill Level</label>
                <select className={styles.input} value={form.skillLevel} onChange={setField("skillLevel")}>
                  <option value="">Select required player skill level</option>
                  {SKILL_LEVEL_OPTIONS.map((option) => (
                    <option key={option} value={option}>
                      {option}
                    </option>
                  ))}
                </select>
                <div className={styles.helperText}>
                  This is the minimum player-facing skill level used by auto-approval. It is not the club membership package.
                </div>
                {fieldErrors.skillLevel ? <div className={styles.error}>{fieldErrors.skillLevel}</div> : null}
              </div>

              <div className={styles.field}>
                <label className={styles.label}>Description</label>
                <textarea className={`${styles.input} ${styles.textarea}`} rows={4} value={form.description} onChange={setField("description")} />
                {fieldErrors.description ? <div className={styles.error}>{fieldErrors.description}</div> : null}
              </div>
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Community Setup</h2>

              <div className={styles.field}>
                <label className={styles.label}>Member Approval</label>
                <select
                  className={styles.input}
                  value={form.joinApprovalMode}
                  onChange={setField("joinApprovalMode")}
                  disabled={saving}
                >
                  {JOIN_APPROVAL_OPTIONS.map((option) => (
                    <option key={option.value} value={option.value}>
                      {option.label}
                    </option>
                  ))}
                </select>
                <div className={styles.helperText}>{selectedJoinApproval.helper}</div>
                {fieldErrors.joinApprovalMode ? <div className={styles.error}>{fieldErrors.joinApprovalMode}</div> : null}
              </div>

              <div className={styles.field}>
                <label className={styles.label}>Schedule</label>
                <input className={styles.input} value={form.scheduleText} onChange={setField("scheduleText")} placeholder="Tuesday & Thursday, 18:00 - 21:00" />
              </div>

              <div className={styles.field}>
                <label className={styles.label}>Contact Info</label>
                <input className={styles.input} value={form.contactInfo} onChange={setField("contactInfo")} placeholder="Email, phone, or club contact link" />
              </div>

              <div className={styles.field}>
                <label className={styles.label}>Club Rules</label>
                <textarea className={`${styles.input} ${styles.textareaSmall}`} rows={4} value={form.clubRules} onChange={setField("clubRules")} placeholder="Any rules or expectations for members..." />
              </div>
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Club Visual</h2>

              <div className={styles.field}>
                <label className={styles.label}>Image URL</label>
                <div className={styles.imageRow}>
                  <input className={styles.input} value={form.imageUrl} onChange={setField("imageUrl")} placeholder="https://..." />
                  <button type="button" className={styles.uploadButton} onClick={handleUploadClick} disabled={uploading}>
                    <Upload className={styles.uploadIcon} />
                    <span>{uploading ? "Uploading" : "Upload"}</span>
                  </button>
                </div>

                <input
                  ref={fileInputRef}
                  type="file"
                  accept="image/*"
                  className={styles.hiddenInput}
                  onChange={handleFilePicked}
                />

                <div className={styles.previewFrame}>
                  <img
                    className={styles.previewImage}
                    src={getClubImageUrl(form.imageUrl)}
                    alt="Club preview"
                  />
                </div>
              </div>
            </section>

            <div ref={submitFeedbackRef} className={styles.submitFeedback} aria-live="polite">
              {submitError ? <div className={styles.feedbackErrorInline}>{submitError}</div> : null}
              {success ? <div className={styles.feedbackSuccessInline}>{success}</div> : null}
            </div>

            <div className={styles.actions}>
              <button type="submit" className={styles.saveButton} disabled={saving || uploading}>
                {saving ? "Saving..." : "Save Changes"}
              </button>
            </div>
          </form>
        ) : null}
      </main>

      <CourtFooter />
    </div>
  );
}
