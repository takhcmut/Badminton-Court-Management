import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import styles from "./CourtUpsertLayout.module.css";
import { CourtHeader } from "./CourtHeader";
import { CourtFooter } from "./CourtFooter";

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
  for (const item of list) {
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

function safeNum(v, fallback = 0) {
  const n = Number(v);
  return Number.isFinite(n) ? n : fallback;
}

function toNumberMoney(v) {
  const s = String(v ?? "").replace(/[^\d]/g, "");
  return s ? Number(s) : null;
}

export default function CourtUpsertLayout({
  title = "Edit Court",
  subtitle = "Update court information and settings",
  submitText = "Update Court",
  initialValues = null, // { id, name, addressLine, hourlyRate, amenities, ... } from backend
  onSubmit, // async (backendPayload) => {success,...}
  uploadImage,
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
  const [wardsByProvince, setWardsByProvince] = useState([]); // wards of selected province

  // ====== form ======
  const [form, setForm] = useState(() => ({
    courtName: initialValues?.name ?? "",
    provinceCode: initialValues?.provinceCode ?? "", // FE-managed
    wardCode: initialValues?.wardCode ?? "", // FE-managed

    addressLine: initialValues?.addressLine ?? "",
    description: initialValues?.description ?? "",

    basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "100000",
    openTime: initialValues?.openTime ?? "",
    closeTime: initialValues?.closeTime ?? "",

    imageUrl: initialValues?.imageUrl ?? initialValues?.image ?? "", // tuỳ BE field
  }));

  // ====== image (FE local preview + upload to get URL) ======
  const [imageFile, setImageFile] = useState(null);
  const [imagePreviewUrl, setImagePreviewUrl] = useState(() => form.imageUrl || "");
  const [uploading, setUploading] = useState(false);

  // ====== amenities ======
  const [amenities, setAmenities] = useState(() => initialAmenities);
  const [selectedAmenities, setSelectedAmenities] = useState(() => initialSelected);
  const [customAmenity, setCustomAmenity] = useState("");

  useEffect(() => {
    setForm((prev) => ({
      ...prev,
      courtName: initialValues?.name ?? "",
      addressLine: initialValues?.addressLine ?? "",
      description: initialValues?.description ?? "",
      basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "100000",
      openTime: initialValues?.openTime ?? "",
      closeTime: initialValues?.closeTime ?? "",
      imageUrl: initialValues?.imageUrl ?? initialValues?.image ?? "",
      provinceCode: initialValues?.provinceCode ?? "",
      wardCode: initialValues?.wardCode ?? "",
    }));

    const selected = uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
    setSelectedAmenities(selected);
    setAmenities(uniqKeepOrder([...DEFAULT_AMENITIES, ...selected]));

    setImageFile(null);
    setImagePreviewUrl(initialValues?.imageUrl ?? initialValues?.image ?? "");
  }, [initialValues]);

  useEffect(() => {
    document.title = `Court Booking - ${title}`;
  }, [title]);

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

        // data: [{ name, code, wards: [...] }, ...]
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

        // nếu initial có provinceCode -> set wards list theo province
        const pc = String(form.provinceCode || initialValues?.provinceCode || "");
        if (pc) {
          const found = mapped.find((x) => x.code === pc);
          setWardsByProvince(found?.wards ?? []);
        }
      } catch (e) {
        if (!mounted) return;
        console.error(e);
        setVnError("Không tải được danh sách Tỉnh/Phường. Vui lòng thử lại.");
      } finally {
        if (mounted) setVnLoading(false);
      }
    })();
    return () => {
      mounted = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // when province changes => update ward list + reset ward
  useEffect(() => {
    const pc = String(form.provinceCode || "");
    if (!pc) {
      setWardsByProvince([]);
      return;
    }
    const found = provinces.find((p) => p.code === pc);
    setWardsByProvince(found?.wards ?? []);

    // nếu ward hiện tại không thuộc province mới => reset
    const wc = String(form.wardCode || "");
    if (wc && !(found?.wards ?? []).some((w) => w.code === wc)) {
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

  const onPickImage = (file) => {
    if (!file) return;
    if (!file.type?.startsWith("image/")) {
      alert("Vui lòng chọn file ảnh (jpg/png/webp).");
      return;
    }
    setImageFile(file);

    const preview = URL.createObjectURL(file);
    setImagePreviewUrl(preview);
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

  const validate = () => {
    const e = {};
    if (!String(form.courtName || "").trim()) e.courtName = "Vui lòng nhập Court Name.";
    if (!String(form.provinceCode || "").trim()) e.provinceCode = "Vui lòng chọn Province.";
    if (!String(form.wardCode || "").trim()) e.wardCode = "Vui lòng chọn Ward.";
    if (!String(form.addressLine || "").trim()) e.addressLine = "Vui lòng nhập Address.";
    const money = toNumberMoney(form.basePrice);
    if (money == null || money <= 0) e.basePrice = "Base Price phải là số > 0.";
    return e;
  };

  const [fieldErr, setFieldErr] = useState({});

  const handleSubmit = async (e) => {
    e.preventDefault();

    const errors = validate();
    setFieldErr(errors);
    if (Object.keys(errors).length) return;

    // 1) upload image (nếu có file mới)
    let finalImageUrl = String(form.imageUrl || "").trim();
    if (imageFile) {
      if (!uploadImage) {
        alert("Bạn chưa truyền uploadImage(file) nên chưa thể lấy URL ảnh để gửi BE.");
        return;
      }
      try {
        setUploading(true);
        finalImageUrl = await uploadImage(imageFile);
        if (!finalImageUrl) throw new Error("Empty image url");
      } catch (err) {
        console.error(err);
        alert("Upload ảnh thất bại. Vui lòng thử lại.");
        return;
      } finally {
        setUploading(false);
      }
    }

    const provinceName = resolveProvinceName(form.provinceCode);
    const wardName = resolveWardName(form.provinceCode, form.wardCode);

    const backendPayload = {
      ownerUserId: "00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f",
      name: String(form.courtName || "").trim(),
      addressLine: String(form.addressLine || "").trim(),

      // sau sáp nhập: district có thể không còn; giữ field nhưng để rỗng cho an toàn
      district: "",
      ward: wardName, // gửi tên phường/xã
      city: provinceName, // gửi tên tỉnh/thành

      // nếu BE cần code để đối soát
      provinceCode: String(form.provinceCode || ""),
      wardCode: String(form.wardCode || ""),

      latitude: safeNum(initialValues?.latitude, 0),
      longitude: safeNum(initialValues?.longitude, 0),

      hourlyRate: toNumberMoney(form.basePrice),

      amenities: selectedListToAmenitiesMap(selectedAmenities),
      isPublic: true,
      status: "ACTIVE",

      imageUrl: finalImageUrl, // FE gửi URL ảnh cho BE
    };

    try {
      const result = await onSubmit?.(backendPayload);

      if (result && result.success === false) {
        alert(result.message || "Có lỗi xảy ra");
        return;
      }
      navigate(-1);
    } catch (err) {
      console.error(err);
      alert("Có lỗi xảy ra");
    }
  };

  return (
    <div className={styles.wrapper}>
      <CourtHeader />

      <main className={styles.page}>
        <button type="button" className={styles.back} onClick={() => navigate(-1)}>
          <svg width="16" height="16" viewBox="0 0 24 24" fill="none" aria-hidden="true">
            <path d="M15 18l-6-6 6-6" stroke="#667085" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
          </svg>
          Back to Courts
        </button>

        <h1 className={styles.h1}>{title}</h1>
        <p className={styles.subtitle}>{subtitle}</p>

        <form onSubmit={handleSubmit}>
          {/* Basic Info */}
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
                    <option value="">{vnLoading ? "Loading..." : "Select province"}</option>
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
                    <option value="">{!form.provinceCode ? "Select province first" : "Select ward"}</option>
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
                  placeholder="e.g., 123 Nguyen Hue"
                  value={form.addressLine}
                  onChange={setField("addressLine")}
                />
                {!!fieldErr.addressLine && <div className={styles.fieldErr}>{fieldErr.addressLine}</div>}
              </div>

              <div className={styles.field}>
                <label className={styles.label} htmlFor="desc">
                  Description
                </label>
                <textarea
                  id="desc"
                  className={`${styles.control} ${styles.textarea}`}
                  placeholder="Describe your court facilities..."
                  value={form.description}
                  onChange={setField("description")}
                />
              </div>

              {/* Image uploader (small) */}
              <div className={styles.field}>
                <label className={styles.label} htmlFor="imageInput">
                  Image <span className={styles.req}>*</span>
                </label>

                <input
                  id="imageInput"
                  className={styles.hiddenFile}
                  type="file"
                  accept="image/*"
                  onChange={(ev) => onPickImage(ev.target.files?.[0] || null)}
                />

                <label
                  className={`${styles.dropzone} ${imagePreviewUrl ? styles.dropzoneHasImage : ""}`}
                  htmlFor="imageInput"
                  tabIndex={0}
                  role="button"
                  onKeyDown={(e) => {
                    if (e.key === "Enter" || e.key === " ") {
                      e.preventDefault();
                      document.getElementById("imageInput")?.click();
                    }
                  }}
                  aria-label="Upload image"
                >
                  {imagePreviewUrl ? (
                    <>
                      <img className={styles.dropImage} src={imagePreviewUrl} alt="Court" />
                      <div className={styles.dropOverlay}>Click to change</div>
                    </>
                  ) : (
                    <div className={styles.dropInner} aria-hidden="true">
                      {/* icon upload */}
                      <svg xmlns="http://www.w3.org/2000/svg" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-upload-icon lucide-upload"><path d="M12 3v12"/><path d="m17 8-5-5-5 5"/><path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/></svg>
                    </div>
                  )}
                </label>

                {!!fieldErr.imageUrl && <div className={styles.fieldErr}>{fieldErr.imageUrl}</div>}
              </div>
            </div>
          </section>

          {/* Pricing */}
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
                <div className={styles.helper}>This is the base rate. You can set peak hour pricing separately.</div>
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
                  Add Custom Amenity
                </label>

                <div className={styles.addAmenity}>
                  <input
                    id="customAmenity"
                    className={styles.control}
                    placeholder="Enter custom amenity"
                    value={customAmenity}
                    onChange={(e) => setCustomAmenity(e.target.value)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") {
                        e.preventDefault();
                        addCustomAmenity();
                      }
                    }}
                  />

                  <button className={styles.btnPlus} type="button" aria-label="Add amenity" onClick={addCustomAmenity}>
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                      <path d="M12 5v14M5 12h14" stroke="white" strokeWidth="2" strokeLinecap="round" />
                    </svg>
                  </button>
                </div>
              </div>

              <div className={styles.actions}>
                <button className={styles.btnPrimary} type="submit" disabled={uploading}>
                  {uploading ? "Uploading..." : submitText}
                </button>
                <button className={styles.btnSecondary} type="button" onClick={() => navigate(-1)} disabled={uploading}>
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