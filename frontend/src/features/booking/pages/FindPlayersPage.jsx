import React, { useEffect, useMemo, useState } from "react";
import {
  Search,
  SlidersHorizontal,
  MapPin,
  Clock3,
  CalendarDays,
  DollarSign,
  Users,
} from "lucide-react";
import { Link } from "react-router-dom";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import {
  createPublicJoinRequest,
  getFindPlayerSessions,
} from "../api/bookingApi";

const pageTabs = [
  { key: "sessions", label: "Open Sessions" },
  { key: "players", label: "Players" },
];

function formatDate(value) {
  if (!value) return "-";
  return new Date(value).toLocaleDateString("en-GB", {
    day: "2-digit",
    month: "short",
    year: "numeric",
  });
}

function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  const s = new Date(start).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  const e = new Date(end).toLocaleTimeString("en-GB", {
    hour: "2-digit",
    minute: "2-digit",
  });
  return `${s} - ${e}`;
}

function formatPrice(value) {
  return `${Number(value || 0).toLocaleString("vi-VN")} VND`;
}

function getParticipationBadge(participation) {
  const status = (participation?.status || "").toUpperCase();

  switch (status) {
    case "PENDING":
      return {
        label: "Request Pending",
        className: "bg-amber-100 text-amber-700",
      };
    case "CONFIRMED":
      return {
        label:
          participation?.paymentStatus === "PAID"
            ? "Confirmed & Paid"
            : "Confirmed - Pay Share",
        className:
          participation?.paymentStatus === "PAID"
            ? "bg-emerald-100 text-emerald-700"
            : "bg-blue-100 text-blue-700",
      };
    case "REJECTED":
      return {
        label: "Rejected",
        className: "bg-rose-100 text-rose-700",
      };
    case "CANCELED":
      return {
        label: "Canceled",
        className: "bg-slate-200 text-slate-700",
      };
    default:
      return null;
  }
}

function FilterChip({ active, label, onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`rounded-full border px-4 py-2 text-sm font-medium transition ${
        active
          ? "border-blue-600 bg-blue-600 text-white"
          : "border-slate-200 bg-white text-slate-600 hover:border-slate-300 hover:bg-slate-50"
      }`}
    >
      {label}
    </button>
  );
}

function TabButton({ active, label, count, onClick }) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`relative pb-3 text-sm font-medium transition ${
        active ? "text-blue-600" : "text-slate-500 hover:text-slate-700"
      }`}
    >
      {label} ({count})
      {active && <span className="absolute inset-x-0 bottom-0 h-0.5 rounded-full bg-blue-600" />}
    </button>
  );
}

function SessionCard({ session, requesting, onRequestJoin }) {
  const participationBadge = getParticipationBadge(session.myParticipation);
  const requestDisabled =
    requesting ||
    !session.canRequestToJoin ||
    ["PENDING", "CONFIRMED"].includes(
      (session.myParticipation?.status || "").toUpperCase()
    );

  return (
    <article className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex items-start justify-between gap-4">
        <div className="min-w-0 flex-1">
          <h3 className="text-2xl font-semibold tracking-tight text-slate-900">
            {session.title}
          </h3>
          <div className="mt-2 flex flex-wrap items-center gap-2 text-sm text-slate-500">
            <span>by {session.hostName || "Host"}</span>
            {participationBadge ? (
              <span
                className={`rounded-md px-2 py-0.5 text-xs font-semibold ${participationBadge.className}`}
              >
                {participationBadge.label}
              </span>
            ) : null}
          </div>
        </div>

        <div className="shrink-0 text-right">
          <p className="text-sm text-slate-500">Open Slots</p>
          <p className="text-4xl font-bold leading-none text-green-600">
            {session.openSlots}
          </p>
        </div>
      </div>

      <p className="mt-5 text-base leading-7 text-slate-600">
        {session.description || "Published session looking for more players."}
      </p>

      <div className="mt-5 grid gap-4 text-sm text-slate-600 sm:grid-cols-2">
        <div className="flex items-center gap-2">
          <MapPin className="h-4 w-4 text-slate-400" />
          <span>{session.venue || "-"}</span>
        </div>
        <div className="flex items-center gap-2">
          <CalendarDays className="h-4 w-4 text-slate-400" />
          <span>{formatDate(session.startTime)}</span>
        </div>
        <div className="flex items-center gap-2">
          <Clock3 className="h-4 w-4 text-slate-400" />
          <span>{formatTimeRange(session.startTime, session.endTime)}</span>
        </div>
        <div className="flex items-center gap-2">
          <DollarSign className="h-4 w-4 text-slate-400" />
          <span>{formatPrice(session.shareAmount)}</span>
        </div>
        <div className="flex items-center gap-2">
          <Users className="h-4 w-4 text-slate-400" />
          <span>
            Confirmed {session.confirmedCount}/{session.targetPlayerCount}
          </span>
        </div>
        <div className="flex items-center gap-2">
          <Users className="h-4 w-4 text-slate-400" />
          <span>Secured {session.securedBookingCount}</span>
        </div>
      </div>

      <div className="mt-5 border-t border-slate-100 pt-4">
        <div className="flex flex-wrap items-center gap-3">
          <Link
            to={`/booking-session/${session.bookingItemId}`}
            className="inline-flex flex-1 items-center justify-center rounded-xl border border-slate-300 bg-white px-4 py-3 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
          >
            View Session
          </Link>
          <button
            type="button"
            onClick={onRequestJoin}
            disabled={requestDisabled}
            className="inline-flex flex-1 items-center justify-center rounded-xl bg-blue-600 px-4 py-3 text-sm font-semibold text-white transition hover:bg-blue-700 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {requesting ? "Sending..." : "Request to Join"}
          </button>
        </div>
      </div>
    </article>
  );
}

export default function FindPlayersPage() {
  const [activeTab, setActiveTab] = useState("sessions");
  const [searchValue, setSearchValue] = useState("");
  const [selectedDistrict, setSelectedDistrict] = useState("All");
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [requestingId, setRequestingId] = useState("");

  useEffect(() => {
    let alive = true;
    const timeoutId = window.setTimeout(async () => {
      setLoading(true);
      setError("");

      const res = await getFindPlayerSessions({
        q: searchValue || undefined,
        district: selectedDistrict !== "All" ? selectedDistrict : undefined,
        size: 24,
      });

      if (!alive) return;

      if (!res?.success) {
        setItems([]);
        setError(res?.message || "Unable to load published sessions.");
        setLoading(false);
        return;
      }

      const nextItems = Array.isArray(res?.data?.items) ? res.data.items : [];
      setItems(nextItems);
      setLoading(false);
    }, 250);

    return () => {
      alive = false;
      window.clearTimeout(timeoutId);
    };
  }, [searchValue, selectedDistrict]);

  const districtOptions = useMemo(() => {
    const dynamicDistricts = Array.from(
      new Set(items.map((item) => item?.district).filter(Boolean))
    );
    return ["All", ...dynamicDistricts];
  }, [items]);

  async function handleRequestJoin(bookingItemId) {
    try {
      setRequestingId(bookingItemId);
      const res = await createPublicJoinRequest(bookingItemId, {});

      if (!res?.success) {
        throw new Error(res?.message || "Unable to send join request.");
      }

      const refresh = await getFindPlayerSessions({
        q: searchValue || undefined,
        district: selectedDistrict !== "All" ? selectedDistrict : undefined,
        size: 24,
      });

      if (refresh?.success) {
        setItems(Array.isArray(refresh?.data?.items) ? refresh.data.items : []);
      }
    } catch (err) {
      window.alert(err.message || "Unable to send join request.");
    } finally {
      setRequestingId("");
    }
  }

  const sessionCount = items.length;

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <CourtHeader />

      <main className="mx-auto w-full max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
        <section className="rounded-3xl bg-white p-6 shadow-sm ring-1 ring-slate-200 sm:p-8">
          <div className="flex flex-col gap-2">
            <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
              Find Players
            </h1>
            <p className="text-sm text-slate-500 sm:text-base">
              Discover published sessions and request to join.
            </p>
          </div>

          <div className="mt-7 border-b border-slate-200">
            <div className="flex items-center gap-8">
              {pageTabs.map((tab) => (
                <TabButton
                  key={tab.key}
                  active={activeTab === tab.key}
                  label={tab.label}
                  count={tab.key === "sessions" ? sessionCount : 0}
                  onClick={() => setActiveTab(tab.key)}
                />
              ))}
            </div>
          </div>

          <div className="mt-5 flex flex-col gap-3 sm:flex-row">
            <label className="relative flex-1">
              <Search className="pointer-events-none absolute left-4 top-1/2 h-5 w-5 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={searchValue}
                onChange={(e) => setSearchValue(e.target.value)}
                placeholder="Search sessions..."
                className="h-12 w-full rounded-xl border border-slate-200 bg-white pl-11 pr-4 text-sm outline-none transition placeholder:text-slate-400 focus:border-blue-500 focus:ring-4 focus:ring-blue-100"
              />
            </label>

            <button
              type="button"
              className="inline-flex h-12 items-center justify-center gap-2 rounded-xl border border-slate-200 bg-white px-4 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
            >
              <SlidersHorizontal className="h-4 w-4" />
              Filters
            </button>
          </div>

          <section className="mt-5 rounded-2xl border border-slate-200 p-5 sm:p-6">
            <h2 className="text-lg font-semibold text-slate-900">District</h2>
            <div className="mt-5 flex flex-wrap gap-3">
              {districtOptions.map((item) => (
                <FilterChip
                  key={item}
                  label={item}
                  active={selectedDistrict === item}
                  onClick={() => setSelectedDistrict(item)}
                />
              ))}
            </div>
          </section>

          <section className="mt-6 space-y-5">
            {activeTab === "sessions" ? (
              loading ? (
                <div className="rounded-2xl border border-slate-200 bg-white px-6 py-12 text-center text-slate-500">
                  Loading published sessions...
                </div>
              ) : error ? (
                <div className="rounded-2xl border border-red-200 bg-red-50 px-6 py-12 text-center text-red-700">
                  {error}
                </div>
              ) : items.length > 0 ? (
                items.map((session) => (
                  <SessionCard
                    key={session.bookingItemId}
                    session={session}
                    requesting={requestingId === session.bookingItemId}
                    onRequestJoin={() => handleRequestJoin(session.bookingItemId)}
                  />
                ))
              ) : (
                <div className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
                  <p className="text-base font-medium text-slate-700">
                    No published sessions found
                  </p>
                  <p className="mt-2 text-sm text-slate-500">
                    Try changing the filters or search keyword.
                  </p>
                </div>
              )
            ) : (
              <div className="rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
                <p className="text-base font-medium text-slate-700">
                  Player directory is not part of this feature update
                </p>
                <p className="mt-2 text-sm text-slate-500">
                  This release focuses on published sessions and join requests.
                </p>
              </div>
            )}
          </section>
        </section>
      </main>

      <CourtFooter />
    </div>
  );
}
