import { useCallback, useEffect, useMemo, useState } from "react";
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

const MAX_ALLOWED_TIME = "22:59";

function createEmptyRule() {
  return {
    id: `${Date.now()}-${Math.random()}`,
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

function parseTimeToMinutes(value) {
  if (!value || typeof value !== "string" || !value.includes(":")) return null;

  const [hour, minute] = value.split(":").map(Number);

  if (
    Number.isNaN(hour) ||
    Number.isNaN(minute) ||
    hour < 0 ||
    hour > 23 ||
    minute < 0 ||
    minute > 59
  ) {
    return null;
  }

  return hour * 60 + minute;
}

function isUuid(value) {
  return typeof value === "string" && /^[0-9a-fA-F-]{36}$/.test(value);
}

function normalizeRuleForCompare(rule) {
  return {
    id: isUuid(rule.id) ? rule.id : null,
    startTime: rule.startTime || "",
    endTime: rule.endTime || "",
    multiplier: Number(rule.multiplier),
    activeDays: Array.isArray(rule.activeDays) ? [...rule.activeDays].sort() : [],
  };
}

function buildComparableSnapshot({ basePrice, openingTime, closingTime, pricingRules }) {
  return JSON.stringify({
    basePrice: Number(basePrice),
    openingTime: openingTime || "",
    closingTime: closingTime || "",
    pricingRules: (Array.isArray(pricingRules) ? pricingRules : [])
      .map(normalizeRuleForCompare)
      .sort((a, b) => {
        const left = `${a.startTime}|${a.endTime}|${a.multiplier}|${a.activeDays.join(",")}|${a.id ?? ""}`;
        const right = `${b.startTime}|${b.endTime}|${b.multiplier}|${b.activeDays.join(",")}|${b.id ?? ""}`;
        return left.localeCompare(right);
      }),
  });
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

  const [formError, setFormError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [initialSnapshot, setInitialSnapshot] = useState("");

  const MAX_ALLOWED_MINUTES = useMemo(
    () => parseTimeToMinutes(MAX_ALLOWED_TIME),
    []
  );

  const loadPricingDetail = useCallback(
    async ({ silent = false } = {}) => {
      try {
        if (!silent) {
          setLoading(true);
        }

        const res = await getCourtPricingDetail(courtId);
        const data = res?.data || {};

        const loadedBasePrice = data.basePrice ?? 0;
        const loadedOpeningTime = data.openingTime || "";
        const loadedClosingTime = data.closingTime || "";
        const loadedRules = Array.isArray(data.pricingRules) ? data.pricingRules : [];
        const loadedPreview = Array.isArray(data.schedulePreview) ? data.schedulePreview : [];

        setCourtName(data.courtName || "");
        setRole(data.role || "OWNER");
        setBasePrice(loadedBasePrice);
        setOpeningTime(loadedOpeningTime);
        setClosingTime(loadedClosingTime);
        setPricingRules(loadedRules);
        setSchedulePreview(loadedPreview);
        setFieldErrors({});
        setFormError("");

        setInitialSnapshot(
          buildComparableSnapshot({
            basePrice: loadedBasePrice,
            openingTime: loadedOpeningTime,
            closingTime: loadedClosingTime,
            pricingRules: loadedRules,
          })
        );

        return data;
      } catch (error) {
        console.error("Failed to load pricing details", error);
        setFormError("Failed to load pricing details.");
        throw error;
      } finally {
        if (!silent) {
          setLoading(false);
        }
      }
    },
    [courtId]
  );

  useEffect(() => {
    loadPricingDetail();
  }, [loadPricingDetail]);

  const currentSnapshot = useMemo(() => {
    return buildComparableSnapshot({
      basePrice,
      openingTime,
      closingTime,
      pricingRules,
    });
  }, [basePrice, openingTime, closingTime, pricingRules]);

  const hasChanges = currentSnapshot !== initialSnapshot;

  const clearRuleErrors = (ruleId) => {
    setFieldErrors((prev) => {
      const next = { ...prev };
      Object.keys(next).forEach((key) => {
        if (key.startsWith(`rule-${ruleId}-`)) {
          delete next[key];
        }
      });
      return next;
    });
  };

  const handleRuleChange = (ruleId, field, value) => {
    setFormError("");
    clearRuleErrors(ruleId);

    setPricingRules((prev) =>
      prev.map((rule) => {
        if (rule.id !== ruleId) return rule;

        if (field === "multiplier") {
          if (value === "") {
            return { ...rule, multiplier: "" };
          }

          const numericValue = Number(value);
          if (Number.isNaN(numericValue)) return rule;

          return { ...rule, multiplier: numericValue };
        }

        return { ...rule, [field]: value };
      })
    );
  };

  const handleToggleDay = (ruleId, dayKey) => {
    setFormError("");
    clearRuleErrors(ruleId);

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
    setFormError("");
    setPricingRules((prev) => [...prev, createEmptyRule()]);
  };

  const handleDeleteRule = (ruleId) => {
    setFormError("");
    clearRuleErrors(ruleId);
    setPricingRules((prev) => prev.filter((rule) => rule.id !== ruleId));
  };

  const normalizedRules = useMemo(() => {
    return pricingRules.map((rule) => {
      const multiplier = Number(rule.multiplier);
      const safeMultiplier = Number.isNaN(multiplier) ? 0 : multiplier;

      return {
        ...rule,
        activeDays: Array.isArray(rule.activeDays) ? rule.activeDays : [],
        multiplier: rule.multiplier,
        previewPrice: Number(basePrice || 0) * safeMultiplier,
      };
    });
  }, [pricingRules, basePrice]);

  const validateForm = () => {
    const errors = {};

    const basePriceValue = Number(basePrice);
    if (basePrice === "" || Number.isNaN(basePriceValue) || basePriceValue < 0) {
      errors.basePrice = "Base price must be greater than or equal to 0.";
    }

    const openingMinutes = parseTimeToMinutes(openingTime);
    const closingMinutes = parseTimeToMinutes(closingTime);

    if (openingMinutes == null) {
      errors.openingTime = "Opening time is invalid.";
    } else if (openingMinutes > MAX_ALLOWED_MINUTES) {
      errors.openingTime = "Opening time must not be later than 22:59.";
    }

    if (closingMinutes == null) {
      errors.closingTime = "Closing time is invalid.";
    } else if (closingMinutes > MAX_ALLOWED_MINUTES) {
      errors.closingTime = "Closing time must not be later than 22:59.";
    }

    if (
      openingMinutes != null &&
      closingMinutes != null &&
      openingMinutes < MAX_ALLOWED_MINUTES + 1 &&
      closingMinutes < MAX_ALLOWED_MINUTES + 1 &&
      openingMinutes >= closingMinutes
    ) {
      errors.operatingHours = "Opening time must be earlier than closing time.";
    }

    const rangesByDay = {};

    pricingRules.forEach((rule) => {
      const startMinutes = parseTimeToMinutes(rule.startTime);
      const endMinutes = parseTimeToMinutes(rule.endTime);
      const multiplierValue = Number(rule.multiplier);

      if (startMinutes == null) {
        errors[`rule-${rule.id}-startTime`] = "Start time is required.";
      } else if (startMinutes > MAX_ALLOWED_MINUTES) {
        errors[`rule-${rule.id}-startTime`] =
          "Start time must not be later than 22:59.";
      }

      if (endMinutes == null) {
        errors[`rule-${rule.id}-endTime`] = "End time is required.";
      } else if (endMinutes > MAX_ALLOWED_MINUTES) {
        errors[`rule-${rule.id}-endTime`] =
          "End time must not be later than 22:59.";
      }

      if (
        rule.multiplier === "" ||
        Number.isNaN(multiplierValue) ||
        multiplierValue < 1
      ) {
        errors[`rule-${rule.id}-multiplier`] =
          "Price multiplier must be greater than or equal to 1.";
      }

      if (
        startMinutes != null &&
        endMinutes != null &&
        startMinutes <= MAX_ALLOWED_MINUTES &&
        endMinutes <= MAX_ALLOWED_MINUTES &&
        startMinutes >= endMinutes
      ) {
        errors[`rule-${rule.id}-range`] =
          "Start time must be earlier than end time.";
      }

      if (
        openingMinutes != null &&
        closingMinutes != null &&
        startMinutes != null &&
        endMinutes != null &&
        openingMinutes <= MAX_ALLOWED_MINUTES &&
        closingMinutes <= MAX_ALLOWED_MINUTES &&
        startMinutes <= MAX_ALLOWED_MINUTES &&
        endMinutes <= MAX_ALLOWED_MINUTES &&
        (startMinutes < openingMinutes || endMinutes > closingMinutes)
      ) {
        errors[`rule-${rule.id}-outsideHours`] =
          "This rule must be within the court operating hours.";
      }

      const activeDays = Array.isArray(rule.activeDays) ? rule.activeDays : [];

      activeDays.forEach((day) => {
        if (
          startMinutes == null ||
          endMinutes == null ||
          startMinutes > MAX_ALLOWED_MINUTES ||
          endMinutes > MAX_ALLOWED_MINUTES
        ) {
          return;
        }

        if (!rangesByDay[day]) {
          rangesByDay[day] = [];
        }

        const overlap = rangesByDay[day].some(
          (oldRange) =>
            startMinutes < oldRange.endMinutes && oldRange.startMinutes < endMinutes
        );

        if (overlap) {
          errors[`rule-${rule.id}-overlap`] =
            `This rule overlaps with another rule on ${day}.`;
        }

        rangesByDay[day].push({
          startMinutes,
          endMinutes,
        });
      });
    });

    setFieldErrors(errors);

    if (Object.keys(errors).length > 0) {
      setFormError("Please fix the invalid fields before saving.");
      return false;
    }

    setFormError("");
    return true;
  };

  const handleSave = async () => {
    if (!hasChanges) {
      setFormError("No changes to save.");
      return;
    }

    const isValid = validateForm();
    if (!isValid) {
      return;
    }

    try {
      setSaving(true);

      const ownerId = getCurrentUserId();

      const payload = {
        ownerId,
        basePrice: Number(basePrice),
        openingTime,
        closingTime,
        pricingRules: pricingRules.map((rule) => ({
          id: isUuid(rule.id) ? rule.id : undefined,
          startTime: rule.startTime,
          endTime: rule.endTime,
          multiplier: Number(rule.multiplier),
          activeDays: Array.isArray(rule.activeDays) ? rule.activeDays : [],
        })),
      };

      await saveCourtPricing(courtId, payload);

      await loadPricingDetail({ silent: true });

      alert("Pricing saved successfully.");
    } catch (error) {
      console.error("Failed to save pricing", error);
      setFormError(
        error?.response?.data?.message ||
          error?.response?.data?.details ||
          "Failed to save pricing."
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

          {formError && <div className={styles.errorBanner}>{formError}</div>}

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
                  onChange={(e) => {
                    setFormError("");
                    setFieldErrors((prev) => {
                      const next = { ...prev };
                      delete next.basePrice;
                      return next;
                    });
                    setBasePrice(e.target.value);
                  }}
                />
                {fieldErrors.basePrice && (
                  <p className={styles.fieldError}>{fieldErrors.basePrice}</p>
                )}
                <p className={styles.helperText}>
                  This is the default hourly rate. The pricing rules below will modify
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
                              max={MAX_ALLOWED_TIME}
                              onChange={(e) =>
                                handleRuleChange(rule.id, "startTime", e.target.value)
                              }
                            />
                            <span className={styles.timeDash}>-</span>
                            <input
                              type="time"
                              className={styles.input}
                              value={rule.endTime}
                              max={MAX_ALLOWED_TIME}
                              onChange={(e) =>
                                handleRuleChange(rule.id, "endTime", e.target.value)
                              }
                            />
                          </div>

                          {fieldErrors[`rule-${rule.id}-startTime`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-startTime`]}
                            </p>
                          )}
                          {fieldErrors[`rule-${rule.id}-endTime`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-endTime`]}
                            </p>
                          )}
                          {fieldErrors[`rule-${rule.id}-range`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-range`]}
                            </p>
                          )}
                          {fieldErrors[`rule-${rule.id}-outsideHours`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-outsideHours`]}
                            </p>
                          )}
                          {fieldErrors[`rule-${rule.id}-overlap`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-overlap`]}
                            </p>
                          )}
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
                          {fieldErrors[`rule-${rule.id}-multiplier`] && (
                            <p className={styles.fieldError}>
                              {fieldErrors[`rule-${rule.id}-multiplier`]}
                            </p>
                          )}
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
                        Final Price: {formatPriceVnd(rule.previewPrice)}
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
                      max={MAX_ALLOWED_TIME}
                      onChange={(e) => {
                        setFormError("");
                        setFieldErrors((prev) => {
                          const next = { ...prev };
                          delete next.openingTime;
                          delete next.operatingHours;
                          return next;
                        });
                        setOpeningTime(e.target.value);
                      }}
                    />
                    {fieldErrors.openingTime && (
                      <p className={styles.fieldError}>{fieldErrors.openingTime}</p>
                    )}
                  </div>

                  <div>
                    <label className={styles.fieldLabel}>Closing Time</label>
                    <input
                      type="time"
                      className={styles.input}
                      value={closingTime}
                      max={MAX_ALLOWED_TIME}
                      onChange={(e) => {
                        setFormError("");
                        setFieldErrors((prev) => {
                          const next = { ...prev };
                          delete next.closingTime;
                          delete next.operatingHours;
                          return next;
                        });
                        setClosingTime(e.target.value);
                      }}
                    />
                    {fieldErrors.closingTime && (
                      <p className={styles.fieldError}>{fieldErrors.closingTime}</p>
                    )}
                  </div>
                </div>

                {fieldErrors.operatingHours && (
                  <p className={styles.fieldError}>{fieldErrors.operatingHours}</p>
                )}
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

                {!hasChanges && !saving && (
                  <p className={styles.helperText}>No unsaved changes.</p>
                )}
              </div>
            </aside>
          </div>
        </div>
      </main>

      <CourtFooter />
    </>
  );
}