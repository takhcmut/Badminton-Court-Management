import { useEffect, useMemo, useState, useRef } from "react";
import { useNavigate } from "react-router-dom";
import styles from "./CourtUpsertLayout.module.css";
import { CourtHeader } from "./CourtHeader";
import { CourtFooter } from "./CourtFooter";
import { getCurrentUserId } from "../../auth/utils/authStorage";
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

const VN_API_V2 = "https://provinces.open-api.vn/api/v2"; // sau sáp nhập 07/2025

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

// backend Map<String,Object> -> string[]
function amenitiesMapToSelectedList(map) {
  if (!map || typeof map !== "object") return [];
  return Object.entries(map)
    .filter(([, v]) => v === true || v === "true" || v === 1)
    .map(([k]) => String(k));
}
// string[] -> backend Map<String,Object>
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

const normName = (s) =>
  String(s || "")
    .trim()
    .toLowerCase()
    .replace(/\s+/g, " ");

export default function CourtUpsertLayout({
  title = "Edit Court",
  subtitle = "Update court information and settings",
  submitText = "Update Court",
  initialValues = null, // { id, name, addressLine, ward, district, city, hourlyRate, amenities, photos }
  onSubmit, // async (backendPayload) => {success,...}
  uploadImage, // async (file) => url
}) {
  const navigate = useNavigate();
  // ====== amenities init ======
  const initialSelected = useMemo(() => {
    return uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
  }, [initialValues?.amenities]);

  const initialAmenities = useMemo(() => {
    return uniqKeepOrder([...DEFAULT_AMENITIES, ...initialSelected]);
  }, [initialSelected]);

  // ====== VN admin data (v2) ======
  const [vnLoading, setVnLoading] = useState(false);
  const [vnError, setVnError] = useState("");
  const [provinces, setProvinces] = useState([]); // [{code,name,wards:[{code,name,...}]}]
  const [wardsByProvince, setWardsByProvince] = useState([]);

  // ====== form ======
  const [form, setForm] = useState(() => ({
    courtName: initialValues?.name ?? "",
    provinceCode: "",
    wardCode: "",

    addressLine: initialValues?.addressLine ?? "",
    district: initialValues?.district ?? "",

    basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "0",
    // demo thôi
    openTime: initialValues?.openTime ?? "06:00",
    closeTime: initialValues?.closeTime ?? "22:00",
  }));
  const [isSubmitting, setIsSubmitting] = useState(false);
  const submitLockRef = useRef(false);

  // ====== photos ======
  const [photoFiles, setPhotoFiles] = useState([]); // File[]
  const [photoPreviewUrls, setPhotoPreviewUrls] = useState(() => {
    // ưu tiên initialValues.photos; fallback các field cũ nếu có
    const fromPhotos = Array.isArray(initialValues?.photos) ? initialValues.photos : [];
    const legacy =
      initialValues?.imageUrl || initialValues?.image || initialValues?.coverPhotoUrl || "";
    const merged = uniqKeepOrder([...fromPhotos, ...(legacy ? [legacy] : [])]);
    return merged; // string[]
  });
  const [uploading, setUploading] = useState(false);

  // ====== amenities ======
  const [amenities, setAmenities] = useState(() => initialAmenities);
  const [selectedAmenities, setSelectedAmenities] = useState(() => initialSelected);
  const [customAmenity, setCustomAmenity] = useState("");

  // ====== initialValues sync ======
  useEffect(() => {

    setForm((prev) => ({
      ...prev,
      courtName: initialValues?.name ?? "",
      addressLine: initialValues?.addressLine ?? "",
      district: initialValues?.district ?? "",
      basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "0",

      openTime: initialValues?.openTime ?? prev.openTime ?? "06:00",
      closeTime: initialValues?.closeTime ?? prev.closeTime ?? "22:00",
    }));

    const selected = uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
    setSelectedAmenities(selected);
    setAmenities(uniqKeepOrder([...DEFAULT_AMENITIES, ...selected]));

    // reset photos state
    setPhotoFiles([]);
    const fromPhotos = Array.isArray(initialValues?.photos) ? initialValues.photos : [];
    const legacy =
      initialValues?.imageUrl || initialValues?.image || initialValues?.coverPhotoUrl || "";
    const nextPreview = uniqKeepOrder([...fromPhotos, ...(legacy ? [legacy] : [])]);

    setPhotoPreviewUrls(nextPreview);
  }, [initialValues]);

  // Fetch provinces+wards (v2, depth=2)
  useEffect(() => {
    let mounted = true;
    (async () => {
      setVnLoading(true);
      setVnError("");
      try {
        const res = await fetch(`${VN_API_V2}/?depth=2`);
        if (!res.ok) throw new Error(`VN API error: ${res.status}`);
        const data = await res.json();

        const mapped = (Array.isArray(data) ? data : [])
          .map((p) => ({
            code: String(p.code ?? ""),
            name: String(p.name ?? ""),
            wards: Array.isArray(p.wards)
              ? p.wards.map((w) => ({
                  code: String(w.code ?? ""),
                  name: String(w.name ?? ""),
                  division_type: String(w.division_type ?? ""),
                  codename: String(w.codename ?? ""),
                  province_code: String(w.province_code ?? ""),
                }))
              : [],
          }))
          .filter((p) => p.code && p.name);


        if (!mounted) return;
        setProvinces(mapped);
      } catch (e) {
        if (!mounted) return;
        setVnError("Unable to load the Province/Ward list. Please try again.");
      } finally {
        if (mounted) setVnLoading(false);
      }
    })();
    return () => {
      mounted = false;
    };
  }, []);

  useEffect(() => {
    if (!initialValues) return;
    if (!provinces.length) return;

    const initCity = normName(initialValues?.city);
    const initWard = normName(initialValues?.ward);

    // đã set rồi thì thôi (tránh user đang đổi bị giật)
    if (form.provinceCode || form.wardCode) return;

    // tìm province theo name
    const p = provinces.find((x) => normName(x.name) === initCity);
    const provinceCode = p?.code || "";

    // tìm ward theo name trong province đó
    let wardCode = "";
    if (p && initWard) {
      const w = (p.wards || []).find((x) => normName(x.name) === initWard);
      wardCode = w?.code || "";
    }

    setForm((prev) => ({
      ...prev,
      provinceCode,
      wardCode,
    }));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [initialValues, provinces]);

  // when province changes => update ward list + reset ward
  useEffect(() => {
    const pc = String(form.provinceCode || "");

    if (!pc) {
      setWardsByProvince([]);
      return;
    }

    const found = provinces.find((p) => p.code === pc);
    const wards = found?.wards ?? [];

    setWardsByProvince(wards);

    const wc = String(form.wardCode || "");
    if (wc && !wards.some((w) => w.code === wc)) {
      setForm((prev) => ({ ...prev, wardCode: "" }));
    }
  }, [form.provinceCode, provinces]);

  const setField = (key) => (e) => {
    const value = e.target.value;
    setForm((prev) => ({ ...prev, [key]: value }));
  };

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

  const resolveProvinceName = (provinceCode) => {
    const p = provinces.find((x) => x.code === String(provinceCode));
    return p?.name || "";
  };

  const resolveWardName = (provinceCode, wardCode) => {
    const p = provinces.find((x) => x.code === String(provinceCode));
    const w = (p?.wards || []).find((x) => x.code === String(wardCode));
    return w?.name || "";
  };

  // ===== photos handlers =====
  const onPickPhotos = (fileList) => {
    const files = Array.from(fileList || []).filter(Boolean);
    const onlyImages = files.filter((f) => f.type?.startsWith("image/"));
    if (onlyImages.length !== files.length) {
      alert("Some selected files are not images. Please choose only image files (jpg/png/webp).");
    }

    // limit total 50 (previewUrls + newFiles)
    const remain = Math.max(0, 50 - photoPreviewUrls.length - photoFiles.length);
    const picked = onlyImages.slice(0, remain);

    if (!picked.length) return;

    setPhotoFiles((prev) => {
      const next = [...prev, ...picked];
      return next;
    });

    const newPreviews = picked.map((f) => URL.createObjectURL(f));
    setPhotoPreviewUrls((prev) => {
      const next = uniqKeepOrder([...prev, ...newPreviews]);
      return next;
    });
  };

  const removePhotoAt = (idx) => {
    setPhotoPreviewUrls((prev) => {
      const next = prev.slice();
      const removed = next.splice(idx, 1)[0];
      setPhotoFiles((files) => {
        const fileIdx = files.findIndex((f) => false);

        if (fileIdx >= 0) {
          const copy = files.slice();
          copy.splice(fileIdx, 1);
          return copy;
        }
        return files;
      });

      // revoke objectURL nếu là blob:
      if (typeof removed === "string" && removed.startsWith("blob:")) {
        try {
          URL.revokeObjectURL(removed);
        } catch (e) {
        }
      }

      return next;
    });
  };

  function isTimeHHmm(s) {
    return typeof s === "string" && /^\d{2}:\d{2}$/.test(s);
  }

  function timeToMinutes(hhmm) {
    if (!isTimeHHmm(hhmm)) return null;
    const [h, m] = hhmm.split(":").map((x) => Number(x));
    if (Number.isNaN(h) || Number.isNaN(m)) return null;
    return h * 60 + m;
  }

  const validate = () => {
    const e = {};

    if (!String(form.courtName || "").trim()) e.courtName = "Please enter a court name.";
    if (!String(form.provinceCode || "").trim()) e.provinceCode = "Please select a province.";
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
    const totalPhotos = Array.isArray(photoPreviewUrls) ? photoPreviewUrls.length : 0;
    if (totalPhotos <= 0) e.photos = "Please upload at least 1 photo.";
    if ((photoPreviewUrls?.length || 0) > 50) e.photos = "You can upload up to 50 photos.";

    return e;
  };

  const [fieldErr, setFieldErr] = useState({});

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
      const wardName = resolveWardName(form.provinceCode, form.wardCode);

      let uploadedUrls = [];
      if (photoFiles.length) {
        if (!uploadImage) {
          alert("uploadImage(file) is not provided, so photos cannot be uploaded.");
          return;
        }

        try {
          setUploading(true);

          for (const f of photoFiles) {

            const url = await uploadImage(f);
            if (url) uploadedUrls.push(String(url).trim());
          }
        } catch (err) {
          alert("Photo upload failed. Please try again.");
          return;
        } finally {
          setUploading(false);
        }
      }

      uploadedUrls = uploadedUrls.filter((u) => {
        const s = String(u || "").trim();
        if (!s) return false;
        if (s.startsWith("data:")) return false;
        if (s.startsWith("blob:")) return false;
        return s.startsWith("http://") || s.startsWith("https://");
      });

      const existingUrls = (photoPreviewUrls || []).filter((u) => {
        if (typeof u !== "string") return false;
        const s = u.trim();
        if (!s) return false;
        if (s.startsWith("blob:")) return false;
        if (s.startsWith("data:")) return false;
        return s.startsWith("http://") || s.startsWith("https://");
      });

      const photos = uniqKeepOrder([...existingUrls, ...uploadedUrls]).slice(0, 50);

      const backendPayload = {
        ownerUserId: getCurrentUserId(),
        name: String(form.courtName || "").trim(),
        addressLine: String(form.addressLine || "").trim(),
        ward: wardName,
        city: provinceName,
        district: String(form.district || "").trim(),
        latitude: initialValues?.latitude ?? null,
        longitude: initialValues?.longitude ?? null,
        hourlyRate: toNumberMoney(form.basePrice) ?? 0,
        openTime: String(form.openTime || "06:00"),
        closeTime: String(form.closeTime || "22:00"),
        amenities: selectedListToAmenitiesMap(selectedAmenities),
        isPublic: true,
        status: "ACTIVE",
        photos,
      };

      const result = await onSubmit?.(backendPayload);

      if (result && result.success === false) {
        alert(result.message || "Something went wrong.");
        return;
      }

      navigate(-1);
    } catch (err) {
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
          {/* Basic Information */}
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
                <div className={styles.field}>
                  <label className={styles.label} htmlFor="province">
                    Province <span className={styles.req}>*</span>
                  </label>

                  <select
                    id="province"
                    className={styles.control}
                    value={form.provinceCode}
                    onChange={setField("provinceCode")}
                    disabled={vnLoading}
                  >
                    <option value="">{vnLoading ? "Loading..." : "Select a province"}</option>
                    {provinces.map((p) => (
                      <option key={p.code} value={p.code}>
                        {p.name}
                      </option>
                    ))}
                  </select>

                  {!!vnError && <div className={styles.fieldErr}>{vnError}</div>}
                  {!!fieldErr.provinceCode && <div className={styles.fieldErr}>{fieldErr.provinceCode}</div>}
                </div>

                <div className={styles.field}>
                  <label className={styles.label} htmlFor="ward">
                    Ward <span className={styles.req}>*</span>
                  </label>

                  <select
                    id="ward"
                    className={styles.control}
                    value={form.wardCode}
                    onChange={setField("wardCode")}
                    disabled={!form.provinceCode || vnLoading}
                  >
                    <option value="">{!form.provinceCode ? "Select a province first" : "Select a ward"}</option>
                    {wardsByProvince.map((w) => (
                      <option key={w.code} value={w.code}>
                        {w.name}
                      </option>
                    ))}
                  </select>

                  {!!fieldErr.wardCode && <div className={styles.fieldErr}>{fieldErr.wardCode}</div>}
                </div>
              </div>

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

              <div className={styles.field}>
                <label className={styles.label} htmlFor="district">
                  District
                </label>
                <input
                  id="district"
                  className={styles.control}
                  placeholder="e.g., District 1"
                  value={form.district}
                  onChange={setField("district")}
                />
              </div>

              {/* Photo Upload */}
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
                  onChange={(ev) => onPickPhotos(ev.target.files)}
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

                {!!photoPreviewUrls?.length && (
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

          {/* Pricing & Hours */}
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

          {/* Amenities */}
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