import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { getMyCourtAvailability, getMyOwnerCourts } from "../api/ownerCourtApi";
import { CourtFooter } from "../components/CourtFooter";
import { CourtHeader } from "../components/CourtHeader";
import { IconArrowLeft } from "../components/icons/IconArrowLeft";
import styles from "./ScheduleOverviewPage.module.css";

const SLOT_STATUS_META = {
  AVAILABLE: { label: "Available", cls: "available" },
  BOOKED: { label: "Booked", cls: "booked" },
  IN_PROGRESS: { label: "In Progress", cls: "progress" },
};

function pad2(value) {
  return String(value).padStart(2, "0");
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

function formatWeekdayShort(date) {
  return date.toLocaleDateString("en-US", { weekday: "short" });
}

function formatLongDate(date) {
  return date.toLocaleDateString("en-US", {
    weekday: "long",
    month: "long",
    day: "numeric",
    year: "numeric",
  });
}

function buildDays() {
  const today = new Date();
  return Array.from({ length: 7 }, (_, index) => {
    const d = addDays(today, index);
    return {
      key: formatDateKey(d),
      date: d,
      dow: formatWeekdayShort(d),
      num: d.getDate(),
      fullLabel: formatLongDate(d),
    };
  });
}

function formatPriceVndShort(value) {
  const n = Number(value || 0);
  if (!n) return "0k";
  return `${Math.round(n / 1000)}k`;
}

function ensureOffsetDateTime(value) {
  if (!value || typeof value !== "string") return null;

  const trimmed = value.trim();
  if (!trimmed) return null;

  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?([zZ]|[+-]\d{2}:\d{2})$/.test(trimmed)) {
    return trimmed;
  }

  if (/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}(:\d{2})?$/.test(trimmed)) {
    return `${trimmed.length === 16 ? `${trimmed}:00` : trimmed}+07:00`;
  }

  return null;
}

function getTimeTextFromIso(isoText) {
  if (!isoText) return "";
  const d = new Date(isoText);
  if (Number.isNaN(d.getTime())) return "";

  return new Intl.DateTimeFormat("en-GB", {
    timeZone: "Asia/Ho_Chi_Minh",
    hour: "2-digit",
    minute: "2-digit",
    hour12: false,
  }).format(d);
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

function normalizeCourt(item) {
  return {
    id: item?.id || "",
    name: item?.name || "Unnamed court",
  };
}

function normalizeAvailabilitySlot(slot, selectedDayKey) {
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
    id: String(slot?.id ?? `${selectedDayKey}-${slot?.time}-${slot?.endTime}`),
    startIso,
    endIso,
    time: slot?.time || getTimeTextFromIso(startIso),
    endTime: slot?.endTime || getTimeTextFromIso(endIso),
    status: slot?.status || "BOOKED",
    price: Number(slot?.price || 0),
  };
}

async function getAllMyCourts() {
  const size = 50;
  let page = 0;
  let allItems = [];
  let total = 0;
  let guard = 0;

  while (guard < 100) {
    const res = await getMyOwnerCourts({
      page,
      size,
      status: "ACTIVE",
    });

    if (!res?.success) {
      return res;
    }

    const items = Array.isArray(res?.data?.items) ? res.data.items : [];
    total = Number(res?.data?.total || 0);

    allItems = [...allItems, ...items];

    if (allItems.length >= total || items.length === 0) {
      break;
    }

    page += 1;
    guard += 1;
  }

  return {
    success: true,
    data: allItems,
  };
}

export function ScheduleOverviewPage() {
  const navigate = useNavigate();

  const [days] = useState(() => buildDays());
  const [selectedDayKey, setSelectedDayKey] = useState(() => buildDays()[0]?.key || "");

  const [courts, setCourts] = useState([]);
  const [selectedCourtId, setSelectedCourtId] = useState("");
  const [slots, setSlots] = useState([]);

  const [loadingCourts, setLoadingCourts] = useState(false);
  const [loadingSlots, setLoadingSlots] = useState(false);
  const [errorCourts, setErrorCourts] = useState("");
  const [errorSlots, setErrorSlots] = useState("");

  useEffect(() => {
    let cancelled = false;

    (async () => {
      setLoadingCourts(true);
      setErrorCourts("");

      const res = await getAllMyCourts();

      if (cancelled) return;

      if (res?.success) {
        const items = Array.isArray(res?.data) ? res.data : [];
        const normalized = items.map(normalizeCourt);

        setCourts(normalized);
        setSelectedCourtId((prev) => {
          if (prev && normalized.some((court) => court.id === prev)) {
            return prev;
          }
          return normalized[0]?.id || "";
        });
      } else {
        setCourts([]);
        setSelectedCourtId("");
        setErrorCourts(res?.message || "Failed to load your courts");
      }

      setLoadingCourts(false);
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      if (!selectedCourtId || !selectedDayKey) {
        setSlots([]);
        return;
      }

      setLoadingSlots(true);
      setErrorSlots("");

      const res = await getMyCourtAvailability(selectedCourtId, selectedDayKey);

      if (cancelled) return;

      if (res?.success) {
        const items = Array.isArray(res?.data?.slots) ? res.data.slots : [];
        setSlots(items.map((item) => normalizeAvailabilitySlot(item, selectedDayKey)));
      } else {
        setSlots([]);
        setErrorSlots(res?.message || "Failed to load schedule");
      }

      setLoadingSlots(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [selectedCourtId, selectedDayKey]);

  const selectedCourt = useMemo(
    () => courts.find((court) => court.id === selectedCourtId) || null,
    [courts, selectedCourtId]
  );

  const selectedDay = useMemo(
    () => days.find((day) => day.key === selectedDayKey) || null,
    [days, selectedDayKey]
  );

  const visibleSlots = useMemo(
    () => slots.filter((slot) => !(slot.status === "AVAILABLE" && hasSlotStarted(slot))),
    [slots]
  );

  const totalSlots = visibleSlots.length;
  const totalAvailable = visibleSlots.filter((slot) => slot.status === "AVAILABLE").length;
  const totalBooked = visibleSlots.filter((slot) => slot.status === "BOOKED").length;

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <button type="button" className={styles.backLink} onClick={() => navigate(-1)}>
          <IconArrowLeft className={styles.backIcon} />
          <span>Back to Courts</span>
        </button>

        <section className={styles.heroSection}>
          <h1 className={styles.pageTitle}>Schedule Overview</h1>
          <p className={styles.pageSubtitle}>View availability across your courts</p>
        </section>

        <section className={styles.filterCard}>
          <div className={styles.filterGrid}>
            <div className={styles.filterField}>
              <label className={styles.label}>Select Court</label>
              <select
                className={styles.select}
                value={selectedCourtId}
                onChange={(e) => setSelectedCourtId(e.target.value)}
                disabled={loadingCourts || !courts.length}
              >
                {!courts.length ? (
                  <option value="">
                    {loadingCourts ? "Loading your courts..." : "No courts found"}
                  </option>
                ) : null}

                {courts.map((court) => (
                  <option key={court.id} value={court.id}>
                    {court.name}
                  </option>
                ))}
              </select>
              {errorCourts ? <div className={styles.inlineError}>{errorCourts}</div> : null}
            </div>

            <div className={styles.filterField}>
              <label className={styles.label}>Select Date</label>
              <div className={styles.dayTabs}>
                {days.map((day) => {
                  const active = day.key === selectedDayKey;

                  return (
                    <button
                      key={day.key}
                      type="button"
                      className={`${styles.dayBtn} ${active ? styles.dayBtnActive : ""}`}
                      onClick={() => setSelectedDayKey(day.key)}
                    >
                      <span className={styles.dayDow}>{day.dow}</span>
                      <span className={styles.dayNum}>{day.num}</span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </section>

        <section className={styles.scheduleCard}>
          <div className={styles.scheduleHeader}>
            <h2 className={styles.courtName}>{selectedCourt?.name || "Court"}</h2>
            <p className={styles.dateText}>{selectedDay?.fullLabel || ""}</p>
          </div>

          {loadingSlots ? <div className={styles.stateBox}>Loading schedule...</div> : null}
          {errorSlots ? <div className={styles.stateBox}>{errorSlots}</div> : null}
          {!loadingSlots && !errorSlots && visibleSlots.length === 0 ? (
            <div className={styles.stateBox}>No slots available.</div>
          ) : null}

          <div className={styles.slotGrid}>
            {visibleSlots.map((slot) => {
              const meta = SLOT_STATUS_META[slot.status] || SLOT_STATUS_META.BOOKED;

              return (
                <div key={slot.id} className={styles.slotCard}>
                  <div className={styles.slotTime}>{slot.time || "--:--"}</div>
                  <div className={styles.slotPrice}>{formatPriceVndShort(slot.price)}</div>
                  <span className={`${styles.statusPill} ${styles[meta.cls]}`}>
                    {meta.label}
                  </span>
                </div>
              );
            })}
          </div>

          <div className={styles.divider} />

          <div className={styles.legendBlock}>
            <div className={styles.legendTitle}>Status Legend</div>

            <div className={styles.legendList}>
              <div className={styles.legendItem}>
                <span className={`${styles.legendPill} ${styles.available}`}>Available</span>
                <span className={styles.legendText}>Available for booking</span>
              </div>

              <div className={styles.legendItem}>
                <span className={`${styles.legendPill} ${styles.booked}`}>Booked</span>
                <span className={styles.legendText}>Already booked</span>
              </div>

              <div className={styles.legendItem}>
                <span className={`${styles.legendPill} ${styles.progress}`}>In Progress</span>
                <span className={styles.legendText}>Currently in use</span>
              </div>
            </div>
          </div>
        </section>

        <section className={styles.summaryGrid}>
          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Total Slots</div>
            <div className={styles.summaryValue}>{totalSlots}</div>
          </div>

          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Available</div>
            <div className={`${styles.summaryValue} ${styles.availableText}`}>{totalAvailable}</div>
          </div>

          <div className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Booked</div>
            <div className={`${styles.summaryValue} ${styles.bookedText}`}>{totalBooked}</div>
          </div>
        </section>
      </Container>

      <CourtFooter />
    </div>
  );
}
