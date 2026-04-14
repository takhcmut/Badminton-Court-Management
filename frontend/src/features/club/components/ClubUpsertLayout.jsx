import { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import { ArrowLeft, Upload } from "lucide-react";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getClubImageUrl, normalizeStoredMediaPath } from "../../../shared/utils/media";
import { ProvinceSelect } from "../../../shared/components/ProvinceSelect";
import { useAdministrativeDivisions } from "../../../shared/hooks/useAdministrativeDivisions";
import { SKILL_LEVEL_OPTIONS } from "./ClubSkillBadge";
import styles from "./ClubUpsertLayout.module.css";

export function ClubUpsertLayout({
  title,
  subtitle,
  submitText,
  initialValues = null,
  onSubmit,
  onSuccess,
  uploadImage,
  loading = false,
  feedback = "",
  feedbackTone = "neutral",
}) {
  const navigate = useNavigate();
  const fileInputRef = useRef(null);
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
    scheduleText: "",
    contactInfo: "",
    clubRules: "",
    imageUrl: "",
  });
  const [errors, setErrors] = useState({});
  const [submitError, setSubmitError] = useState("");
  const [saving, setSaving] = useState(false);
  const [uploading, setUploading] = useState(false);

  useEffect(() => {
    if (!initialValues) return;

    setForm({
      name: initialValues?.name || "",
      description: initialValues?.description || "",
      city: initialValues?.city || "",
      district: initialValues?.district || "",
      provinceCode: "",
      skillLevel: initialValues?.skillLevel || "",
      scheduleText: initialValues?.scheduleText || "",
      contactInfo: initialValues?.contactInfo || "",
      clubRules: initialValues?.clubRules || "",
      imageUrl: normalizeStoredMediaPath(initialValues?.imageUrl),
    });
  }, [initialValues]);

  useEffect(() => {
    if (!initialValues) return;
    if (!provinces.length) return;
    if (form.provinceCode) return;

    const provinceCode = findProvinceCodeByName(initialValues?.city);

    setForm((prev) => ({
      ...prev,
      provinceCode,
      district: initialValues?.district || "",
    }));
  }, [
    initialValues,
    provinces,
    form.provinceCode,
    findProvinceCodeByName,
  ]);

  const setField = (field) => (event) => {
    const value = event.target.value;
    setForm((prev) => {
      if (field === "provinceCode") {
        return {
          ...prev,
          provinceCode: value,
          city: resolveProvinceName(value),
          district: "",
        };
      }

      return { ...prev, [field]: value };
    });
    setErrors((prev) => {
      if (field === "provinceCode") {
        return { ...prev, provinceCode: "", district: "" };
      }
      return { ...prev, [field]: "" };
    });
    setSubmitError("");
  };

  const validate = () => {
    const next = {};

    if (!String(form.name || "").trim()) next.name = "Club name is required.";
    if (!String(form.description || "").trim()) next.description = "Description is required.";
    if (!String(form.provinceCode || "").trim()) next.provinceCode = "Province is required.";
    if (!String(form.skillLevel || "").trim()) next.skillLevel = "Skill level is required.";

    return next;
  };

  const handleUploadClick = () => {
    fileInputRef.current?.click();
  };

  const handleFilePicked = async (event) => {
    const file = event.target.files?.[0];
    event.target.value = "";
    if (!file || !uploadImage) return;

    try {
      setUploading(true);
      const url = await uploadImage(file);
      if (url) {
        setForm((prev) => ({ ...prev, imageUrl: normalizeStoredMediaPath(url) }));
      }
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    const validation = validate();
    setErrors(validation);
    if (Object.keys(validation).length > 0) return;

    setSaving(true);
    setSubmitError("");

    const payload = {
      name: form.name.trim(),
      description: form.description.trim(),
      city: resolveProvinceName(form.provinceCode),
      district: form.district.trim(),
      skillLevel: form.skillLevel.trim(),
      scheduleText: form.scheduleText.trim(),
      contactInfo: form.contactInfo.trim(),
      clubRules: form.clubRules.trim(),
      imageUrl: normalizeStoredMediaPath(form.imageUrl),
    };

    const result = await onSubmit?.(payload);

    setSaving(false);

    if (!result?.success) {
      setSubmitError(result?.message || "Unable to save club information.");
      return;
    }

    await onSuccess?.(result?.data);
  };
  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <main className={styles.main}>
        <button type="button" className={styles.back} onClick={() => navigate(-1)}>
          <ArrowLeft className={styles.backIcon} />
          <span>Back</span>
        </button>

        <h1 className={styles.title}>{title}</h1>
        <p className={styles.subtitle}>{subtitle}</p>

        {loading ? <div className={styles.statusCard}>Loading club...</div> : null}

        {!loading && feedback ? (
          <div
            className={`${styles.statusCard} ${
              feedbackTone === "error" ? styles.statusCardError : ""
            }`}
          >
            {feedback}
          </div>
        ) : null}

        {!loading && !feedback ? (
          <form className={styles.card} onSubmit={handleSubmit}>
            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-name">
                Club Name <span className={styles.required}>*</span>
              </label>
              <input
                id="club-name"
                className={styles.input}
                value={form.name}
                onChange={setField("name")}
                placeholder="Saigon Shuttlers"
              />
              {errors.name ? <div className={styles.error}>{errors.name}</div> : null}
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-description">
                Description <span className={styles.required}>*</span>
              </label>
              <textarea
                id="club-description"
                className={`${styles.input} ${styles.textarea}`}
                rows={4}
                value={form.description}
                onChange={setField("description")}
                placeholder="Describe your club, who can join, what makes it special..."
              />
              {errors.description ? <div className={styles.error}>{errors.description}</div> : null}
            </div>

            <div className={styles.gridTwo}>
              <ProvinceSelect
                id="club-city"
                label="Province"
                required
                value={form.provinceCode}
                onChange={setField("provinceCode")}
                options={provinces}
                loading={divisionLoading}
                error={errors.provinceCode || divisionError}
                classNames={{
                  field: styles.field,
                  label: styles.label,
                  control: styles.input,
                  error: styles.error,
                  required: styles.required,
                  }}
                />

              <div className={styles.field}>
                <label className={styles.label} htmlFor="club-district">
                  District
                </label>
                <input
                  id="club-district"
                  className={styles.input}
                  value={form.district}
                  onChange={setField("district")}
                  placeholder="Optional"
                />
                {errors.district ? <div className={styles.error}>{errors.district}</div> : null}
              </div>
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-skill-level">
                Skill Level <span className={styles.required}>*</span>
              </label>
              <select
                id="club-skill-level"
                className={styles.input}
                value={form.skillLevel}
                onChange={setField("skillLevel")}
              >
                <option value="">Select skill level</option>
                {SKILL_LEVEL_OPTIONS.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
              {errors.skillLevel ? <div className={styles.error}>{errors.skillLevel}</div> : null}
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-schedule">
                Schedule
              </label>
              <input
                id="club-schedule"
                className={styles.input}
                value={form.scheduleText}
                onChange={setField("scheduleText")}
                placeholder="Tuesday & Thursday, 18:00 - 21:00"
              />
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-contact">
                Contact Info
              </label>
              <input
                id="club-contact"
                className={styles.input}
                value={form.contactInfo}
                onChange={setField("contactInfo")}
                placeholder="contact@saigonshuttlers.com"
              />
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-rules">
                Club Rules
              </label>
              <textarea
                id="club-rules"
                className={`${styles.input} ${styles.textareaSmall}`}
                rows={3}
                value={form.clubRules}
                onChange={setField("clubRules")}
                placeholder="Any rules or guidelines for members..."
              />
            </div>

            <div className={styles.field}>
              <label className={styles.label} htmlFor="club-image-url">
                Club Image URL
              </label>

              <div className={styles.imageRow}>
                <input
                  id="club-image-url"
                  className={styles.input}
                  value={form.imageUrl}
                  onChange={setField("imageUrl")}
                  placeholder="https://images.unsplash.com/..."
                />

                <button
                  type="button"
                  className={styles.uploadButton}
                  onClick={handleUploadClick}
                  disabled={uploading}
                >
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

            {submitError ? <div className={styles.submitError}>{submitError}</div> : null}

            <div className={styles.actions}>
              <button type="submit" className={styles.primaryButton} disabled={saving || uploading}>
                {saving ? "Saving..." : submitText}
              </button>

              <button
                type="button"
                className={styles.secondaryButton}
                onClick={() => navigate(-1)}
                disabled={saving || uploading}
              >
                Cancel
              </button>
            </div>
          </form>
        ) : null}
      </main>

      <CourtFooter />
    </div>
  );
}
