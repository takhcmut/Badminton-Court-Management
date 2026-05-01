import { useEffect, useMemo, useState } from "react";
import { ArrowLeft, Save } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getMyOwnerCourts } from "../../court/api/ownerCourtApi";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { normalizeRoles } from "../../auth/utils/rolePermissions";
import { createEvent, getEventDetail, updateEvent } from "../api/eventApi";
import styles from "./EventPages.module.css";
import { fromDatetimeLocal, toDatetimeLocal } from "./eventViewUtils";

const EMPTY_FORM = {
  title: "",
  description: "",
  eventType: "TOURNAMENT",
  organizerType: "COURT",
  courtId: "",
  location: "",
  startDatetime: "",
  endDatetime: "",
  capacity: 20,
  registrationDeadline: "",
  visibility: "PUBLIC",
  rulesNotes: "",
};

function dateFieldError(value, label) {
  const iso = fromDatetimeLocal(value);
  if (!iso) return `${label} must be a valid date between years 2000 and 2100.`;
  return "";
}

export function EventFormPage({ mode = "create" }) {
  const { id } = useParams();
  const navigate = useNavigate();
  const isEdit = mode === "edit";
  const [form, setForm] = useState(EMPTY_FORM);
  const [courts, setCourts] = useState([]);
  const [error, setError] = useState("");
  const [fieldErrors, setFieldErrors] = useState({});
  const [currentParticipantCount, setCurrentParticipantCount] = useState(0);
  const [busy, setBusy] = useState(false);
  const { roles } = useAuthSession();
  const normalizedRoles = useMemo(() => normalizeRoles(roles), [roles]);
  const isSystemAdmin = normalizedRoles.includes("ADMIN");
  const isStaffOnly = normalizedRoles.includes("STAFF") && !isSystemAdmin;
  const canSelectManagedCourt = isSystemAdmin || courts.length > 0;
  const canCreateClubEvent = isSystemAdmin || normalizedRoles.includes("CLUB_LEADER");
  const createAllowed = isEdit || !isStaffOnly;
  const formOrganizerType = useMemo(() => {
    if (isEdit) return form.organizerType;
    if (form.organizerType === "COURT" && !canSelectManagedCourt) return "USER";
    if (form.organizerType === "CLUB" && !canCreateClubEvent) return "USER";
    return form.organizerType;
  }, [canCreateClubEvent, canSelectManagedCourt, form.organizerType, isEdit]);

  useEffect(() => {
    getMyOwnerCourts({ size: 50 }).then((res) => {
      if (res.success) setCourts(res.data?.items || []);
    });
  }, []);

  useEffect(() => {
    if (!isEdit) return;
    getEventDetail(id).then((res) => {
      if (!res.success || !res.data) {
        setError(res.message || "Could not load event");
        return;
      }
      const event = res.data;
      const participantCount = Number(event.registeredCount || 0);
      if (!event.canEdit) {
        setError("You do not have permission to edit this event");
        return;
      }
      setCurrentParticipantCount(participantCount);
      setForm({
        title: event.title || "",
        description: event.description || "",
        eventType: event.eventType || "TOURNAMENT",
        organizerType: event.organizerType || "COURT",
        courtId: event.courtId || "",
        location: event.location || "",
        startDatetime: toDatetimeLocal(event.startDatetime),
        endDatetime: toDatetimeLocal(event.endDatetime),
        capacity: event.capacity || 20,
        registrationDeadline: toDatetimeLocal(event.registrationDeadline),
        visibility: event.visibility || "PUBLIC",
        rulesNotes: event.rulesNotes || "",
      });
    });
  }, [id, isEdit]);

  const title = isEdit ? "Edit Event" : "Create Event";
  const subtitle = isEdit ? "Update event details" : "Fill in the details to create a new event";
  const buttonText = isEdit ? "Update Event" : "Create Event";

  const requiredMissing = useMemo(() => {
    return !form.title.trim()
      || !form.description.trim()
      || !form.location.trim()
      || !form.startDatetime
      || !form.endDatetime
      || !form.registrationDeadline
      || !form.capacity;
  }, [form]);

  const setField = (field, value) => {
    setForm((current) => ({ ...current, [field]: value }));
    setFieldErrors((current) => {
      if (!current[field]) return current;
      return { ...current, [field]: "" };
    });
  };

  const submit = async (event) => {
    event.preventDefault();
    setError("");
    setFieldErrors({});
    if (!isEdit && !createAllowed) {
      setError("You do not have permission to create events");
      return;
    }
    if (requiredMissing) {
      setError("Please fill in all required fields.");
      return;
    }

    const capacity = Number(form.capacity) || 0;
    if (isEdit && capacity < currentParticipantCount) {
      setFieldErrors({ capacity: "Capacity cannot be less than current participants." });
      setError("Capacity cannot be less than current participants.");
      return;
    }

    const startError = dateFieldError(form.startDatetime, "Start date");
    const endError = dateFieldError(form.endDatetime, "End date");
    const deadlineError = dateFieldError(form.registrationDeadline, "Registration deadline");
    const nextFieldErrors = {
      ...(startError ? { startDatetime: startError } : {}),
      ...(endError ? { endDatetime: endError } : {}),
      ...(deadlineError ? { registrationDeadline: deadlineError } : {}),
    };
    if (Object.keys(nextFieldErrors).length > 0) {
      setFieldErrors(nextFieldErrors);
      setError("Please use supported event dates.");
      return;
    }

    const payload = {
      ...form,
      organizerType: formOrganizerType,
      courtId: form.courtId || null,
      capacity,
      startDatetime: fromDatetimeLocal(form.startDatetime),
      endDatetime: fromDatetimeLocal(form.endDatetime),
      registrationDeadline: fromDatetimeLocal(form.registrationDeadline),
    };

    setBusy(true);
    const res = isEdit ? await updateEvent(id, payload) : await createEvent(payload);
    setBusy(false);

    if (res.success && res.data?.id) {
      navigate(`/events/${res.data.id}`);
      return;
    }
    setFieldErrors(res.fieldErrors || {});
    setError(res.message || "Could not save event");
  };

  return (
    <div className={styles.page}>
      <CourtHeader navSection="events" />
      <main className={`${styles.main} ${styles.narrowMain}`}>
        <button type="button" className={styles.backLink} onClick={() => navigate(isEdit ? `/events/${id}` : "/events")}>
          <ArrowLeft size={16} />
          Back
        </button>
        <h1 className={styles.pageTitle}>{title}</h1>
        <p className={styles.subtitle}>{subtitle}</p>

        <form className={styles.formPanel} onSubmit={submit}>
          {error || (!createAllowed && !isEdit) ? (
            <p className={styles.error}>{error || "You do not have permission to create events"}</p>
          ) : null}

          <label className={styles.field}>
            <span className={styles.label}>Event Title <span className={styles.required}>*</span></span>
            <input className={styles.input} value={form.title} onChange={(e) => setField("title", e.target.value)} placeholder="e.g. District 1 Badminton Tournament" />
            {fieldErrors.title ? <span className={styles.fieldError}>{fieldErrors.title}</span> : null}
          </label>

          <label className={styles.field}>
            <span className={styles.label}>Description <span className={styles.required}>*</span></span>
            <textarea className={styles.textarea} value={form.description} onChange={(e) => setField("description", e.target.value)} placeholder="Describe your event..." />
            {fieldErrors.description ? <span className={styles.fieldError}>{fieldErrors.description}</span> : null}
          </label>

          <div className={styles.formGrid}>
            <label className={styles.field}>
              <span className={styles.label}>Event Type</span>
              <select className={styles.select} value={form.eventType} onChange={(e) => setField("eventType", e.target.value)}>
                <option value="TOURNAMENT">Tournament</option>
                <option value="TRAINING">Training</option>
                <option value="SOCIAL">Social</option>
              </select>
              {fieldErrors.eventType ? <span className={styles.fieldError}>{fieldErrors.eventType}</span> : null}
            </label>
            <label className={styles.field}>
              <span className={styles.label}>Organizer Type</span>
              <select className={styles.select} value={formOrganizerType} onChange={(e) => setField("organizerType", e.target.value)}>
                {canSelectManagedCourt || isEdit ? <option value="COURT">Court</option> : null}
                {canCreateClubEvent || isEdit ? <option value="CLUB">Club</option> : null}
                <option value="USER">User</option>
              </select>
              {fieldErrors.organizerType ? <span className={styles.fieldError}>{fieldErrors.organizerType}</span> : null}
            </label>
          </div>

          <label className={styles.field}>
            <span className={styles.label}>Court (Optional)</span>
            <select className={styles.select} value={form.courtId} onChange={(e) => setField("courtId", e.target.value)}>
              <option value="">No court selected</option>
            {courts.map((court) => (
                <option key={court.id} value={court.id}>{court.name}</option>
              ))}
            </select>
            {!canSelectManagedCourt ? (
              <span className={styles.smallMeta}>
                Court selection is available only for courts you own or manage. Use Location for player-created events.
              </span>
            ) : null}
            {fieldErrors.courtId ? <span className={styles.fieldError}>{fieldErrors.courtId}</span> : null}
          </label>

          <label className={styles.field}>
            <span className={styles.label}>Location <span className={styles.required}>*</span></span>
            <input className={styles.input} value={form.location} onChange={(e) => setField("location", e.target.value)} placeholder="e.g. District 1, Ho Chi Minh City" />
            {fieldErrors.location ? <span className={styles.fieldError}>{fieldErrors.location}</span> : null}
          </label>

          <div className={styles.formGrid}>
            <label className={styles.field}>
              <span className={styles.label}>Start Date & Time <span className={styles.required}>*</span></span>
              <input className={styles.input} type="datetime-local" value={form.startDatetime} onChange={(e) => setField("startDatetime", e.target.value)} />
              {fieldErrors.startDatetime ? <span className={styles.fieldError}>{fieldErrors.startDatetime}</span> : null}
            </label>
            <label className={styles.field}>
              <span className={styles.label}>End Date & Time <span className={styles.required}>*</span></span>
              <input className={styles.input} type="datetime-local" value={form.endDatetime} onChange={(e) => setField("endDatetime", e.target.value)} />
              {fieldErrors.endDatetime ? <span className={styles.fieldError}>{fieldErrors.endDatetime}</span> : null}
            </label>
          </div>

          <div className={styles.formGrid}>
            <label className={styles.field}>
              <span className={styles.label}>Capacity <span className={styles.required}>*</span></span>
              <input className={styles.input} type="number" min={isEdit ? Math.max(1, currentParticipantCount) : 1} value={form.capacity} onChange={(e) => setField("capacity", e.target.value)} />
              {fieldErrors.capacity ? <span className={styles.fieldError}>{fieldErrors.capacity}</span> : null}
            </label>
            <label className={styles.field}>
              <span className={styles.label}>Registration Deadline <span className={styles.required}>*</span></span>
              <input className={styles.input} type="datetime-local" value={form.registrationDeadline} onChange={(e) => setField("registrationDeadline", e.target.value)} />
              {fieldErrors.registrationDeadline ? <span className={styles.fieldError}>{fieldErrors.registrationDeadline}</span> : null}
            </label>
          </div>

          <label className={styles.field}>
            <span className={styles.label}>Visibility</span>
            <select className={styles.select} value={form.visibility} onChange={(e) => setField("visibility", e.target.value)}>
              <option value="PUBLIC">Public</option>
              <option value="PRIVATE">Private</option>
            </select>
            {fieldErrors.visibility ? <span className={styles.fieldError}>{fieldErrors.visibility}</span> : null}
          </label>

          <label className={styles.field}>
            <span className={styles.label}>Rules & Notes (Optional)</span>
            <textarea className={styles.textarea} value={form.rulesNotes} onChange={(e) => setField("rulesNotes", e.target.value)} placeholder="Add any rules or important notes for participants..." />
            {fieldErrors.rulesNotes ? <span className={styles.fieldError}>{fieldErrors.rulesNotes}</span> : null}
          </label>

          <div className={styles.formActions}>
            <button className={styles.secondaryButton} type="button" onClick={() => navigate(isEdit ? `/events/${id}` : "/events")}>
              Cancel
            </button>
            <button className={styles.primaryButton} type="submit" disabled={busy || (!isEdit && !createAllowed)}>
              <Save size={16} />
              {buttonText}
            </button>
          </div>
        </form>
      </main>
      <CourtFooter />
    </div>
  );
}
