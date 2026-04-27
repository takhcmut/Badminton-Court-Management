import { useEffect, useMemo, useState, useRef } from "react";
import { useNavigate } from "react-router-dom";
import styles from "./CourtUpsertLayout.module.css";
import { CourtHeader } from "./CourtHeader";
import { CourtFooter } from "./CourtFooter";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import { ProvinceSelect } from "../../../shared/components/ProvinceSelect";
import { DistrictSelect } from "../../../shared/components/DistrictSelect";
import { WardSelect } from "../../../shared/components/WardSelect";
import { useAdministrativeDivisions } from "../../../shared/hooks/useAdministrativeDivisions";

const DEFAULT_AMENITIES = [
  "Air Conditioned",
  "Parking",
  "Shower",
  "Locker Room",
  "Pro Shop",
  "Coaching",
  "Cafeteria",
  "Equipment Rental",
  "WiFi",
];

const COURT_STATUS_OPTIONS = [
  { value: "ACTIVE", label: "Active" },
  { value: "INACTIVE", label: "Inactive" },
  { value: "MAINTENANCE", label: "Maintenance" },
];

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

function amenitiesMapToSelectedList(map) {
  if (!map || typeof map !== "object") return [];
  return Object.entries(map)
    .filter(([, v]) => v === true || v === "true" || v === 1)
    .map(([k]) => String(k));
}

function selectedListToAmenitiesMap(list) {
  const out = {};
  for (const label of list || []) {
    const k = String(label ?? "").trim();
    if (k) out[k] = true;
  }
  return out;
}

function toNumberMoney(v) {
  const s = String(v ?? "").replace(/[^\d]/g, "");
  return s ? Number(s) : null;
}

function isPersistedPhotoUrl(value) {
  if (typeof value !== "string") return false;
  const s = value.trim();
  if (!s) return false;
  if (s.startsWith("blob:")) return false;
  if (s.startsWith("data:")) return false;
  return s.startsWith("http://") || s.startsWith("https://") || s.startsWith("/");
}

function isTimeHHmm(s) {
  return typeof s === "string" && /^\d{2}:\d{2}$/.test(s);
}

function timeToMinutes(hhmm) {
  if (!isTimeHHmm(hhmm)) return null;
  const [h, m] = hhmm.split(":").map((x) => Number(x));
  if (Number.isNaN(h) || Number.isNaN(m)) return null;
  return h * 60 + m;
}

function splitWardDistrict(value) {
  const raw = String(value || "").trim();
  const match = raw.match(/^(.*?)\s*\((.*?)\)\s*$/);
  if (!match) {
    return { ward: raw, district: "" };
  }
  return {
    ward: match[1].trim(),
    district: match[2].trim(),
  };
}

export default function CourtUpsertLayout({
  title = "Edit Court",
  subtitle = "Update court information and settings",
  submitText = "Update Court",
  initialValues = null,
  onSubmit,
  uploadImage,
  allowStatusEdit = false,
}) {
  const navigate = useNavigate();

  const initialSelected = useMemo(() => {
    return uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
  }, [initialValues?.amenities]);

  const initialAmenities = useMemo(() => {
    return uniqKeepOrder([...DEFAULT_AMENITIES, ...initialSelected]);
  }, [initialSelected]);

  const {
    provinces,
    loading: vnLoading,
    error: vnError,
    getWardByCode,
    getDistrictsByProvinceCode,
    getWardsByProvinceAndDistrict,
    findProvinceCodeByName,
    findDistrictCodeByName,
    findWardCodeByName,
    resolveProvinceName,
    resolveDistrictName,
    resolveWardName,
  } = useAdministrativeDivisions();

  const [form, setForm] = useState(() => ({
    courtName: initialValues?.name ?? "",
    provinceCode: initialValues?.provinceCode ?? "",
    districtCode: initialValues?.districtCode ?? "",
    wardCode: initialValues?.wardCode ?? "",
    addressLine: initialValues?.addressLine ?? "",
    basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "0",
    openTime: initialValues?.openTime ?? "06:00",
    closeTime: initialValues?.closeTime ?? "22:00",
    status: initialValues?.status ?? "ACTIVE",
  }));

  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitLockRef = useRef(false);

  // Old images fetched from backend
  const [existingPhotoUrls, setExistingPhotoUrls] = useState(() => {
    const fromPhotos = Array.isArray(initialValues?.photos) ? initialValues.photos : [];
    const legacy =
      initialValues?.imageUrl || initialValues?.image || initialValues?.coverPhotoUrl || "";
    return uniqKeepOrder([...fromPhotos, ...(legacy ? [legacy] : [])]).filter(isPersistedPhotoUrl);
  });

  // New images user just selected
  const [newPhotos, setNewPhotos] = useState([]);
  // [{ file, previewUrl }]

  const [uploading, setUploading] = useState(false);

  const photoPreviewUrls = useMemo(() => {
    return [
      ...existingPhotoUrls,
      ...newPhotos.map((item) => item.previewUrl).filter(Boolean),
    ];
  }, [existingPhotoUrls, newPhotos]);

  const [amenities, setAmenities] = useState(() => initialAmenities);
  const [selectedAmenities, setSelectedAmenities] = useState(() => initialSelected);
  const [customAmenity, setCustomAmenity] = useState("");
  const [fieldErr, setFieldErr] = useState({});

  useEffect(() => {
    setForm((prev) => ({
      ...prev,
      courtName: initialValues?.name ?? "",
      addressLine: initialValues?.addressLine ?? "",
      provinceCode: initialValues?.provinceCode ?? "",
      districtCode: initialValues?.districtCode ?? "",
      wardCode: initialValues?.wardCode ?? "",
      basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "0",
      openTime: initialValues?.openTime ?? prev.openTime ?? "06:00",
      closeTime: initialValues?.closeTime ?? prev.closeTime ?? "22:00",
      status: initialValues?.status ?? "ACTIVE",
    }));

    const selected = uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
    setSelectedAmenities(selected);
    setAmenities(uniqKeepOrder([...DEFAULT_AMENITIES, ...selected]));

    setNewPhotos((prev) => {
      prev.forEach((item) => {
        try {
          if (item?.previewUrl?.startsWith("blob:")) {
            URL.revokeObjectURL(item.previewUrl);
          }
        } catch {
          // Ignore cleanup failures for already-revoked blob URLs.
        }
      });
      return [];
    });

    const fromPhotos = Array.isArray(initialValues?.photos) ? initialValues.photos : [];
    const legacy =
      initialValues?.imageUrl || initialValues?.image || initialValues?.coverPhotoUrl || "";

    setExistingPhotoUrls(
      uniqKeepOrder([...fromPhotos, ...(legacy ? [legacy] : [])]).filter(isPersistedPhotoUrl)
    );
  }, [initialValues]);

  useEffect(() => {
    if (!initialValues) return;
    if (!provinces.length) return;

    const wardParts = splitWardDistrict(initialValues?.ward);
    const initialWardName = wardParts.ward || initialValues?.ward;
    const initialDistrictName = initialValues?.district || wardParts.district;
    const provinceCode = initialValues?.provinceCode || findProvinceCodeByName(initialValues?.city);
    const resolvedDistrictCode =
      initialValues?.districtCode ||
      findDistrictCodeByName(provinceCode, initialDistrictName);
    const wardCode = initialValues?.wardCode || (
      resolvedDistrictCode
        ? findWardCodeByName(provinceCode, resolvedDistrictCode, initialWardName)
        : findWardCodeByName(provinceCode, initialWardName, initialDistrictName)
    );
    const matchedWard = wardCode ? getWardByCode(provinceCode, wardCode) : null;
    const districtCode = resolvedDistrictCode || matchedWard?.districtCode || "";

    setForm((prev) => ({
      ...prev,
      provinceCode,
      districtCode,
      wardCode,
    }));
  }, [
    initialValues,
    provinces,
    findProvinceCodeByName,
    findDistrictCodeByName,
    findWardCodeByName,
    getWardByCode,
  ]);

  useEffect(() => {
    if (!provinces.length) {
      return;
    }

    if (!form.provinceCode) {
      if (form.districtCode || form.wardCode) {
        setForm((prev) => ({
          ...prev,
          districtCode: "",
          wardCode: "",
        }));
      }
      return;
    }

    const districts = getDistrictsByProvinceCode(form.provinceCode);
    if (form.districtCode && !districts.some((district) => district.code === String(form.districtCode))) {
      setForm((prev) => ({
        ...prev,
        districtCode: "",
        wardCode: "",
      }));
      return;
    }

    const wards = getWardsByProvinceAndDistrict(form.provinceCode, form.districtCode);
    if (form.wardCode && !wards.some((ward) => ward.code === String(form.wardCode))) {
      setForm((prev) => ({
        ...prev,
        wardCode: "",
      }));
    }
  }, [
    provinces.length,
    form.provinceCode,
    form.districtCode,
    form.wardCode,
    getDistrictsByProvinceCode,
    getWardsByProvinceAndDistrict,
  ]);

  useEffect(() => {
    return () => {
      newPhotos.forEach((item) => {
        try {
          if (item?.previewUrl?.startsWith("blob:")) {
            URL.revokeObjectURL(item.previewUrl);
          }
        } catch {
          // Ignore cleanup failures for already-revoked blob URLs.
        }
      });
    };
  }, [newPhotos]);

  const setField = (key) => (e) => {
    const value = e.target.value;
    setForm((prev) => {
      if (key === "provinceCode") {
        return { ...prev, provinceCode: value, districtCode: "", wardCode: "" };
      }
      if (key === "districtCode") {
        return { ...prev, districtCode: value, wardCode: "" };
      }
      if (key === "wardCode") {
        return { ...prev, wardCode: value };
      }
      return { ...prev, [key]: value };
    });

    setFieldErr((prev) => {
      if (key === "provinceCode") {
        return { ...prev, provinceCode: "", districtCode: "", wardCode: "" };
      }
      if (key === "districtCode") {
        return { ...prev, districtCode: "", wardCode: "" };
      }
      if (key === "wardCode") {
        return { ...prev, wardCode: "" };
      }
      if (!prev[key]) return prev;
      return { ...prev, [key]: "" };
    });
  };

  const districtOptions = useMemo(
    () => getDistrictsByProvinceCode(form.provinceCode),
    [form.provinceCode, getDistrictsByProvinceCode]
  );

  const wardOptions = useMemo(
    () => getWardsByProvinceAndDistrict(form.provinceCode, form.districtCode),
    [form.provinceCode, form.districtCode, getWardsByProvinceAndDistrict]
  );

  const isSelected = (label) => selectedAmenities.includes(label);

  const toggleAmenity = (label) => {
    setSelectedAmenities((prev) => {
      if (prev.includes(label)) return prev.filter((x) => x !== label);
      return [...prev, label];
    });
  };

  const addCustomAmenity = () => {
    const val = (customAmenity || "").trim();
    if (!val) return;

    setAmenities((prev) => (prev.includes(val) ? prev : [...prev, val]));
    setSelectedAmenities((prev) => (prev.includes(val) ? prev : [...prev, val]));
    setCustomAmenity("");
  };

  const onPickPhotos = (fileList) => {
    const files = Array.from(fileList || []).filter(Boolean);
    const onlyImages = files.filter((f) => f.type?.startsWith("image/"));

    if (onlyImages.length !== files.length) {
      alert("Some selected files are not images. Please choose only image files (jpg/png/webp).");
    }

    const currentCount = existingPhotoUrls.length + newPhotos.length;
    const remain = Math.max(0, 50 - currentCount);
    const picked = onlyImages.slice(0, remain);

    if (!picked.length) return;

    const items = picked.map((file) => ({
      file,
      previewUrl: URL.createObjectURL(file),
    }));

    setNewPhotos((prev) => [...prev, ...items]);

    if (fieldErr.photos) {
      setFieldErr((prev) => ({ ...prev, photos: "" }));
    }
  };

  const removePhotoAt = (idx) => {
    if (idx < existingPhotoUrls.length) {
      setExistingPhotoUrls((prev) => prev.filter((_, i) => i !== idx));
      return;
    }

    const newIdx = idx - existingPhotoUrls.length;

    setNewPhotos((prev) => {
      const target = prev[newIdx];
      if (target?.previewUrl?.startsWith("blob:")) {
        try {
          URL.revokeObjectURL(target.previewUrl);
        } catch {
          // Ignore cleanup failures for already-revoked blob URLs.
        }
      }
      return prev.filter((_, i) => i !== newIdx);
    });
  };

  const validate = () => {
    const e = {};

    if (!String(form.courtName || "").trim()) e.courtName = "Please enter a court name.";
    if (!String(form.provinceCode || "").trim()) e.provinceCode = "Please select a province.";
    if (!String(form.districtCode || "").trim()) e.districtCode = "Please select a district.";
    if (!String(form.wardCode || "").trim()) e.wardCode = "Please select a ward.";
    if (!String(form.addressLine || "").trim()) e.addressLine = "Please enter an address.";

    const money = toNumberMoney(form.basePrice);
    if (money == null || money < 0) e.basePrice = "Base price must be a number ≥ 0.";

    const ot = String(form.openTime || "").trim();
    const ct = String(form.closeTime || "").trim();

    if (!ot) e.openTime = "Please choose an opening time.";
    else if (!isTimeHHmm(ot)) e.openTime = "Opening time must be in HH:mm format.";

    if (!ct) e.closeTime = "Please choose a closing time.";
    else if (!isTimeHHmm(ct)) e.closeTime = "Closing time must be in HH:mm format.";

    const om = timeToMinutes(ot);
    const cm = timeToMinutes(ct);
    if (om != null && cm != null && om >= cm) {
      e.closeTime = "Closing time must be later than opening time.";
    }

    const totalPhotos = photoPreviewUrls.length;
    if (totalPhotos <= 0) e.photos = "Please upload at least 1 photo.";
    if (totalPhotos > 50) e.photos = "You can upload up to 50 photos.";

    return e;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (submitLockRef.current) return;
    submitLockRef.current = true;
    setIsSubmitting(true);

    try {
      const errors = validate();
      setFieldErr(errors);
      if (Object.keys(errors).length) return;

      const provinceName = resolveProvinceName(form.provinceCode);
      const districtName = resolveDistrictName(form.provinceCode, form.districtCode);
      const wardName = resolveWardName(form.provinceCode, form.districtCode, form.wardCode);

      let uploadedUrls = [];

      if (newPhotos.length) {
        if (!uploadImage) {
          alert("uploadImage(file) is not provided, so photos cannot be uploaded.");
          return;
        }

        try {
          setUploading(true);

          for (const item of newPhotos) {
            const url = await uploadImage(item.file);
            if (url) uploadedUrls.push(String(url).trim());
          }
        } catch {
          alert("Photo upload failed. Please try again.");
          return;
        } finally {
          setUploading(false);
        }
      }

      uploadedUrls = uploadedUrls.filter(isPersistedPhotoUrl);
      const existingUrls = existingPhotoUrls.filter(isPersistedPhotoUrl);
      const photos = uniqKeepOrder([...existingUrls, ...uploadedUrls]).slice(0, 50);

      const backendPayload = {
        ownerUserId: initialValues?.ownerUserId ?? getCurrentUserId(),
        name: String(form.courtName || "").trim(),
        addressLine: String(form.addressLine || "").trim(),
        ward: wardName,
        wardCode: form.wardCode,
        city: provinceName,
        provinceCode: form.provinceCode,
        district: districtName,
        districtCode: form.districtCode,
        latitude: initialValues?.latitude ?? null,
        longitude: initialValues?.longitude ?? null,
        hourlyRate: toNumberMoney(form.basePrice) ?? 0,
        openTime: String(form.openTime || "06:00"),
        closeTime: String(form.closeTime || "22:00"),
        amenities: selectedListToAmenitiesMap(selectedAmenities),
        isPublic: initialValues?.isPublic ?? true,
        status: allowStatusEdit ? String(form.status || "ACTIVE") : initialValues?.status ?? "ACTIVE",

        // new field
        photos,

        // old field for compatibility with old list/detail
        coverPhotoUrl: photos[0] || "",
        imageUrl: photos[0] || "",
      };

      const result = await onSubmit?.(backendPayload);

      if (result && result.success === false) {
        alert(result.message || "Something went wrong.");
        return;
      }

      navigate(-1);
    } catch {
      alert("Something went wrong.");
    } finally {
      submitLockRef.current = false;
      setIsSubmitting(false);
    }
  };

  return (
    <div className={styles.wrapper}>
      <CourtHeader />

      <main className={styles.page}>
        <button type="button" className={styles.back} onClick={() => navigate(-1)}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path
              d="M15 18l-6-6 6-6"
              stroke="#667085"
              strokeWidth="2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
          Back to Courts
        </button>

        <h1 className={styles.h1}>{title}</h1>
        <p className={styles.subtitle}>{subtitle}</p>

        <form
          onSubmit={handleSubmit}
          onKeyDown={(e) => {
            if (isSubmitting && e.key === "Enter") e.preventDefault();
          }}
        >
          <section className={styles.card}>
            <div className={styles.cardTitle}>Basic Information</div>

            <div className={styles.stack}>
              <div className={styles.field}>
                <label className={styles.label} htmlFor="courtName">
                  Court Name <span className={styles.req}>*</span>
                </label>
                <input
                  id="courtName"
                  className={styles.control}
                  placeholder="e.g., Star Badminton Center"
                  value={form.courtName}
                  onChange={setField("courtName")}
                />
                {!!fieldErr.courtName && <div className={styles.fieldErr}>{fieldErr.courtName}</div>}
              </div>

              <div className={styles.grid2}>
                <ProvinceSelect
                  id="province"
                  required
                  value={form.provinceCode}
                  onChange={setField("provinceCode")}
                  options={provinces}
                  loading={vnLoading}
                  error={fieldErr.provinceCode || vnError}
                  classNames={{
                    field: styles.field,
                    label: styles.label,
                    control: styles.control,
                    error: styles.fieldErr,
                    required: styles.req,
                  }}
                />

                <DistrictSelect
                  id="district"
                  required
                  value={form.districtCode}
                  onChange={setField("districtCode")}
                  options={districtOptions}
                  loading={vnLoading}
                  disabled={!form.provinceCode}
                  error={fieldErr.districtCode || vnError}
                  classNames={{
                    field: styles.field,
                    label: styles.label,
                    control: styles.control,
                    error: styles.fieldErr,
                    required: styles.req,
                  }}
                />
              </div>

              <WardSelect
                id="ward"
                required
                value={form.wardCode}
                onChange={setField("wardCode")}
                options={wardOptions}
                loading={vnLoading}
                disabled={!form.districtCode}
                disabledLabel={form.provinceCode ? "Select a district first" : "Select a province first"}
                error={fieldErr.wardCode || vnError}
                classNames={{
                  field: styles.field,
                  label: styles.label,
                  control: styles.control,
                  error: styles.fieldErr,
                  required: styles.req,
                }}
              />

              <div className={styles.field}>
                <label className={styles.label} htmlFor="addressLine">
                  Address <span className={styles.req}>*</span>
                </label>
                <input
                  id="addressLine"
                  className={styles.control}
                  placeholder="e.g., 123 Nguyen Hue Street"
                  value={form.addressLine}
                  onChange={setField("addressLine")}
                />
                {!!fieldErr.addressLine && <div className={styles.fieldErr}>{fieldErr.addressLine}</div>}
              </div>

              {allowStatusEdit ? (
                <div className={styles.field}>
                  <label className={styles.label} htmlFor="courtStatus">
                    Court Status
                  </label>
                  <select
                    id="courtStatus"
                    className={styles.control}
                    value={form.status}
                    onChange={setField("status")}
                  >
                    {COURT_STATUS_OPTIONS.map((option) => (
                      <option key={option.value} value={option.value}>
                        {option.label}
                      </option>
                    ))}
                  </select>
                  <div className={styles.helper}>
                    Availability and booking visibility follow the selected court status.
                  </div>
                </div>
              ) : null}

              <div className={styles.field}>
                <label className={styles.label} htmlFor="photoInput">
                  Photos <span className={styles.req}>*</span>
                </label>

                <input
                  id="photoInput"
                  className={styles.hiddenFile}
                  type="file"
                  accept="image/*"
                  multiple
                  onChange={(ev) => {
                    onPickPhotos(ev.target.files);
                    ev.target.value = "";
                  }}
                />

                <label
                  className={styles.dropzone}
                  htmlFor="photoInput"
                  tabIndex={0}
                  role="button"
                  onKeyDown={(e) => {
                    if (e.key === "Enter" || e.key === " ") {
                      e.preventDefault();
                      document.getElementById("photoInput")?.click();
                    }
                  }}
                  aria-label="Upload photos"
                >
                  <div className={styles.dropInner} aria-hidden="true">
                    <svg
                      xmlns="http://www.w3.org/2000/svg"
                      width="24"
                      height="24"
                      viewBox="0 0 24 24"
                      fill="none"
                      stroke="currentColor"
                      strokeWidth="2"
                      strokeLinecap="round"
                      strokeLinejoin="round"
                      className="lucide lucide-upload"
                    >
                      <path d="M12 3v12" />
                      <path d="m17 8-5-5-5 5" />
                      <path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4" />
                    </svg>
                    <div>Click to add photos</div>
                  </div>
                </label>

                {!!fieldErr.photos && <div className={styles.fieldErr}>{fieldErr.photos}</div>}

                {!!photoPreviewUrls.length && (
                  <div className={styles.photoGrid}>
                    {photoPreviewUrls.map((url, idx) => (
                      <div key={`${url}-${idx}`} className={styles.photoItem}>
                        <img className={styles.photoImg} src={url} alt={`Court photo ${idx + 1}`} />
                        <button
                          type="button"
                          className={styles.photoRemove}
                          onClick={() => removePhotoAt(idx)}
                          aria-label="Remove photo"
                        >
                          ×
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          </section>

          <section className={styles.card}>
            <div className={styles.cardTitle}>Pricing &amp; Operating Hours</div>

            <div className={styles.stack}>
              <div className={styles.field}>
                <label className={styles.label} htmlFor="basePrice">
                  Base Price per Hour (VND) <span className={styles.req}>*</span>
                </label>
                <input
                  id="basePrice"
                  className={styles.control}
                  inputMode="numeric"
                  value={form.basePrice}
                  onChange={setField("basePrice")}
                />
                {!!fieldErr.basePrice && <div className={styles.fieldErr}>{fieldErr.basePrice}</div>}
              </div>

              <div className={styles.grid2}>
                <div className={styles.field}>
                  <label className={styles.label} htmlFor="openTime">
                    Opening Time <span className={styles.req}>*</span>
                  </label>
                  <input
                    id="openTime"
                    type="time"
                    className={styles.control}
                    value={form.openTime}
                    onChange={setField("openTime")}
                  />
                  {!!fieldErr.openTime && <div className={styles.fieldErr}>{fieldErr.openTime}</div>}
                </div>

                <div className={styles.field}>
                  <label className={styles.label} htmlFor="closeTime">
                    Closing Time <span className={styles.req}>*</span>
                  </label>
                  <input
                    id="closeTime"
                    type="time"
                    className={styles.control}
                    value={form.closeTime}
                    onChange={setField("closeTime")}
                  />
                  {!!fieldErr.closeTime && <div className={styles.fieldErr}>{fieldErr.closeTime}</div>}
                </div>
              </div>
            </div>
          </section>

          <section className={styles.card}>
            <div className={styles.cardTitle}>Amenities &amp; Features</div>

            <div className={styles.stack}>
              <div className={styles.field}>
                <label className={styles.label}>Select Amenities</label>

                <div className={styles.chips}>
                  {amenities.map((label) => (
                    <button
                      key={label}
                      type="button"
                      className={`${styles.chip} ${isSelected(label) ? styles.chipSelected : ""}`}
                      aria-pressed={isSelected(label)}
                      onClick={() => toggleAmenity(label)}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              <div className={styles.field}>
                <label className={styles.label} htmlFor="customAmenity">
                  Add a Custom Amenity
                </label>

                <div className={styles.addAmenity}>
                  <input
                    id="customAmenity"
                    className={styles.control}
                    placeholder="Enter a custom amenity"
                    value={customAmenity}
                    onChange={(e) => setCustomAmenity(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") {
                        e.preventDefault();
                        addCustomAmenity();
                      }
                    }}
                  />

                  <button
                    className={styles.btnPlus}
                    type="button"
                    aria-label="Add amenity"
                    onClick={addCustomAmenity}
                  >
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                      <path d="M12 5v14M5 12h14" stroke="white" strokeWidth="2" strokeLinecap="round" />
                    </svg>
                  </button>
                </div>
              </div>

              <div className={styles.actions}>
                <button className={styles.btnPrimary} type="submit" disabled={isSubmitting}>
                  {uploading ? "Uploading..." : isSubmitting ? "Saving..." : submitText}
                </button>

                <button
                  className={styles.btnSecondary}
                  type="button"
                  onClick={() => navigate(-1)}
                  disabled={isSubmitting}
                >
                  Cancel
                </button>
              </div>
            </div>
          </section>
        </form>
      </main>

      <CourtFooter />
    </div>
  );
}
