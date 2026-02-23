import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import styles from "./CourtUpsertLayout.module.css";
import { CourtHeader } from "./CourtHeader";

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

export default function CourtUpsertLayout({
  title = "Edit Court",
  subtitle = "Update court information and settings",
  submitText = "Update Court",
  initialValues = null, // { id, name, addressLine, hourlyRate, amenities, ... } from backend
  onSubmit, // async (backendPayload) => {success,...}
}) {
  const navigate = useNavigate();

  const initialSelected = useMemo(() => {
    return uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
  }, [initialValues?.amenities]);

  const initialAmenities = useMemo(() => {
    return uniqKeepOrder([...DEFAULT_AMENITIES, ...initialSelected]);
  }, [initialSelected]);

  const [form, setForm] = useState(() => ({
    courtName: initialValues?.name ?? "",
    location: initialValues?.addressLine ?? "",
    district: initialValues?.district ?? "", 
    description: initialValues?.description ?? "", 
    basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "100000",
    openTime: initialValues?.openTime ?? "",   
    closeTime: initialValues?.closeTime ?? "", 
  }));

  const [amenities, setAmenities] = useState(() => initialAmenities);
  const [selectedAmenities, setSelectedAmenities] = useState(() => initialSelected);
  const [customAmenity, setCustomAmenity] = useState("");

  useEffect(() => {
    setForm((prev) => ({
      ...prev,
      courtName: initialValues?.name ?? "",
      location: initialValues?.addressLine ?? "",
      basePrice: initialValues?.hourlyRate != null ? String(initialValues.hourlyRate) : "100000",
    }));

    const selected = uniqKeepOrder(amenitiesMapToSelectedList(initialValues?.amenities));
    setSelectedAmenities(selected);
    setAmenities(uniqKeepOrder([...DEFAULT_AMENITIES, ...selected]));
  }, [initialValues]);

  useEffect(() => {
    document.title = `Court Booking - ${title}`;
  }, [title]);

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

  const handleSubmit = async (e) => {
    e.preventDefault();

    const toNumber = (v) => {
      const s = String(v ?? "").replace(/[^\d.]/g, "");
      return s ? Number(s) : null;
    };

    const backendPayload = {
      ownerUserId : "00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f",
      name: String(form.courtName || "").trim(),
      addressLine: String(form.location || "").trim(),

      district: String(form.district || "").trim(),
      ward: "",   
      city: "",   

      latitude: 0,  
      longitude: 0,   

      hourlyRate: toNumber(form.basePrice),

      amenities: selectedListToAmenitiesMap(selectedAmenities),
      isPublic: true,
      status: "ACTIVE",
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

        <form onSubmit={handleSubmit}>
          <section className={styles.card}>
            <div className={styles.cardTitle}>Basic Information</div>

            <div className={styles.stack}>
              <div className={styles.field}>
                <label className={styles.label} htmlFor="courtName">
                  Court Name *
                </label>
                <input
                  id="courtName"
                  className={styles.control}
                  placeholder="e.g., Star Badminton Center"
                  value={form.courtName}
                  onChange={setField("courtName")}
                />
              </div>

              <div className={styles.grid2}>
                <div className={styles.field}>
                  <label className={styles.label} htmlFor="location">
                    Address Line *
                  </label>
                  <input
                    id="location"
                    className={styles.control}
                    placeholder="e.g., 123 Nguyen Hue"
                    value={form.location}
                    onChange={setField("location")}
                  />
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
            </div>
          </section>

          <section className={styles.card}>
            <div className={styles.cardTitle}>Pricing &amp; Operating Hours</div>

            <div className={styles.stack}>
              <div className={styles.field}>
                <label className={styles.label} htmlFor="basePrice">
                  Hourly Rate (VND) *
                </label>
                <input
                  id="basePrice"
                  className={styles.control}
                  inputMode="numeric"
                  value={form.basePrice}
                  onChange={setField("basePrice")}
                />
              </div>

              <div className={styles.grid2}>
                <div className={styles.field}>
                  <label className={styles.label} htmlFor="openTime">
                    Opening Time
                  </label>
                  <input
                    id="openTime"
                    className={styles.control}
                    value={form.openTime}
                    onChange={setField("openTime")}
                  />
                </div>

                <div className={styles.field}>
                  <label className={styles.label} htmlFor="closeTime">
                    Closing Time
                  </label>
                  <input
                    id="closeTime"
                    className={styles.control}
                    value={form.closeTime}
                    onChange={setField("closeTime")}
                  />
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

                  <button
                    className={styles.btnPlus}
                    type="button"
                    aria-label="Add amenity"
                    onClick={addCustomAmenity}
                  >
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" aria-hidden="true">
                      <path
                        d="M12 5v14M5 12h14"
                        stroke="white"
                        strokeWidth="2"
                        strokeLinecap="round"
                      />
                    </svg>
                  </button>
                </div>
              </div>

              <div className={styles.actions}>
                <button className={styles.btnPrimary} type="submit">
                  {submitText}
                </button>
                <button className={styles.btnSecondary} type="button" onClick={() => navigate(-1)}>
                  Cancel
                </button>
              </div>
            </div>
          </section>
        </form>
      </main>
    </div>
  );
}
