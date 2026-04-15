import { useEffect, useMemo, useState } from "react";
import { AlertCircle, ChevronDown, ImagePlus, LoaderCircle, Upload } from "lucide-react";
import { useLocation, useNavigate, useSearchParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getCourts } from "../../court/api/publicCourtApi";
import { uploadCourtImage } from "../../court/api/courtUploadApi";
import { ISSUE_TYPE_OPTIONS, SEVERITY_OPTIONS } from "../constants";
import { createCourtIssueReport } from "../api/courtIssueReportApi";
import {
  resolveReportCourtIssueReturnTo,
} from "../utils/reportCourtIssueRouting";
import styles from "./ReportCourtIssuePage.module.css";

const MAX_FILE_SIZE = 10 * 1024 * 1024;
const ALLOWED_TYPES = ["image/png", "image/jpeg", "image/jpg", "image/webp"];

function validateFiles(files) {
  const selected = Array.from(files || []);
  if (selected.length > 5) {
    return { files: [], error: "You can upload up to 5 photos." };
  }

  for (const file of selected) {
    if (!ALLOWED_TYPES.includes(file.type)) {
      return { files: [], error: "Only PNG, JPG, and WEBP files are supported." };
    }
    if (file.size > MAX_FILE_SIZE) {
      return { files: [], error: "Each photo must be 10MB or smaller." };
    }
  }

  return { files: selected, error: "" };
}

export function ReportCourtIssuePage() {
  const location = useLocation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const presetCourtId = searchParams.get("courtId") || location.state?.courtId || "";
  const returnTo = useMemo(() => {
    return resolveReportCourtIssueReturnTo({
      returnTo: location.state?.returnTo,
      courtId: presetCourtId,
    });
  }, [location.state, presetCourtId]);
  const [courts, setCourts] = useState([]);
  const [loadingCourts, setLoadingCourts] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [photos, setPhotos] = useState([]);
  const [photoError, setPhotoError] = useState("");
  const [form, setForm] = useState({
    courtId: presetCourtId,
    issueType: "",
    severity: "MEDIUM",
    description: "",
  });

  useEffect(() => {
    let cancelled = false;

    async function loadCourts() {
      setLoadingCourts(true);
      const result = await getCourts({ status: "ACTIVE", page: 0, size: 100 });
      if (cancelled) return;

      const items = Array.isArray(result?.data?.items) ? result.data.items : [];
      setCourts(items);

      if (presetCourtId && items.some((court) => court.id === presetCourtId)) {
        setForm((current) => ({ ...current, courtId: presetCourtId }));
      } else if (!presetCourtId && items.length > 0) {
        setForm((current) => ({ ...current, courtId: current.courtId || items[0].id }));
      }

      setLoadingCourts(false);
    }

    loadCourts();
    return () => {
      cancelled = true;
    };
  }, [presetCourtId]);

  const selectedCourt = useMemo(() => {
    return courts.find((court) => court.id === form.courtId) || null;
  }, [courts, form.courtId]);

  const updateField = (key, value) => {
    setForm((current) => ({ ...current, [key]: value }));
    setFieldErrors((current) => ({ ...current, [key]: "" }));
    setFormError("");
  };

  const handlePhotoChange = (event) => {
    const result = validateFiles(event.target.files);
    setPhotos(result.files);
    setPhotoError(result.error);
  };

  const validateForm = () => {
    const nextErrors = {};

    if (!form.courtId) nextErrors.courtId = "Court is required.";
    if (!form.issueType.trim()) nextErrors.issueType = "Issue type is required.";
    if (!form.severity) nextErrors.severity = "Please choose a severity level.";
    if (!form.description.trim()) nextErrors.description = "Description is required.";

    setFieldErrors(nextErrors);
    return Object.keys(nextErrors).length === 0;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (!validateForm()) {
      return;
    }

    if (photoError) {
      setFormError(photoError);
      return;
    }

    setSubmitting(true);
    setFormError("");

    try {
      const uploadedPhotoUrls = [];

      for (const file of photos) {
        const uploadResult = await uploadCourtImage(file);
        if (!uploadResult?.success || !uploadResult?.data?.url) {
          throw new Error(uploadResult?.message || "Photo upload failed.");
        }

        uploadedPhotoUrls.push(uploadResult.data.url);
      }

      const result = await createCourtIssueReport({
        courtId: form.courtId,
        issueType: form.issueType.trim(),
        severity: form.severity,
        description: form.description.trim(),
        photoUrls: uploadedPhotoUrls,
      });

      if (!result?.success) {
        throw new Error(result?.message || "Unable to submit the report.");
      }

      navigate("/report-court-issue/success", {
        replace: true,
        state: {
          courtId: form.courtId,
          courtName: selectedCourt?.name || "",
          returnTo,
        },
      });
    } catch (error) {
      setFormError(error?.message || "Unable to submit the report.");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className={styles.page}>
      <CourtHeader navSection="courts" />

      <main className={styles.content}>
        <div className={styles.header}>
          <h1 className={styles.title}>Report Court Issue</h1>
          <p className={styles.subtitle}>
            Help us maintain quality by reporting issues with court facilities or equipment.
          </p>
        </div>

        <form className={styles.card} onSubmit={handleSubmit}>
          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="courtId">
              Court <span className={styles.required}>*</span>
            </label>
            <div className={styles.selectWrap}>
              <select
                id="courtId"
                className={styles.input}
                value={form.courtId}
                onChange={(event) => updateField("courtId", event.target.value)}
                disabled={loadingCourts || submitting}
              >
                <option value="">{loadingCourts ? "Loading courts..." : "Select a court"}</option>
                {courts.map((court) => (
                  <option key={court.id} value={court.id}>
                    {court.name}
                  </option>
                ))}
              </select>
              <ChevronDown className={styles.selectIcon} />
            </div>
            {fieldErrors.courtId ? <p className={styles.errorText}>{fieldErrors.courtId}</p> : null}
          </div>

          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="issueType">
              Issue Type <span className={styles.required}>*</span>
            </label>
            <div className={styles.selectWrap}>
              <select
                id="issueType"
                className={styles.input}
                value={form.issueType}
                onChange={(event) => updateField("issueType", event.target.value)}
                disabled={submitting}
              >
                <option value="">Select issue type</option>
                {ISSUE_TYPE_OPTIONS.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>
              <ChevronDown className={styles.selectIcon} />
            </div>
            {fieldErrors.issueType ? <p className={styles.errorText}>{fieldErrors.issueType}</p> : null}
          </div>

          <div className={styles.fieldGroup}>
            <label className={styles.label}>
              Severity <span className={styles.required}>*</span>
            </label>
            <div className={styles.severityGrid}>
              {SEVERITY_OPTIONS.map((option) => (
                <button
                  key={option.value}
                  type="button"
                  className={`${styles.severityCard} ${
                    form.severity === option.value ? styles.severityCardActive : ""
                  }`}
                  onClick={() => updateField("severity", option.value)}
                  disabled={submitting}
                >
                  <span className={styles.severityLabel}>{option.label}</span>
                  <span className={styles.severityHint}>{option.hint}</span>
                </button>
              ))}
            </div>
            {fieldErrors.severity ? <p className={styles.errorText}>{fieldErrors.severity}</p> : null}
          </div>

          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="description">
              Description <span className={styles.required}>*</span>
            </label>
            <textarea
              id="description"
              className={`${styles.input} ${styles.textarea}`}
              placeholder="Please describe the issue in detail..."
              value={form.description}
              onChange={(event) => updateField("description", event.target.value)}
              disabled={submitting}
              rows={6}
            />
            {fieldErrors.description ? <p className={styles.errorText}>{fieldErrors.description}</p> : null}
          </div>

          <div className={styles.fieldGroup}>
            <label className={styles.label} htmlFor="photos">
              Photos <span className={styles.optional}>(Optional)</span>
            </label>
            <label className={styles.uploadZone} htmlFor="photos">
              <input
                id="photos"
                type="file"
                accept=".png,.jpg,.jpeg,.webp"
                multiple
                onChange={handlePhotoChange}
                className={styles.fileInput}
                disabled={submitting}
              />
              <div className={styles.uploadIconWrap}>
                {submitting ? <LoaderCircle className={styles.spin} /> : <Upload className={styles.uploadIcon} />}
              </div>
              <div className={styles.uploadTitle}>Click to upload photos</div>
              <div className={styles.uploadHint}>PNG, JPG, WEBP up to 10MB</div>
            </label>

            {photos.length > 0 ? (
              <div className={styles.photoList}>
                {photos.map((file) => (
                  <div key={`${file.name}-${file.size}`} className={styles.photoChip}>
                    <ImagePlus className={styles.photoChipIcon} />
                    <span>{file.name}</span>
                  </div>
                ))}
              </div>
            ) : null}

            {photoError ? <p className={styles.errorText}>{photoError}</p> : null}
          </div>

          {formError ? <div className={styles.formError}>{formError}</div> : null}

          <div className={styles.actions}>
            <button
              type="button"
              className={styles.secondaryButton}
              onClick={() => navigate(returnTo, { replace: true })}
              disabled={submitting}
            >
              Cancel
            </button>
            <button type="submit" className={styles.primaryButton} disabled={submitting || loadingCourts}>
              {submitting ? "Submitting..." : "Submit Report"}
            </button>
          </div>
        </form>

        <section className={styles.infoCard}>
          <div className={styles.infoHeader}>
            <AlertCircle className={styles.infoIcon} />
            <span>What happens next?</span>
          </div>
          <p className={styles.infoText}>
            The court owner will be notified of your report and will review it. They may contact you for
            more details or update you on the resolution status.
          </p>
        </section>
      </main>

      <CourtFooter />
    </div>
  );
}
