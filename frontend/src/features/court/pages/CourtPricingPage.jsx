import { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { getCourtPricingDetail, saveCourtPricing } from "../api/courtApi";
import { CourtHeader } from "../components/CourtHeader";
import { CourtFooter } from "../components/CourtFooter";
import { IconTrash } from "../components/icons/IconTrash";
import { IconSave } from "../components/icons/IconSave";
import styles from "./CourtPricingPage.module.css";
import { getCurrentUserId } from "../../auth/utils/authStorage";

const DAYS = [
  { key: "MON", label: "Mon" },
  { key: "TUE", label: "Tue" },
  { key: "WED", label: "Wed" },
  { key: "THU", label: "Thu" },
  { key: "FRI", label: "Fri" },
  { key: "SAT", label: "Sat" },
  { key: "SUN", label: "Sun" },
];

const STATUS_LABEL = {
  BOOKED: "Booked",
  AVAILABLE: "Available",
  IN_PROGRESS: "In Progress",
};

function createEmptyRule() {
  return {
    id: Date.now() + Math.random(),
    startTime: "",
    endTime: "",
    multiplier: 1,
    activeDays: [],
  };
}

function formatPriceVnd(value) {
  if (Number.isNaN(Number(value))) return "0";
  return `${Math.round(Number(value)).toLocaleString("vi-VN")} VND/hour`;
}

function formatRuleTitle(rule) {
  const start = rule?.startTime || "--:--";
  const end = rule?.endTime || "--:--";
  return `Rule ${start} - ${end}`;
}

export default function CourtPricingPage() {
  const navigate = useNavigate();
  const { courtId } = useParams();

  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);

  const [courtName, setCourtName] = useState("");
  const [role, setRole] = useState("PLAYER");
  const [basePrice, setBasePrice] = useState(0);
  const [openingTime, setOpeningTime] = useState("");
  const [closingTime, setClosingTime] = useState("");
  const [pricingRules, setPricingRules] = useState([]);
  const [schedulePreview, setSchedulePreview] = useState([]);

  useEffect(() => {
    async function loadData() {
      try {
        setLoading(true);
        const res = await getCourtPricingDetail(courtId);
        const data = res?.data || {};
        console.log("court pricing detail =", data);

        setCourtName(data.courtName || "");
        setRole(data.role || "OWNER");
        setBasePrice(data.basePrice || 0);
        setOpeningTime(data.openingTime || "");
        setClosingTime(data.closingTime || "");
        setPricingRules(Array.isArray(data.pricingRules) ? data.pricingRules : []);
        setSchedulePreview(Array.isArray(data.schedulePreview) ? data.schedulePreview : []);
      } catch (error) {
        console.error("load pricing detail failed", error);
      } finally {
        setLoading(false);
      }
    }

    loadData();
  }, [courtId]);

  const handleRuleChange = (ruleId, field, value) => {
    setPricingRules((prev) =>
      prev.map((rule) =>
        rule.id === ruleId ? { ...rule, [field]: value } : rule
      )
    );
  };

  const handleToggleDay = (ruleId, dayKey) => {
    setPricingRules((prev) =>
      prev.map((rule) => {
        if (rule.id !== ruleId) return rule;

        const currentDays = Array.isArray(rule.activeDays) ? rule.activeDays : [];
        const exists = currentDays.includes(dayKey);

        return {
          ...rule,
          activeDays: exists
            ? currentDays.filter((day) => day !== dayKey)
            : [...currentDays, dayKey],
        };
      })
    );
  };

  const handleAddRule = () => {
    setPricingRules((prev) => [...prev, createEmptyRule()]);
  };

  const handleDeleteRule = (ruleId) => {
    setPricingRules((prev) => prev.filter((rule) => rule.id !== ruleId));
  };

  const normalizedRules = useMemo(() => {
    return pricingRules.map((rule) => ({
      ...rule,
      activeDays: Array.isArray(rule.activeDays) ? rule.activeDays : [],
      multiplier: Number(rule.multiplier || 0),
      previewPrice: Number(basePrice || 0) * Number(rule.multiplier || 0),
    }));
  }, [pricingRules, basePrice]);

  const handleSave = async () => {
    try {
      setSaving(true);

      const ownerId = getCurrentUserId();

      const payload = {
        ownerId,
        basePrice: Number(basePrice),
        openingTime,
        closingTime,
        pricingRules: pricingRules.map((rule) => ({
          id:
            typeof rule.id === "string" && /^[0-9a-fA-F-]{36}$/.test(rule.id)
              ? rule.id
              : undefined,
          startTime: rule.startTime,
          endTime: rule.endTime,
          multiplier: Number(rule.multiplier),
          activeDays: Array.isArray(rule.activeDays) ? rule.activeDays : [],
        })),
      };

      const res = await saveCourtPricing(courtId, payload);
      console.log("save pricing success", res);
      alert("Save pricing successfully");
    } catch (error) {
      console.error("save pricing failed", error);
      alert(
        error?.response?.data?.message ||
          error?.response?.data?.details ||
          "Save pricing failed"
      );
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <>
        <CourtHeader />
        <main className={styles.page}>
          <div className={styles.loading}>Loading pricing data...</div>
        </main>
        <CourtFooter />
      </>
    );
  }

  return (
    <>
      <CourtHeader />

      <main className={styles.page}>
        <div className={styles.container}>
          <button
            type="button"
            className={styles.backLink}
            onClick={() => navigate("/courts")}
          >
            ← Back to Courts
          </button>

          <div className={styles.topBar}>
            <div>
              <h1 className={styles.title}>Slots & Pricing</h1>
              <p className={styles.subtitle}>{courtName}</p>
            </div>
          </div>

          <div className={styles.grid}>
            <section className={styles.leftColumn}>
              <div className={styles.card}>
                <h2 className={styles.cardTitle}>Base Pricing</h2>
                <label className={styles.fieldLabel}>Base Price per Hour (VND)</label>
                <input
                  type="number"
                  min="0"
                  className={styles.input}
                  value={basePrice}
                  onChange={(e) => setBasePrice(e.target.value)}
                />
                <p className={styles.helperText}>
                  This is your default hourly rate. Pricing rules below will modify
                  this base price.
                </p>
              </div>

              <div className={styles.card}>
                <div className={styles.cardHeaderRow}>
                  <h2 className={styles.cardTitle}>Pricing Rules</h2>
                  <button
                    type="button"
                    className={styles.addButton}
                    onClick={handleAddRule}
                  >
                    + Add Rule
                  </button>
                </div>

                <div className={styles.rulesList}>
                  {normalizedRules.map((rule) => (
                    <div key={rule.id} className={styles.ruleCard}>
                      <div className={styles.ruleHeader}>
                        <div className={styles.ruleNameInput}>
                          {formatRuleTitle(rule)}
                        </div>

                        <button
                          type="button"
                          className={styles.deleteButton}
                          onClick={() => handleDeleteRule(rule.id)}
                          aria-label="Delete rule"
                        >
                          <IconTrash />
                        </button>
                      </div>

                      <div className={styles.row2}>
                        <div>
                          <label className={styles.fieldLabel}>Time Range</label>
                          <div className={styles.timeRange}>
                            <input
                              type="time"
                              className={styles.input}
                              value={rule.startTime}
                              onChange={(e) =>
                                handleRuleChange(rule.id, "startTime", e.target.value)
                              }
                            />
                            <span className={styles.timeDash}>-</span>
                            <input
                              type="time"
                              className={styles.input}
                              value={rule.endTime}
                              onChange={(e) =>
                                handleRuleChange(rule.id, "endTime", e.target.value)
                              }
                            />
                          </div>
                        </div>

                        <div>
                          <label className={styles.fieldLabel}>Price Multiplier</label>
                          <input
                            type="number"
                            min="1"
                            step="0.1"
                            className={styles.input}
                            value={rule.multiplier}
                            onChange={(e) =>
                              handleRuleChange(rule.id, "multiplier", e.target.value)
                            }
                          />
                        </div>
                      </div>

                      <div>
                        <label className={styles.fieldLabel}>Active Days</label>
                        <div className={styles.dayList}>
                          {DAYS.map((day) => {
                            const active = rule.activeDays.includes(day.key);
                            return (
                              <button
                                key={day.key}
                                type="button"
                                className={`${styles.dayChip} ${
                                  active ? styles.dayChipActive : ""
                                }`}
                                onClick={() => handleToggleDay(rule.id, day.key)}
                              >
                                {day.label}
                              </button>
                            );
                          })}
                        </div>
                      </div>

                      <div className={styles.previewBox}>
                        Final price: {formatPriceVnd(rule.previewPrice)}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className={styles.card}>
                <h2 className={styles.cardTitle}>Operating Hours</h2>

                <div className={styles.row2}>
                  <div>
                    <label className={styles.fieldLabel}>Opening Time</label>
                    <input
                      type="time"
                      className={styles.input}
                      value={openingTime}
                      onChange={(e) => setOpeningTime(e.target.value)}
                    />
                  </div>

                  <div>
                    <label className={styles.fieldLabel}>Closing Time</label>
                    <input
                      type="time"
                      className={styles.input}
                      value={closingTime}
                      onChange={(e) => setClosingTime(e.target.value)}
                    />
                  </div>
                </div>
              </div>
            </section>

            <aside className={styles.rightColumn}>
              <div className={styles.card}>
                <h2 className={styles.cardTitle}>Today&apos;s Schedule Preview</h2>

                <div className={styles.scheduleList}>
                  {schedulePreview.map((slot, index) => (
                    <div
                      key={`${slot.time}-${slot.status}-${index}`}
                      className={styles.slotRow}
                    >
                      <span className={styles.slotTime}>{slot.time}</span>
                      <span
                        className={`${styles.slotBadge} ${
                          slot.status === "BOOKED"
                            ? styles.badgeBooked
                            : slot.status === "AVAILABLE"
                            ? styles.badgeAvailable
                            : styles.badgeProgress
                        }`}
                      >
                        {STATUS_LABEL[slot.status] || slot.status}
                      </span>
                      <span className={styles.slotPrice}>
                        {Math.round((slot.price || 0) / 1000)}k
                      </span>
                    </div>
                  ))}
                </div>

                <button
                  type="button"
                  className={styles.saveButton}
                  onClick={handleSave}
                  disabled={saving}
                >
                  {!saving && <IconSave className={styles.buttonIcon} />}
                  {saving ? "Saving..." : "Save Changes"}
                </button>
              </div>
            </aside>
          </div>
        </div>
      </main>

      <CourtFooter />
    </>
  );
}