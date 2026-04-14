import React, { useCallback, useEffect, useMemo, useState } from "react";
import { AlertCircle, CalendarDays, Clock3, Info, Lock, MapPin, Save, Search, UserPlus, Users, Wallet, X } from "lucide-react";
import { Link, useNavigate, useParams } from "react-router-dom";
import { CourtHeader } from "../../court/components/CourtHeader";
import { CourtFooter } from "../../court/components/CourtFooter";
import {
  confirmBookingParticipation,
  createBookingInvite,
  createParticipationSharePaymentUrl,
  createPublicJoinRequest,
  getBookingSessionDetails,
  publishBookingSession,
  rejectBookingParticipation,
  cancelBookingParticipation,
  respondBookingInvite,
  searchUsers,
  selfCancelBookingParticipation,
  unpublishBookingSession,
  updateBookingItemPlayerConfig,
} from "../api/bookingApi";

const PLAYER_OPTIONS = [2, 4, 6, 8];

function formatDate(v) {
  if (!v) return "-";
  return new Date(v).toLocaleDateString("en-GB", { weekday: "long", day: "2-digit", month: "long", year: "numeric" });
}
function formatDateTime(v) {
  if (!v) return "-";
  return new Date(v).toLocaleString("en-GB");
}
function formatTimeRange(start, end) {
  if (!start || !end) return "-";
  const s = new Date(start).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
  const e = new Date(end).toLocaleTimeString("en-GB", { hour: "2-digit", minute: "2-digit" });
  return `${s} - ${e}`;
}
function formatPrice(v) {
  return `${Number(v || 0).toLocaleString("vi-VN")} VND`;
}
function getInitial(name, email) {
  return (name || email || "U").trim().charAt(0).toUpperCase();
}
function badgeClass(kind, value) {
  const key = String(value || "").toUpperCase();
  const table = {
    status: { PENDING: "bg-amber-100 text-amber-700", CONFIRMED: "bg-emerald-100 text-emerald-700", REJECTED: "bg-rose-100 text-rose-700", CANCELED: "bg-slate-200 text-slate-700" },
    payment: { PAID: "bg-emerald-100 text-emerald-700", PENDING: "bg-blue-100 text-blue-700", FAILED: "bg-rose-100 text-rose-700", CANCELLED: "bg-slate-200 text-slate-700", CANCELED: "bg-slate-200 text-slate-700", UNPAID: "bg-amber-100 text-amber-700" },
    source: { HOST_INVITED: "bg-blue-100 text-blue-700", PUBLIC_JOIN: "bg-fuchsia-100 text-fuchsia-700", HOST: "bg-emerald-100 text-emerald-700" },
  };
  return table[kind]?.[key] || "bg-slate-100 text-slate-700";
}
function Chip({ kind, value }) {
  return <span className={`rounded-full px-2.5 py-1 text-xs font-semibold ${badgeClass(kind, value)}`}>{value || "UNKNOWN"}</span>;
}

export default function SessionDetailsPage() {
  const { bookingItemId } = useParams();
  const navigate = useNavigate();
  const [loading, setLoading] = useState(true);
  const [savingConfig, setSavingConfig] = useState(false);
  const [sendingInvite, setSendingInvite] = useState(false);
  const [error, setError] = useState("");
  const [session, setSession] = useState(null);
  const [selectedPlayerCount, setSelectedPlayerCount] = useState(4);
  const [actionKey, setActionKey] = useState("");
  const [filterKey, setFilterKey] = useState("ALL");
  const [isInviteModalOpen, setIsInviteModalOpen] = useState(false);
  const [inviteKeyword, setInviteKeyword] = useState("");
  const [inviteResults, setInviteResults] = useState([]);
  const [selectedInvitee, setSelectedInvitee] = useState(null);
  const [inviteMessage, setInviteMessage] = useState("");
  const [searchingUsers, setSearchingUsers] = useState(false);

  const loadSession = useCallback(async () => {
    try {
      setLoading(true);
      setError("");
      const res = await getBookingSessionDetails(bookingItemId);
      if (!res?.success || !res?.data) throw new Error(res?.message || "Unable to load session details.");
      setSession(res.data);
      setSelectedPlayerCount(res.data.targetPlayerCount || 4);
    } catch (err) {
      setError(err.message || "Unable to load session details.");
      setSession(null);
    } finally {
      setLoading(false);
    }
  }, [bookingItemId]);

  useEffect(() => {
    loadSession();
  }, [loadSession]);

  useEffect(() => {
    if (!isInviteModalOpen) return;
    const keyword = inviteKeyword.trim();
    if (keyword.length < 2 || selectedInvitee) {
      setInviteResults([]);
      setSearchingUsers(false);
      return;
    }
    const timeoutId = window.setTimeout(async () => {
      try {
        setSearchingUsers(true);
        const res = await searchUsers(keyword);
        const items = Array.isArray(res?.data?.items) ? res.data.items : Array.isArray(res?.data) ? res.data : [];
        setInviteResults(res?.success ? items : []);
      } finally {
        setSearchingUsers(false);
      }
    }, 350);
    return () => window.clearTimeout(timeoutId);
  }, [inviteKeyword, isInviteModalOpen, selectedInvitee]);

  const canManage = Boolean(session?.canManage);
  const currentParticipation = session?.currentUserParticipation || null;
  const roster = Array.isArray(session?.roster) ? session.roster : [];
  const participations = Array.isArray(session?.participations) ? session.participations : [];
  const filteredParticipations = useMemo(() => participations.filter((item) => {
    if (filterKey === "ALL") return true;
    if (filterKey === "HOST_INVITED" || filterKey === "PUBLIC_JOIN") return item.source === filterKey;
    return item.status === filterKey;
  }), [participations, filterKey]);

  async function runAction(key, work) {
    try {
      setActionKey(key);
      await work();
      await loadSession();
    } catch (err) {
      window.alert(err.message || "Action failed.");
    } finally {
      setActionKey("");
    }
  }

  async function savePlayerConfig(lockPlayerCount) {
    try {
      setSavingConfig(true);
      const res = await updateBookingItemPlayerConfig(bookingItemId, { targetPlayerCount: selectedPlayerCount, lockPlayerCount });
      if (!res?.success) throw new Error(res?.message || "Unable to update player config.");
      await loadSession();
    } catch (err) {
      window.alert(err.message || "Unable to update player config.");
    } finally {
      setSavingConfig(false);
    }
  }

  async function sendInvite() {
    try {
      if (!selectedInvitee?.id) throw new Error("Please select a player.");
      setSendingInvite(true);
      const res = await createBookingInvite(bookingItemId, { invitedUserId: selectedInvitee.id, message: inviteMessage.trim() || null });
      if (!res?.success) throw new Error(res?.message || "Unable to send invite.");
      setInviteKeyword("");
      setInviteResults([]);
      setSelectedInvitee(null);
      setInviteMessage("");
      setIsInviteModalOpen(false);
      await loadSession();
    } catch (err) {
      window.alert(err.message || "Unable to send invite.");
    } finally {
      setSendingInvite(false);
    }
  }

  async function togglePublish() {
    await runAction("publish-toggle", async () => {
      const api = session?.isPublished ? unpublishBookingSession : publishBookingSession;
      const res = await api(bookingItemId);
      if (!res?.success) throw new Error(res?.message || "Unable to update publish state.");
    });
  }

  async function requestJoin() {
    await runAction("join-request", async () => {
      const res = await createPublicJoinRequest(bookingItemId, {});
      if (!res?.success) throw new Error(res?.message || "Unable to send join request.");
    });
  }

  async function participationAction(type, participationId) {
    const map = {
      confirm: () => confirmBookingParticipation(participationId),
      reject: () => rejectBookingParticipation(participationId, "Rejected by host"),
      cancel: () => cancelBookingParticipation(participationId, "Cancelled by host"),
      selfCancel: () => selfCancelBookingParticipation(participationId, "Cancelled by participant"),
    };
    await runAction(`${type}-${participationId}`, async () => {
      const res = await map[type]();
      if (!res?.success) throw new Error(res?.message || "Unable to update participation.");
    });
  }

  async function respondToCurrentInvite(action) {
    if (!currentParticipation?.participationId) return;
    await runAction(`${action}-${currentParticipation.participationId}`, async () => {
      const res = await respondBookingInvite(currentParticipation.participationId, action);
      if (!res?.success) throw new Error(res?.message || "Unable to respond to invite.");
    });
  }

  async function payShare() {
    if (!currentParticipation?.participationId) return;
    await runAction(`pay-${currentParticipation.participationId}`, async () => {
      const res = await createParticipationSharePaymentUrl(currentParticipation.participationId);
      if (!res?.success || !res?.data?.paymentUrl) throw new Error(res?.message || "Unable to create share payment.");
      window.location.replace(res.data.paymentUrl);
    });
  }

  function closeInviteModal() {
    if (sendingInvite) return;
    setIsInviteModalOpen(false);
    setInviteKeyword("");
    setInviteResults([]);
    setSelectedInvitee(null);
    setInviteMessage("");
    setSearchingUsers(false);
  }

  if (loading) return <PageShell><Card>Loading session details...</Card></PageShell>;
  if (error || !session) return <PageShell><Card tone="error">{error || "Session not found."}</Card><BackButton navigate={navigate} /></PageShell>;

  const selfCancelLabel = currentParticipation?.source === "HOST_INVITED"
    ? "Cancel Participation"
    : "Cancel Request";

  const meta = [
    { icon: MapPin, label: "Venue", value: session.venueName || "-" },
    { icon: CalendarDays, label: "Date", value: formatDate(session.startTime) },
    { icon: Clock3, label: "Time", value: formatTimeRange(session.startTime, session.endTime) },
    { icon: Wallet, label: "Share Amount", value: session.shareAmount ? formatPrice(session.shareAmount) : "Not set" },
    { icon: Users, label: "Confirmed", value: `${session.confirmedCount || 0}/${session.targetPlayerCount || 0}` },
    { icon: Info, label: "Secured Booking", value: `${session.securedBookingCount || 0} paid seat(s)` },
  ];

  return (
    <PageShell>
      <div className="mb-6">
        <Link to="/my-bookings" className="mb-4 inline-flex items-center gap-2 text-sm font-medium text-slate-500 hover:text-slate-700"><span aria-hidden="true">←</span><span>Back to My Bookings</span></Link>
        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between">
          <div><h1 className="text-3xl font-semibold tracking-tight text-slate-900">Session Details</h1><p className="mt-2 text-sm text-slate-500">Manage publication, participants, and payment readiness.</p></div>
          <div className="flex flex-wrap items-center gap-2">
            <span className={`inline-flex rounded-full px-3 py-1 text-sm font-medium ${session.isPublished ? "bg-emerald-100 text-emerald-700" : "bg-slate-200 text-slate-700"}`}>{session.isPublished ? "Published to Find Player" : "Not Published"}</span>
            {canManage ? <button type="button" onClick={togglePublish} disabled={actionKey === "publish-toggle"} className="rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-60">{actionKey === "publish-toggle" ? "Saving..." : session.isPublished ? "Unpublish" : "Publish to Find Player"}</button> : null}
          </div>
        </div>
      </div>

      <Card>
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-3">
          {meta.map((item) => <Meta key={item.label} {...item} />)}
        </div>
        <div className="my-6 h-px bg-slate-200" />
        <p className="text-sm text-slate-500">Description</p>
        <p className="mt-2 text-base text-slate-800">{session.description || "No description."}</p>
      </Card>

      {canManage ? (
        <Card className="mt-6">
          <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
            <h2 className="text-2xl font-semibold text-slate-900">Player Configuration</h2>
            <button type="button" onClick={() => setIsInviteModalOpen(true)} disabled={!session.playerCountLocked} className="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60"><UserPlus className="h-4 w-4" />Invite Player</button>
          </div>
          <div className="mt-4 flex flex-wrap gap-3">{PLAYER_OPTIONS.map((value) => <button key={value} type="button" onClick={() => setSelectedPlayerCount(value)} disabled={session.playerCountLocked || savingConfig} className={`rounded-xl border px-4 py-2 text-sm font-medium ${selectedPlayerCount === value ? "border-blue-600 bg-blue-600 text-white" : "border-slate-300 bg-white text-slate-700"} disabled:opacity-50`}>{value}</button>)}</div>
          <div className="mt-4 flex flex-wrap gap-3">
            <button type="button" onClick={() => savePlayerConfig(false)} disabled={session.playerCountLocked || savingConfig} className="inline-flex items-center gap-2 rounded-xl border border-slate-300 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 disabled:opacity-50"><Save className="h-4 w-4" />Save Count</button>
            <button type="button" onClick={() => savePlayerConfig(true)} disabled={session.playerCountLocked || savingConfig} className="inline-flex items-center gap-2 rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-50"><Lock className="h-4 w-4" />Lock Player Count</button>
          </div>
          {!session.playerCountLocked ? <p className="mt-3 text-sm text-amber-600">Lock the player count before publishing or inviting more players.</p> : null}
        </Card>
      ) : null}

      {currentParticipation ? (
        <Card className="mt-6">
          <h2 className="text-2xl font-semibold text-slate-900">Your Participation</h2>
          <div className="mt-4 flex flex-wrap gap-2"><Chip kind="source" value={currentParticipation.source} /><Chip kind="status" value={currentParticipation.status} /><Chip kind="payment" value={currentParticipation.paymentStatus || "UNPAID"} /></div>
          {currentParticipation.paymentDueAt ? <p className="mt-3 text-sm text-slate-500">Payment deadline: {formatDateTime(currentParticipation.paymentDueAt)}</p> : null}
          <div className="mt-4 flex flex-wrap gap-3">
            {currentParticipation.canAcceptInvite ? <button type="button" onClick={() => respondToCurrentInvite("ACCEPT")} disabled={actionKey === `ACCEPT-${currentParticipation.participationId}`} className="rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60">Accept Invitation</button> : null}
            {currentParticipation.canSelfReject ? <button type="button" onClick={() => respondToCurrentInvite("DECLINE")} disabled={actionKey === `DECLINE-${currentParticipation.participationId}`} className="rounded-xl border border-rose-200 bg-white px-4 py-2.5 text-sm font-semibold text-rose-600 disabled:opacity-60">Reject Invitation</button> : null}
            {currentParticipation.canSelfCancel ? <button type="button" onClick={() => participationAction("selfCancel", currentParticipation.participationId)} disabled={actionKey === `selfCancel-${currentParticipation.participationId}`} className="rounded-xl border border-rose-200 bg-white px-4 py-2.5 text-sm font-semibold text-rose-600 disabled:opacity-60">{selfCancelLabel}</button> : null}
            {currentParticipation.canPayShare ? <button type="button" onClick={payShare} disabled={actionKey === `pay-${currentParticipation.participationId}`} className="rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60">Pay Share</button> : null}
          </div>
        </Card>
      ) : null}

      {!canManage && session.canRequestToJoin ? <Card className="mt-6 border-blue-200 bg-blue-50"><div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between"><div><h2 className="text-xl font-semibold text-blue-800">Interested in joining?</h2><p className="mt-1 text-sm text-blue-700">Send a request to the host. Final capacity is enforced by the backend when requests are confirmed.</p></div><button type="button" onClick={requestJoin} disabled={actionKey === "join-request"} className="rounded-xl bg-blue-600 px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60">{actionKey === "join-request" ? "Sending..." : "Request to Join"}</button></div></Card> : null}

      <Card className="mt-6">
        <h2 className="text-2xl font-semibold text-slate-900">Confirmed Roster</h2>
        <div className="mt-5 space-y-4">{roster.length ? roster.map((row, index) => <RosterRow key={row.participationId || row.userId || index} row={row} />) : <Empty>No confirmed participants yet.</Empty>}</div>
      </Card>

      <Card className="mt-6">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div><h2 className="text-2xl font-semibold text-slate-900">Requests & Invitations</h2><p className="mt-1 text-sm text-slate-500">Host-invited and public-join participants are managed here together.</p></div>
          <div className="flex flex-wrap gap-2">{["ALL", "HOST_INVITED", "PUBLIC_JOIN", "PENDING", "CONFIRMED"].map((key) => <button key={key} type="button" onClick={() => setFilterKey(key)} className={`rounded-full border px-4 py-2 text-sm font-medium ${filterKey === key ? "border-blue-600 bg-blue-600 text-white" : "border-slate-300 bg-white text-slate-700"}`}>{key.replaceAll("_", " ")}</button>)}</div>
        </div>
        <div className="mt-5 space-y-4">{filteredParticipations.length ? filteredParticipations.map((row) => <ParticipationRow key={row.participationId} row={row} actionKey={actionKey} onAction={participationAction} />) : <Empty>No participation records found for this filter.</Empty>}</div>
      </Card>

      {isInviteModalOpen ? <InviteModal closeInviteModal={closeInviteModal} sendingInvite={sendingInvite} inviteKeyword={inviteKeyword} setInviteKeyword={setInviteKeyword} selectedInvitee={selectedInvitee} setSelectedInvitee={setSelectedInvitee} inviteResults={inviteResults} searchingUsers={searchingUsers} inviteMessage={inviteMessage} setInviteMessage={setInviteMessage} sendInvite={sendInvite} /> : null}
    </PageShell>
  );
}

function PageShell({ children }) {
  return <div className="min-h-screen bg-slate-50 text-slate-900"><CourtHeader /><main className="mx-auto w-full max-w-6xl px-4 py-6 sm:px-6 lg:px-8">{children}</main><CourtFooter /></div>;
}
function Card({ children, className = "", tone }) {
  const base = tone === "error" ? "border-red-200 bg-red-50 text-red-700" : "border-slate-200 bg-white";
  return <section className={`rounded-2xl border p-5 shadow-sm sm:p-6 ${base} ${className}`}>{children}</section>;
}
function BackButton({ navigate }) {
  return <div className="mt-4"><button type="button" onClick={() => navigate("/my-bookings")} className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700">Back to My Bookings</button></div>;
}
function Meta({ icon: Icon, label, value }) {
  return <div className="flex items-start gap-3 rounded-2xl bg-slate-50 p-4"><div className="mt-0.5 rounded-lg bg-white p-2 text-slate-500 shadow-sm"><Icon className="h-5 w-5" /></div><div><p className="text-sm text-slate-500">{label}</p><p className="mt-1 text-lg font-medium text-slate-900">{value}</p></div></div>;
}
function Empty({ children }) {
  return <div className="rounded-2xl border border-dashed border-slate-300 bg-white p-6 text-center text-slate-500">{children}</div>;
}
function RosterRow({ row }) {
  return <div className="flex items-center justify-between rounded-2xl bg-slate-50 px-4 py-4 sm:px-5"><div className="flex min-w-0 items-center gap-4"><div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-blue-100 text-lg font-semibold text-blue-600">{getInitial(row.fullName, row.email)}</div><div className="min-w-0"><div className="flex flex-wrap items-center gap-2"><p className="truncate text-base font-semibold text-slate-900">{row.fullName || "Unnamed User"}</p><Chip kind="source" value={row.source} /><Chip kind="payment" value={row.paymentStatus || "UNPAID"} /></div><p className="truncate text-sm text-slate-500">{row.email || row.phone || "No contact info"}</p></div></div></div>;
}
function ParticipationRow({ row, actionKey, onAction }) {
  const keyBase = row.participationId;
  return <div className="rounded-2xl bg-slate-50 px-4 py-4 sm:px-5"><div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between"><div className="flex min-w-0 items-start gap-4"><div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-full bg-blue-100 text-lg font-semibold text-blue-600">{getInitial(row.fullName, row.email)}</div><div className="min-w-0"><div className="flex flex-wrap items-center gap-2"><p className="truncate text-base font-semibold text-slate-900">{row.fullName || "Player"}</p><Chip kind="source" value={row.source} /><Chip kind="status" value={row.status} /><Chip kind="payment" value={row.paymentStatus || "UNPAID"} /></div><p className="mt-1 truncate text-sm text-slate-500">{row.email || row.phone || "No contact info"}</p>{row.message ? <p className="mt-2 text-sm text-slate-600">{row.message}</p> : null}{row.paymentDueAt ? <p className="mt-2 text-xs font-medium text-slate-500">Payment due: {formatDateTime(row.paymentDueAt)}</p> : null}</div></div><div className="flex flex-wrap gap-2">{row.canConfirm ? <button type="button" onClick={() => onAction("confirm", keyBase)} disabled={actionKey === `confirm-${keyBase}`} className="rounded-xl bg-emerald-600 px-3 py-2 text-sm font-semibold text-white disabled:opacity-60">Confirm</button> : null}{row.canReject ? <button type="button" onClick={() => onAction("reject", keyBase)} disabled={actionKey === `reject-${keyBase}`} className="rounded-xl border border-rose-200 bg-white px-3 py-2 text-sm font-semibold text-rose-600 disabled:opacity-60">Reject</button> : null}{row.canCancel ? <button type="button" onClick={() => onAction("cancel", keyBase)} disabled={actionKey === `cancel-${keyBase}`} className="rounded-xl border border-slate-300 bg-white px-3 py-2 text-sm font-semibold text-slate-700 disabled:opacity-60">Cancel</button> : null}</div></div></div>;
}
function InviteModal(props) {
  const { closeInviteModal, sendingInvite, inviteKeyword, setInviteKeyword, selectedInvitee, setSelectedInvitee, inviteResults, searchingUsers, inviteMessage, setInviteMessage, sendInvite } = props;
  return <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/40 px-4"><div className="w-full max-w-md rounded-3xl bg-white p-6 shadow-2xl sm:p-7"><div className="flex items-start justify-between gap-4"><div><h3 className="text-2xl font-semibold text-slate-900">Invite Player</h3><p className="mt-1 text-sm text-slate-500">Search registered players and create a host invitation.</p></div><button type="button" className="rounded-lg p-1 text-slate-400 hover:bg-slate-100 hover:text-slate-600" onClick={closeInviteModal} aria-label="Close invite modal"><X className="h-6 w-6" /></button></div><div className="mt-6"><label className="text-sm font-medium text-slate-600">Search player</label><div className="relative mt-3"><Search className="pointer-events-none absolute left-4 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" /><input type="text" value={inviteKeyword} onChange={(e) => { setSelectedInvitee(null); setInviteKeyword(e.target.value); }} placeholder="Type name, email, or phone" className="w-full rounded-2xl border border-slate-300 py-3 pl-11 pr-4 text-base text-slate-900 outline-none focus:border-blue-500 focus:ring-4 focus:ring-blue-100" /></div><div className="mt-3 max-h-64 space-y-2 overflow-y-auto">{selectedInvitee ? <div className="rounded-2xl border border-blue-200 bg-blue-50 p-4"><p className="text-sm font-semibold text-blue-700">Selected player</p><p className="mt-2 truncate text-base font-semibold text-slate-900">{selectedInvitee.fullName || "Unnamed User"}</p><p className="truncate text-sm text-slate-500">{selectedInvitee.email || selectedInvitee.phone || "-"}</p></div> : inviteKeyword.trim().length < 2 ? <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-4 text-sm text-slate-500">Enter at least 2 characters to search.</div> : searchingUsers ? <div className="rounded-2xl border border-slate-200 bg-slate-50 p-4 text-sm text-slate-500">Searching players...</div> : inviteResults.length ? inviteResults.map((user) => <button key={user.id} type="button" onClick={() => setSelectedInvitee(user)} className="block w-full rounded-2xl border border-slate-200 bg-white px-4 py-3 text-left hover:border-blue-300 hover:bg-blue-50"><p className="text-base font-medium text-slate-900">{user.fullName || "Unnamed User"}</p><p className="mt-1 text-sm text-slate-500">{user.email || "-"}</p>{user.phone ? <p className="text-sm text-slate-500">{user.phone}</p> : null}</button>) : <div className="rounded-2xl border border-dashed border-slate-300 bg-slate-50 p-4 text-sm text-slate-500"><div className="flex items-start gap-2"><AlertCircle className="mt-0.5 h-4 w-4 shrink-0" /><span>No matching users found.</span></div></div>}</div></div><div className="mt-4"><label className="text-sm font-medium text-slate-600">Message</label><textarea value={inviteMessage} onChange={(e) => setInviteMessage(e.target.value)} placeholder="Optional invitation message" rows={4} className="mt-3 w-full rounded-2xl border border-slate-300 px-4 py-3 text-base text-slate-900 outline-none focus:border-blue-500 focus:ring-4 focus:ring-blue-100" /></div><div className="mt-6 flex flex-col gap-3 sm:flex-row"><button type="button" disabled={sendingInvite || !selectedInvitee} onClick={sendInvite} className="inline-flex flex-1 items-center justify-center rounded-2xl bg-blue-600 px-5 py-3.5 text-lg font-medium text-white disabled:opacity-60">{sendingInvite ? "Sending..." : "Send Invite"}</button><button type="button" className="inline-flex items-center justify-center rounded-2xl border border-slate-300 bg-white px-5 py-3.5 text-lg font-medium text-slate-700" onClick={closeInviteModal}>Cancel</button></div></div></div>;
}
