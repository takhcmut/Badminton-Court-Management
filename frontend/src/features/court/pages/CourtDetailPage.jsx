import { useEffect, useMemo, useState } from "react";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import {
  getCourtAvailability,
  getCourtDetail,
} from "../api/publicCourtApi";
import {
  mergeContinuousBookingItems
} from "../../booking/api/bookingApi";
import { CourtFooter } from "../components/CourtFooter";
import { CourtHeader } from "../components/CourtHeader";
import { IconArrowLeft } from "../components/icons/IconArrowLeft";
import { IconCalendar } from "../components/icons/IconCalendar";
import { IconClock } from "../components/icons/IconClock";
import { IconLocation } from "../components/icons/IconLocation";
import { IconMail } from "../components/icons/IconMail";
import { IconPhone } from "../components/icons/IconPhone";
import { IconStar } from "../components/icons/IconStar";
import { getCurrentUserId } from "../../auth/utils/authStorage";
import { getCourtImageUrl } from "../../../shared/utils/media";
import { buildReportCourtIssuePath } from "../../maintenance/utils/reportCourtIssueRouting";
import { CourtReviewsSection } from "../../reviews/components/CourtReviewsSection";
import { getCourtDetailLocationState } from "./courtDetailLocationState";
import styles from "./CourtDetailPage.module.css";

const SLOT_STATUS_META = {
  AVAILABLE: { label: "Available", cls: "available" },
  BOOKED: { label: "Booked", cls: "booked" },
  IN_PROGRESS: { label: "In Progress", cls: "progress" },
  SELECTED: { label: "Selected", cls: "chosen" },
  MY_BOOKING: { label: "Your booking", cls: "mine" },
};

function formatPriceVndShort(value) {
  const n = Number(value || 0);
  if (!n) return "0k";
  return `${Math.round(n / 1000)}k`;
}

function formatPriceVnd(value) {
  const n = Number(value || 0);
  if (!n) return "0 VND";
  return `${Math.round(n / 1000)}k VND`;
}

function pad2(value) {
  return String(value).padStart(2, "0");
}

function isSameInstant(a, b) {
  if (!a || !b) return false;
  return new Date(a).getTime() === new Date(b).getTime();
}

function removeConflictedSelectedSlots(prev, conflictedItems = []) {
  if (!Array.isArray(conflictedItems) || !conflictedItems.length) {
    return prev;
  }

  const next = {};

  for (const [dayKey, items] of Object.entries(prev || {})) {
    next[dayKey] = (items || []).filter((slot) => {
      return !conflictedItems.some((conflict) => {
        return (
          isSameInstant(slot.startIso, conflict.requestedStartTime) &&
          isSameInstant(slot.endIso, conflict.requestedEndTime)
        );
      });
    });
  }

  return next;
}
function getSlotStartMs(slot) {
  if (!slot?.startIso) return null;

  const start = new Date(slot.startIso);
  return Number.isNaN(start.getTime()) ? null : start.getTime();
}

function hasSlotStarted(slot) {
  const startMs = getSlotStartMs(slot);
  return startMs != null && startMs <= Date.now();
}

function removeStartedSelectedSlots(prev) {
  const next = {};

  for (const [dayKey, items] of Object.entries(prev || {})) {
    next[dayKey] = (items || []).filter((slot) => !hasSlotStarted(slot));
  }

  return next;
}

function countStartedSlots(slots = []) {
  return (slots || []).filter((slot) => hasSlotStarted(slot)).length;
}


function addDays(baseDate, days) {
  const d = new Date(baseDate);
  d.setDate(d.getDate() + days);
  return d;
}

function formatDateKey(date) {
  const yyyy = date.getFullYear();
  const mm = pad2(date.getMonth() + 1);
  const dd = pad2(date.getDate());
  return `${yyyy}-${mm}-${dd}`;
}

function formatWeekday(date) {
  return date.toLocaleDateString("en-US", { weekday: "short" });
}

function ensureOffsetDateTime(value) {
  if (!value || typeof value !== "string") return null;

  const trimmed = value.trim();
  if (!trimmed) return null;

  // supports milliseconds too, example 2026-03-19T14:00:00.000Z
  if (
    /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?(\.\d{1,3})?([zZ]|[+-]\d{2}:\d{2})$/.test(trimmed)
  ) {
    return trimmed;
  }

  // local datetime without offset yet
  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(trimmed)) {
    return `${trimmed.length === 16 ? `${trimmed}:00` : trimmed}+07:00`;
  }

  return null;
}

function formatDateTimeDisplay(value) {
  const normalized = ensureOffsetDateTime(value);
  if (!normalized) return "";

  const d = new Date(normalized);
  if (Number.isNaN(d.getTime())) return "";

  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Ho_Chi_Minh",
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).formatToParts(d);

  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.day}/${map.month}/${map.year} ${map.hour}:${map.minute}`;
}

function formatTimeDisplay(value) {
  const normalized = ensureOffsetDateTime(value);
  if (!normalized) return "";

  const d = new Date(normalized);
  if (Number.isNaN(d.getTime())) return "";

  const parts = new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Ho_Chi_Minh",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).formatToParts(d);

  const map = Object.fromEntries(parts.map((p) => [p.type, p.value]));
  return `${map.hour}:${map.minute}`;
}

function formatSlotRange(startIso, endIso, fallbackStart = "", fallbackEnd = "") {
  const start = formatTimeDisplay(startIso) || fallbackStart || "";
  const end = formatTimeDisplay(endIso) || fallbackEnd || "";

  if (start && end) return `${start} - ${end}`;
  return start || end || "";
}

function buildDays() {
  const today = new Date();
  return Array.from({ length: 7 }, (_, index) => {
    const d = addDays(today, index);
    return {
      key: formatDateKey(d),
      date: d,
      dow: formatWeekday(d),
      num: d.getDate(),
    };
  });
}

function normalizeAmenities(value) {
  if (Array.isArray(value)) return value;

  if (value && typeof value === "object") {
    return Object.entries(value)
      .filter(([, enabled]) => Boolean(enabled))
      .map(([name]) => name);
  }

  return [];
}

function normalizeCourtDetail(raw, fallback) {
  const merged = { ...(fallback || {}), ...(raw || {}) };

  return {
    id: merged?.id || "",
    name: merged?.name || "Court detail",
    address:
      merged?.fullAddress ||
      merged?.address ||
      [merged?.addressLine, merged?.ward, merged?.district, merged?.city]
        .filter(Boolean)
        .join(", ") ||
      "",
    city: merged?.city || "",
    ward: merged?.ward || "",
    status: merged?.status || "ACTIVE",
    averageRating: Number(merged?.averageRating ?? 0),
    reviewCount: Number(merged?.reviewCount ?? 0),
    openTime: merged?.openTime || merged?.openingTime || "06:00",
    closeTime: merged?.closeTime || merged?.closingTime || "22:00",
    phone: merged?.phone || "",
    email: merged?.email || "",
    imageUrl: merged?.imageUrl || merged?.image || "",
    description: merged?.description || "",
    amenities: normalizeAmenities(merged?.amenities),
    basePrice: Number(merged?.basePrice ?? merged?.hourlyRate ?? merged?.price ?? 0),
  };
}

/**
 * Expecting slot has at least:
 * - id
 * - status
 * - price
 * - time / endTime (display)
 * - startTime / endTimeIso / start / end 
 */
function normalizeAvailabilitySlot(slot, selectedDayKey, index = 0) {
  const startRaw =
    slot?.startTime ||
    slot?.startAt ||
    slot?.start ||
    (slot?.date && slot?.time ? `${slot.date}T${slot.time}:00` : null) ||
    (selectedDayKey && slot?.time ? `${selectedDayKey}T${slot.time}:00` : null);

  const endRaw =
    slot?.endTimeIso ||
    slot?.endAt ||
    slot?.end ||
    (slot?.date && slot?.endTime ? `${slot.date}T${slot.endTime}:00` : null) ||
    (selectedDayKey && slot?.endTime ? `${selectedDayKey}T${slot.endTime}:00` : null) ||
    slot?.endTime;

  const startIso = ensureOffsetDateTime(startRaw);
  const endIso = ensureOffsetDateTime(endRaw);

  return {
    ...slot,
    id:
      slot?.id
        ? String(slot.id)
        : `${selectedDayKey}-${startIso || slot?.time || "no-start"}-${endIso || slot?.endTime || "no-end"}-${index}`,
    startIso,
    endIso,
    dayKey: selectedDayKey,
    bookedByCurrentUser: Boolean(slot?.bookedByCurrentUser),
  };
}

function getSmartSelectionText(selectedFlat) {
  if (!selectedFlat.length) return "Select one or multiple slots. Continuous slots will be merged automatically.";

  if (selectedFlat.length === 1) return "You selected 1 slot.";

  return `You selected ${selectedFlat.length} slots. Discrete and continuous booking are both supported.`;
}

export function CourtDetailPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const { courtId } = useParams();

  const { stateCourt, restoredBookingDraft, conflictedItems, conflictMessage } =
    useMemo(() => getCourtDetailLocationState(location.state), [location.state]);

  const [days] = useState(() => buildDays());
  const [selectedDayKey, setSelectedDayKey] = useState("");

  const [court, setCourt] = useState(() => normalizeCourtDetail(stateCourt, {}));
  const [slots, setSlots] = useState([]);

  const [loadingCourt, setLoadingCourt] = useState(false);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [errorCourt, setErrorCourt] = useState("");
  const [errorSlots, setErrorSlots] = useState("");
  const [bookingMessage, setBookingMessage] = useState("");
  const [bookingError, setBookingError] = useState("");

  // selected slots across 7 days
  const [selectedSlotsByDay, setSelectedSlotsByDay] = useState({});

  const [showBookedUserId, setShowBookedUserId] = useState(false);
  const currentUserId = getCurrentUserId() || "";
  const isLoggedIn = Boolean(currentUserId);
  const [bookingForm, setBookingForm] = useState({
    bookedByUserId: "",
    isGuest: false,
    guestName: "",
    guestPhone: "",
    note: "",
  });

  useEffect(() => {
    if (days.length && !selectedDayKey) {
      setSelectedDayKey(days[0].key);
    }
  }, [days, selectedDayKey]);

  useEffect(() => {
    if (stateCourt) {
      setCourt((prev) => normalizeCourtDetail(stateCourt, prev));
    }
  }, [stateCourt]);

  useEffect(() => {
    if (!restoredBookingDraft) return;

    if (restoredBookingDraft.court) {
      setCourt((prev) => normalizeCourtDetail(restoredBookingDraft.court, prev));
    }

    if (Array.isArray(restoredBookingDraft.selectedSlots)) {
      const grouped = {};

      restoredBookingDraft.selectedSlots.forEach((slot, index) => {
        const normalizedStart = ensureOffsetDateTime(slot.startTime);
        const normalizedEnd = ensureOffsetDateTime(slot.endTime);
        const dayKey =
          slot.dayKey ||
          (normalizedStart ? formatDateKey(new Date(normalizedStart)) : days[0]?.key || "");

        if (!grouped[dayKey]) {
          grouped[dayKey] = [];
        }

        grouped[dayKey].push({
          id:
            slot.id ||
            `${dayKey}-${normalizedStart || "start"}-${normalizedEnd || "end"}-${index}`,
          dayKey,
          startIso: normalizedStart,
          endIso: normalizedEnd,
          time: formatTimeDisplay(normalizedStart),
          endTime: formatTimeDisplay(normalizedEnd),
          price: Number(slot.price || 0),
          status: "AVAILABLE",
          bookedByCurrentUser: false,
        });
      });

      Object.keys(grouped).forEach((dayKey) => {
        grouped[dayKey].sort(
          (a, b) => new Date(a.startIso).getTime() - new Date(b.startIso).getTime()
        );
      });

      const finalGrouped =
        conflictedItems.length > 0
          ? removeConflictedSelectedSlots(grouped, conflictedItems)
          : grouped;

      if (conflictedItems.length > 0) {
        setBookingMessage("");
        setBookingError(
          conflictMessage ||
            "Some selected slots are no longer available. Please review your selection."
        );
      }

      setSelectedSlotsByDay(finalGrouped);

      const firstSelectedDay = Object.keys(grouped)[0];
      if (firstSelectedDay) {
        setSelectedDayKey(firstSelectedDay);
      }
    }

    if (restoredBookingDraft.bookingForm) {
      setBookingForm((prev) => ({
        ...prev,
        bookedByUserId:
          restoredBookingDraft.bookingForm.bookedByUserId || currentUserId || "",
        isGuest: Boolean(restoredBookingDraft.bookingForm.isGuest),
        guestName: restoredBookingDraft.bookingForm.guestName || "",
        guestPhone: restoredBookingDraft.bookingForm.guestPhone || "",
        note: restoredBookingDraft.bookingForm.note || "",
      }));
    }
  }, [restoredBookingDraft, currentUserId, days, conflictedItems, conflictMessage]);

  useEffect(() => {
    setBookingForm((prev) => ({
      ...prev,
      bookedByUserId: currentUserId,
    }));
  }, [currentUserId]);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      if (!courtId) return;

      setLoadingCourt(true);
      setErrorCourt("");

      const res = await getCourtDetail(courtId);

      if (cancelled) return;

      if (res?.success) {
        setCourt((prev) => normalizeCourtDetail(res.data, prev));
      } else {
        setErrorCourt(res?.message || "Failed to load court detail");
      }

      setLoadingCourt(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [courtId]);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      if (!courtId || !selectedDayKey) return;

      setLoadingSlots(true);
      setErrorSlots("");

      const res = await getCourtAvailability(courtId, selectedDayKey);

      if (cancelled) return;

      if (res?.success) {
        const items = Array.isArray(res?.data?.slots) ? res.data.slots : [];
        setSlots(items.map((x) => normalizeAvailabilitySlot(x, selectedDayKey)));
      } else {
        setSlots([]);
        setErrorSlots(res?.message || "Failed to load time slots");
      }

      setLoadingSlots(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [courtId, selectedDayKey]);

  const selectedDay = useMemo(
    () => days.find((d) => d.key === selectedDayKey) || days[0] || null,
    [days, selectedDayKey]
  );

  const selectedSlotIdsForActiveDay = useMemo(
    () => selectedSlotsByDay[selectedDayKey] || [],
    [selectedSlotsByDay, selectedDayKey]
  );

  const selectedFlatSlots = useMemo(() => {
    return Object.values(selectedSlotsByDay).flat();
  }, [selectedSlotsByDay]);

  const mergedBookingItems = useMemo(() => {
    const rawItems = selectedFlatSlots.map((slot) => ({
      startTime: slot.startIso,
      endTime: slot.endIso,
      note: "",
      price: Number(slot.price || 0),
    }));

    return mergeContinuousBookingItems(rawItems);
  }, [selectedFlatSlots]);

  const totalPrice = useMemo(() => {
    return selectedFlatSlots.reduce((sum, slot) => sum + Number(slot.price || 0), 0);
  }, [selectedFlatSlots]);

  const totalSelectedCount = selectedFlatSlots.length;

  const smartSelectionText = useMemo(
    () => getSmartSelectionText(selectedFlatSlots),
    [selectedFlatSlots]
  );

  const heroImageUrl = useMemo(
    () => getCourtImageUrl(court?.imageUrl),
    [court?.imageUrl]
  );

  const handleSelectSlot = (slot) => {
    if (slot.status !== "AVAILABLE" || hasSlotStarted(slot)) return;

    setBookingMessage("");
    setBookingError("");

    setSelectedSlotsByDay((prev) => {
      const current = prev[selectedDayKey] || [];
      const exists = current.some((x) => x.id === slot.id);

      const nextForDay = exists
        ? current.filter((x) => x.id !== slot.id)
        : [...current, slot].sort(
            (a, b) => new Date(a.startIso).getTime() - new Date(b.startIso).getTime()
          );

      return {
        ...prev,
        [selectedDayKey]: nextForDay,
      };
    });
  };

  const handleRemoveSelectedSlot = (slotId, dayKey) => {
    setSelectedSlotsByDay((prev) => ({
      ...prev,
      [dayKey]: (prev[dayKey] || []).filter((x) => x.id !== slotId),
    }));
  };

  const clearSelectedDay = () => {
    setSelectedSlotsByDay((prev) => ({
      ...prev,
      [selectedDayKey]: [],
    }));
  };

  const clearAllSelected = () => {
    setSelectedSlotsByDay({});
  };

  const handleFormChange = (field, value) => {
    setBookingForm((prev) => ({
      ...prev,
      [field]: value,
    }));
  };

  const validateBookingForm = () => {
    if (!courtId) return "Court is missing.";
    if (!totalSelectedCount) return "Please select at least one time slot.";

    if (!isLoggedIn) {
      return "Please log in to create a booking.";
    }

    if (!bookingForm.isGuest && !bookingForm.bookedByUserId) {
      return "Missing logged-in user information.";
    }

    if (bookingForm.isGuest) {
      if (!bookingForm.guestName.trim()) return "Please enter guest name.";
      if (!bookingForm.guestPhone.trim()) return "Please enter guest phone.";
    }

    for (const item of mergedBookingItems) {
      if (!item.startTime || !item.endTime) {
        return "One or more selected slots do not have valid start/end time.";
      }
    }

    return "";
  };

  const handleContinueBooking = async () => {
    setBookingMessage("");
    setBookingError("");

    const startedSelectedCount = countStartedSlots(selectedFlatSlots);
    if (startedSelectedCount > 0) {
      setSelectedSlotsByDay((prev) => removeStartedSelectedSlots(prev));
      setBookingError(
        `${startedSelectedCount} selected slot${startedSelectedCount > 1 ? "s have" : " has"} already started. Started slots were removed. Please review and submit again.`
      );
      return;
    }

    const formError = validateBookingForm();
    if (formError) {
      setBookingError(formError);
      return;
    }

    navigate("/confirm-booking", {
      state: {
        bookingDraft: {
          court: {
            id: courtId,
            name: court?.name || "",
            address: court?.address || "",
            phone: court?.phone || "",
            email: court?.email || "",
          },
          items: mergedBookingItems.map((item) => ({
            startTime: ensureOffsetDateTime(item.startTime),
            endTime: ensureOffsetDateTime(item.endTime),
            note: item.note || "",
            price: Number(item.price || 0),
          })),
          selectedSlots: selectedFlatSlots.map((slot) => ({
            id: slot.id,
            dayKey: slot.dayKey,
            startTime: slot.startIso,
            endTime: slot.endIso,
            price: Number(slot.price || 0),
          })),
          totalPrice,
          totalSelectedCount,
          bookingForm: {
            bookedByUserId: bookingForm.bookedByUserId?.trim() || "",
            isGuest: Boolean(bookingForm.isGuest),
            guestName: bookingForm.guestName.trim(),
            guestPhone: bookingForm.guestPhone.trim(),
            note: bookingForm.note.trim(),
          },
        },
      },
    });
  };

  const handleReportCourtIssue = () => {
    if (!isLoggedIn) {
      navigate("/login");
      return;
    }

    navigate(buildReportCourtIssuePath(courtId), {
      state: {
        courtId,
        returnTo: location.pathname,
      },
    });
  };

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <button
          type="button"
          className={styles.backLink}
          onClick={() => navigate("/courts", { replace: true })}
        >
          <IconArrowLeft className={styles.backIcon} />
          <span>Back to courts</span>
        </button>

        <div
          className={styles.hero}
          aria-label="Court hero image"
          style={{
            backgroundImage: `url("${heroImageUrl}")`,
          }}
        />

        <div className={styles.layout}>
          <div className={styles.leftCol}>
            <section className={`${styles.card} ${styles.infoCard}`}>
              <h1 className={styles.title}>{court?.name || "Court detail"}</h1>

              <div className={styles.rating}>
                <IconStar className={styles.ratingStar} />
                <strong>{court?.averageRating ?? 0}</strong>
                <span>({court?.reviewCount ?? 0} reviews)</span>
              </div>

              <div className={styles.meta}>
                <div className={styles.metaRow}>
                  <IconLocation className={styles.metaIcon} />
                  <span>{court?.address || "No address"}</span>
                </div>

                <div className={styles.metaRow}>
                  <IconClock className={styles.metaIcon} />
                  <span>
                    Open {court?.openTime || "06:00"} - {court?.closeTime || "22:00"}
                  </span>
                </div>
              </div>

              <div className={styles.infoActions}>
                <button
                  type="button"
                  className={styles.reportIssueButton}
                  onClick={handleReportCourtIssue}
                >
                  Report an issue with this court
                </button>
              </div>

              {loadingCourt ? <p className={styles.desc}>Loading court detail...</p> : null}
              {errorCourt ? <p className={styles.desc}>{errorCourt}</p> : null}
              {!loadingCourt && !errorCourt ? (
                <p className={styles.desc}>{court?.description || "No description"}</p>
              ) : null}

              <div className={styles.sectionTitle}>Amenities</div>
              <div className={styles.tags}>
                {(court?.amenities || []).map((item) => (
                  <span key={item} className={styles.tag}>
                    {item}
                  </span>
                ))}
              </div>
            </section>

            <section className={`${styles.card} ${styles.scheduleCard}`}>
              <div className={styles.scheduleHeading}>Select Date &amp; Time</div>
              <div className={styles.smartHint}>{smartSelectionText}</div>

              <div className={styles.label}>Date</div>
              <div className={styles.dayTabs}>
                {days.map((day) => {
                  const active = day.key === selectedDayKey;
                  const selectedCount = (selectedSlotsByDay[day.key] || []).length;

                  return (
                    <button
                      key={day.key}
                      type="button"
                      className={`${styles.day} ${active ? styles.dayActive : ""}`}
                      onClick={() => setSelectedDayKey(day.key)}
                    >
                      <div className={styles.dayDow}>{day.dow}</div>
                      <div className={styles.dayNum}>{day.num}</div>
                      {selectedCount > 0 ? (
                        <div className={styles.dayBadge}>{selectedCount}</div>
                      ) : null}
                    </button>
                  );
                })}
              </div>

              <div className={styles.slotsHeaderRow}>
                <div className={styles.slotsTitle}>Available Time Slots</div>
                {!!selectedSlotIdsForActiveDay.length && (
                  <button type="button" className={styles.clearTextBtn} onClick={clearSelectedDay}>
                    Clear this day
                  </button>
                )}
              </div>

              {loadingSlots ? <div>Loading time slots...</div> : null}
              {errorSlots ? <div>{errorSlots}</div> : null}
              {!loadingSlots && !errorSlots && slots.length === 0 ? (
                <div>No time slots available.</div>
              ) : null}

              <div className={styles.slotGrid}>
                {slots.map((slot) => {
                  const isSelected = selectedSlotIdsForActiveDay.some((x) => x.id === slot.id);
                  const isPastAvailableSlot =
                    slot.status === "AVAILABLE" && hasSlotStarted(slot);

                  let statusKey = slot.status;

                  if (isSelected && slot.status === "AVAILABLE" && !isPastAvailableSlot) {
                    statusKey = "SELECTED";
                  } else if (slot.bookedByCurrentUser && slot.status !== "AVAILABLE") {
                    statusKey = "MY_BOOKING";
                  }

                  const meta = SLOT_STATUS_META[statusKey] || SLOT_STATUS_META.BOOKED;
                  const disabled = slot.status !== "AVAILABLE" || isPastAvailableSlot;

                  return (
                    <button
                      key={slot.id}
                      type="button"
                      className={`${styles.slot} ${isSelected ? styles.slotActive : ""} ${
                        slot.bookedByCurrentUser ? styles.slotMine : ""
                      }`}
                      onClick={() => handleSelectSlot(slot)}
                      disabled={disabled}
                    >
                      <div>
                        <div className={styles.slotTime}>
                          {formatTimeDisplay(slot.startIso) || slot.time || ""}
                        </div>

                        <div className={styles.slotSubTime}>
                          {formatTimeDisplay(slot.endIso) || slot.endTime || ""}
                        </div>

                        <div className={styles.slotPriceSmall}>
                          {formatPriceVndShort(slot.price)}
                        </div>
                      </div>

                      {!isPastAvailableSlot ? (
                        <span className={`${styles.status} ${styles[meta.cls]}`}>
                          {meta.label}
                        </span>
                      ) : null}
                    </button>
                  );
                })}
              </div>

              <div className={styles.legend}>
                  <div className={styles.legendItem}>
                    <span className={`${styles.legendPill} ${styles.available}`}>Available</span>
                    <span>Can be booked</span>
                  </div>
                  <div className={styles.legendItem}>
                    <span className={`${styles.legendPill} ${styles.booked}`}>Booked</span>
                    <span>Already booked</span>
                  </div>
                  <div className={styles.legendItem}>
                    <span className={`${styles.legendPill} ${styles.progress}`}>In Progress</span>
                    <span>Currently in use</span>
                  </div>
                  <div className={styles.legendItem}>
                    <span className={`${styles.legendPill} ${styles.mine}`}>Your booking</span>
                    <span>Booked by your account</span>
                  </div>
                </div>
            </section>
          </div>

          <aside className={`${styles.card} ${styles.bookingCard}`}>
            <div className={styles.bookingTitle}>Booking Summary</div>

            <div className={styles.summaryRow}>
              <div className={styles.summaryLabel}>Court</div>
              <div className={styles.summaryValue}>{court?.name || "--"}</div>
            </div>

            <div className={styles.summaryRow}>
              <div className={styles.summaryLabel}>Booking window</div>
              <div className={styles.summaryValueWithIcon}>
                <IconCalendar className={styles.summaryIcon} />
                <span>Today + 7 days only</span>
              </div>
            </div>

            <div className={styles.summaryRow}>
              <div className={styles.summaryLabel}>Selected slots</div>
              <div className={styles.summaryValue}>{totalSelectedCount}</div>
            </div>

            <div className={styles.summaryRow}>
              <div className={styles.summaryLabel}>Merged items to submit</div>
              <div className={styles.summaryValue}>{mergedBookingItems.length}</div>
            </div>

            <div className={`${styles.summaryRow} ${styles.summaryLastRow}`}>
              <div className={styles.summaryLabel}>Total price</div>
              <div className={styles.price}>{formatPriceVnd(totalPrice)}</div>
            </div>

            <div className={styles.selectedList}>
              {selectedFlatSlots.length === 0 ? (
                <div className={styles.emptySelection}>No slot selected yet.</div>
              ) : (
                selectedFlatSlots.map((slot) => (
                  <div key={slot.id} className={styles.selectedItem}>
                    <div>
                      <div className={styles.selectedItemTime}>
                        {`${formatDateTimeDisplay(slot.startIso)} - ${formatTimeDisplay(slot.endIso)}`}
                      </div>
                      <div className={styles.selectedItemPrice}>
                        {formatPriceVnd(slot.price)}
                      </div>
                    </div>
                    <button
                      type="button"
                      className={styles.removeChipBtn}
                      onClick={() => handleRemoveSelectedSlot(slot.id, slot.dayKey)}
                    >
                      Remove
                    </button>
                  </div>
                ))
              )}
            </div>

            {!!selectedFlatSlots.length && (
              <button type="button" className={styles.secondaryBtn} onClick={clearAllSelected}>
                Clear all
              </button>
            )}

            {isLoggedIn ? (
              <div className={styles.formBlock}>
                <div className={styles.formTitle}>Booking info</div>

                <label className={styles.checkRow}>
                  <input
                    type="checkbox"
                    checked={bookingForm.isGuest}
                    onChange={(e) => handleFormChange("isGuest", e.target.checked)}
                  />
                  <span>Book as guest</span>
                </label>

                {!bookingForm.isGuest ? (
                  <div className={styles.fieldGroup}>
                    <label className={styles.fieldLabel}>Your ID</label>

                    <div className={styles.passwordWrap}>
                      <input
                        className={`${styles.input} ${styles.readonlyInput}`}
                        type={showBookedUserId ? "text" : "password"}
                        value={bookingForm.bookedByUserId}
                        readOnly
                        autoComplete="off"
                        placeholder="Logged in user id"
                      />

                      <button
                        type="button"
                        className={styles.togglePasswordBtn}
                        onClick={() => setShowBookedUserId((prev) => !prev)}
                        disabled={!bookingForm.bookedByUserId}
                        aria-label={showBookedUserId ? "Hide user id" : "Show user id"}
                      >
                        {showBookedUserId ? "Hide" : "Show"}
                      </button>
                    </div>
                  </div>
                ) : (
                  <>
                    <div className={styles.fieldGroup}>
                      <label className={styles.fieldLabel}>Guest name</label>
                      <input
                        className={styles.input}
                        value={bookingForm.guestName}
                        onChange={(e) => handleFormChange("guestName", e.target.value)}
                        placeholder="Enter guest name"
                      />
                    </div>

                    <div className={styles.fieldGroup}>
                      <label className={styles.fieldLabel}>Guest phone</label>
                      <input
                        className={styles.input}
                        value={bookingForm.guestPhone}
                        onChange={(e) => handleFormChange("guestPhone", e.target.value)}
                        placeholder="Enter guest phone"
                      />
                    </div>
                  </>
                )}

                <div className={styles.fieldGroup}>
                  <label className={styles.fieldLabel}>Note</label>
                  <textarea
                    className={styles.textarea}
                    value={bookingForm.note}
                    onChange={(e) => handleFormChange("note", e.target.value)}
                    placeholder="Optional booking note"
                    rows={4}
                  />
                </div>
              </div>
            ) : (
              <div className={styles.formBlock}>
                <div className={styles.formTitle}>Booking info</div>
                <div className={styles.infoBox}>
                  Please log in to book slots and view your own booked slots clearly.
                </div>
              </div>
            )}

            {bookingError ? <div className={styles.errorBox}>{bookingError}</div> : null}
            {bookingMessage ? <div className={styles.successBox}>{bookingMessage}</div> : null}

              <button
                type="button"
                className={styles.bookBtn}
                onClick={() => {
                  if (!isLoggedIn) {
                    navigate("/login");
                    return;
                  }
                  handleContinueBooking();
                }}
                disabled={!totalSelectedCount}
              >
                {!isLoggedIn
                  ? "Login to book"
                  : "Continue to confirm"}
              </button>

            <div className={styles.contact}>
              <div className={styles.contactRow}>
                <IconPhone className={styles.contactIcon} />
                <span>{court?.phone || "02812345678"}</span>
              </div>
              <div className={styles.contactRow}>
                <IconMail className={styles.contactIcon} />
                <span>{court?.email || "info@courtbooking.vn"}</span>
              </div>
            </div>
          </aside>
        </div>

        <CourtReviewsSection courtId={courtId} court={court} />
      </Container>

      <CourtFooter />
    </div>
  );
}
