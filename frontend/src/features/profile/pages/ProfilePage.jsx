import { useEffect, useMemo, useState } from "react";
import { CalendarDays, Mail, Phone, Trophy, UserRound } from "lucide-react";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getMyBookings } from "../../booking/api/bookingApi";
import { getMyClubs } from "../../club/api/clubApi";
import { getEvents } from "../../event/api/eventApi";
import {
  getCurrentProfile,
  getDefaultProfilePreferences,
  getProfilePreferences,
  saveProfilePreferences,
  saveProfileSkillLevel,
} from "../api/profileApi";
import { formatVnd } from "../../../shared/utils/formatters";
import { getPrimaryRoleLabel } from "../../auth/utils/rolePermissions";
import { MembershipLoyaltySection } from "../../loyalty/components/MembershipLoyaltySection";
import { SKILL_LEVEL_OPTIONS } from "../../club/components/ClubSkillBadge";
import styles from "./ProfilePage.module.css";

function getInitials(name) {
  const safe = String(name || "").trim();
  if (!safe) return "U";
  const parts = safe.split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 1).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

function formatMemberSince(value) {
  if (!value) return "Member since recently";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "Member since recently";
  return `Member since ${date.toLocaleDateString("en-GB", { month: "short", year: "numeric" })}`;
}

function formatDateTime(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleString("en-GB", {
    day: "2-digit",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

function ActivityRow({ item }) {
  return (
    <div className={styles.activityRow}>
      <div className={styles.activityIconWrap}>
        <CalendarDays className={styles.activityIcon} />
      </div>
      <div className={styles.activityBody}>
        <div className={styles.activityTitle}>{item.title}</div>
        <div className={styles.activityMeta}>{item.meta}</div>
      </div>
      <div className={styles.activityStatus}>{item.status}</div>
    </div>
  );
}

function PreferenceToggleRow({
  title,
  description,
  checked,
  disabled,
  saving,
  onToggle,
}) {
  return (
    <div className={styles.preferenceItem}>
      <div className={styles.preferenceBody}>
        <div className={styles.preferenceTitle}>{title}</div>
        <div className={styles.preferenceText}>{description}</div>
        {saving ? <div className={styles.preferenceStatus}>Saving...</div> : null}
      </div>

      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={title}
        className={`${styles.toggle} ${checked ? styles.toggleActive : ""}`}
        onClick={onToggle}
        disabled={disabled}
      >
        <span className={styles.toggleTrack}>
          <span className={styles.toggleThumb} />
        </span>
      </button>
    </div>
  );
}

function readCurrentBalance(profile) {
  const candidateKeys = ["currentBalance", "availableBalance", "walletBalance", "balance"];

  for (const key of candidateKeys) {
    const value = profile?.[key];
    if (value === null || value === undefined || value === "") {
      continue;
    }

    const amount = Number(value);
    if (Number.isFinite(amount)) {
      return amount;
    }
  }

  return 0;
}

export function ProfilePage() {
  const [profile, setProfile] = useState(null);
  const [bookings, setBookings] = useState([]);
  const [clubs, setClubs] = useState({ managedClubs: [], joinedClubs: [] });
  const [myEvents, setMyEvents] = useState([]);
  const [preferences, setPreferences] = useState(getDefaultProfilePreferences());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [preferenceError, setPreferenceError] = useState("");
  const [savingPreferenceKey, setSavingPreferenceKey] = useState("");
  const [skillLevelDraft, setSkillLevelDraft] = useState("");
  const [savingSkillLevel, setSavingSkillLevel] = useState(false);
  const [skillLevelMessage, setSkillLevelMessage] = useState("");

  useEffect(() => {
    let cancelled = false;

    async function loadProfile() {
      setLoading(true);
      setError("");

      const [profileResult, bookingsResult, clubsResult, preferenceResult, eventsResult] = await Promise.all([
        getCurrentProfile(),
        getMyBookings("ALL"),
        getMyClubs(),
        getProfilePreferences(),
        getEvents("my"),
      ]);

      if (cancelled) return;

      if (!profileResult?.success) {
        setError(profileResult?.message || "Unable to load your profile.");
      }

      if (!cancelled && preferenceResult?.data) {
        setPreferences(preferenceResult.data);
      }

      setProfile(profileResult?.data || null);
      setSkillLevelDraft(profileResult?.data?.skillLevel || "Beginner");
      setBookings(Array.isArray(bookingsResult?.data) ? bookingsResult.data : []);
      setClubs(clubsResult?.data || { managedClubs: [], joinedClubs: [] });
      setMyEvents(Array.isArray(eventsResult?.data) ? eventsResult.data : []);
      setLoading(false);
    }

    loadProfile();
    return () => {
      cancelled = true;
    };
  }, []);

  const stats = useMemo(() => {
    const totalSpent = bookings
      .filter((item) => ["COMPLETED", "CHECKED_OUT"].includes(String(item?.status || "").toUpperCase()))
      .reduce((sum, item) => sum + Number(item?.totalPrice ?? item?.price ?? item?.finalAmount ?? 0), 0);

    return {
      totalBookings: bookings.length,
      clubsJoined: Number(clubs?.joinedClubs?.length || 0) + Number(clubs?.managedClubs?.length || 0),
      totalSpent,
    };
  }, [bookings, clubs]);

  const currentBalance = useMemo(() => readCurrentBalance(profile), [profile]);

  const recentActivity = useMemo(() => {
    return [...bookings]
      .sort((left, right) => new Date(right?.startTime || 0).getTime() - new Date(left?.startTime || 0).getTime())
      .slice(0, 3)
      .map((item) => ({
        id: item?.bookingItemId || item?.bookingOrderId || `${item?.venueName}-${item?.startTime}`,
        title: item?.venueName || item?.courtName || "Court booking",
        meta: formatDateTime(item?.startTime),
        status: String(item?.status || "PENDING").replaceAll("_", " "),
      }));
  }, [bookings]);

  const handleTogglePreference = async (key) => {
    if (!profile?.id || savingPreferenceKey) return;

    const nextPreferences = {
      ...preferences,
      [key]: !preferences[key],
    };

    setSavingPreferenceKey(key);
    setPreferenceError("");

    const result = await saveProfilePreferences(nextPreferences);

    setSavingPreferenceKey("");

    if (!result?.success) {
      setPreferenceError(result?.message || "Unable to save your preferences.");
      return;
    }

    setPreferences(result.data || nextPreferences);
  };

  const handleSaveSkillLevel = async () => {
    if (!profile?.id || savingSkillLevel) return;

    setSavingSkillLevel(true);
    setSkillLevelMessage("");

    const result = await saveProfileSkillLevel(skillLevelDraft);
    setSavingSkillLevel(false);

    if (!result?.success) {
      setSkillLevelMessage(result?.message || "Unable to update player skill level.");
      return;
    }

    setProfile(result.data || { ...profile, skillLevel: skillLevelDraft });
    setSkillLevelDraft(result.data?.skillLevel || skillLevelDraft);
    setSkillLevelMessage("Player skill level updated.");
  };

  return (
    <div className={styles.page}>
      <CourtHeader navSection="courts" />

      <main className={styles.content}>
        <div className={styles.heading}>
          <h1 className={styles.title}>My Profile</h1>
          <p className={styles.subtitle}>Manage your account information and preferences.</p>
        </div>

        {error ? <div className={styles.errorBox}>{error}</div> : null}
        {loading ? <div className={styles.stateBox}>Loading profile...</div> : null}

        {!loading && profile ? (
          <>
            <section className={styles.profileCard}>
              <div className={styles.avatar}>{getInitials(profile.fullName || profile.email)}</div>

              <div className={styles.profileBody}>
                <div className={styles.profileTop}>
                  <div>
                    <h2 className={styles.profileName}>{profile.fullName || profile.email}</h2>
                    <p className={styles.profileSince}>{formatMemberSince(profile.createdAt)}</p>
                  </div>
                </div>

                <div className={styles.profileMetaGrid}>
                  <div className={styles.metaItem}>
                    <Mail className={styles.metaIcon} />
                    <span>{profile.email || "No email provided"}</span>
                  </div>

                  {profile.phone ? (
                    <div className={styles.metaItem}>
                      <Phone className={styles.metaIcon} />
                      <span>{profile.phone}</span>
                    </div>
                  ) : null}

                  <div className={styles.metaItem}>
                    <UserRound className={styles.metaIcon} />
                    <span>{getPrimaryRoleLabel(profile.roles)}</span>
                  </div>

                  <div className={styles.metaItem}>
                    <Trophy className={styles.metaIcon} />
                    <span>Player Skill Level: {profile.skillLevel || "Not set"}</span>
                  </div>
                </div>
              </div>
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Player Skill Level</h2>
              <p className={styles.profileSince}>
                Clubs that use auto-approval by player skill compare their club requirement with this profile skill level. Player Progress below is XP-based and does not change paid membership packages.
              </p>
              <div className={styles.skillLevelEditor}>
                <div className={styles.preferenceBody}>
                  <label className={styles.preferenceTitle} htmlFor="profile-skill-level">
                    Current skill level
                  </label>
                  <div className={styles.preferenceText}>
                    Keep this accurate so club auto-approval decisions match your playing level.
                  </div>
                  {skillLevelMessage ? <div className={styles.preferenceStatus}>{skillLevelMessage}</div> : null}
                </div>
                <select
                  id="profile-skill-level"
                  className={styles.skillSelect}
                  value={skillLevelDraft}
                  onChange={(event) => {
                    setSkillLevelDraft(event.target.value);
                    setSkillLevelMessage("");
                  }}
                  disabled={savingSkillLevel}
                >
                  {SKILL_LEVEL_OPTIONS.map((option) => (
                    <option key={option} value={option}>
                      {option}
                    </option>
                  ))}
                </select>
                <button
                  type="button"
                  className={styles.skillSaveButton}
                  onClick={handleSaveSkillLevel}
                  disabled={savingSkillLevel || skillLevelDraft === profile.skillLevel}
                >
                  {savingSkillLevel ? "Saving..." : "Save"}
                </button>
              </div>
            </section>

            <section className={styles.statsGrid}>
              <article className={styles.statCard}>
                <div className={styles.statLabel}>Total Bookings</div>
                <div className={styles.statValue}>{stats.totalBookings}</div>
              </article>

              <article className={styles.statCard}>
                <div className={styles.statLabel}>Clubs Joined</div>
                <div className={`${styles.statValue} ${styles.blueText}`}>{stats.clubsJoined}</div>
              </article>

              <article className={styles.statCard}>
                <div className={styles.statLabel}>Total Spent</div>
                <div className={`${styles.statValue} ${styles.greenText}`}>{formatVnd(stats.totalSpent)}</div>
              </article>

              <article className={styles.statCard}>
                <div className={styles.statLabel}>Current Balance</div>
                <div className={`${styles.statValue} ${styles.blueText}`}>{formatVnd(currentBalance)}</div>
              </article>
            </section>

            <MembershipLoyaltySection profile={profile} bookings={bookings} events={myEvents} />

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Recent Activity</h2>
              {recentActivity.length > 0 ? (
                <div className={styles.activityList}>
                  {recentActivity.map((item) => (
                    <ActivityRow key={item.id} item={item} />
                  ))}
                </div>
              ) : (
                <div className={styles.emptyState}>No recent bookings yet.</div>
              )}
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>My Events</h2>
              {myEvents.length > 0 ? (
                <div className={styles.activityList}>
                  {myEvents.slice(0, 4).map((event) => (
                    <ActivityRow
                      key={event.id}
                      item={{
                        id: event.id,
                        title: event.title || "Event",
                        meta: formatDateTime(event.startDatetime),
                        status: String(event.status || "OPEN").replaceAll("_", " "),
                      }}
                    />
                  ))}
                </div>
              ) : (
                <div className={styles.emptyState}>No event registrations yet.</div>
              )}
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>Preferences</h2>
              {preferenceError ? <div className={styles.preferenceError}>{preferenceError}</div> : null}
              <div className={styles.preferenceList}>
                <PreferenceToggleRow
                  title="In-app notifications"
                  description="Receive booking, club, and report updates in the header inbox."
                  checked={preferences.inAppNotifications}
                  disabled={loading || Boolean(savingPreferenceKey)}
                  saving={savingPreferenceKey === "inAppNotifications"}
                  onToggle={() => handleTogglePreference("inAppNotifications")}
                />

                <PreferenceToggleRow
                  title="Email notifications"
                  description="Use email for account recovery and major activity updates."
                  checked={preferences.emailNotifications}
                  disabled={loading || Boolean(savingPreferenceKey)}
                  saving={savingPreferenceKey === "emailNotifications"}
                  onToggle={() => handleTogglePreference("emailNotifications")}
                />

                <PreferenceToggleRow
                  title="Booking updates"
                  description="Stay informed when booking status, payment, or settlement changes."
                  checked={preferences.bookingUpdates}
                  disabled={loading || Boolean(savingPreferenceKey)}
                  saving={savingPreferenceKey === "bookingUpdates"}
                  onToggle={() => handleTogglePreference("bookingUpdates")}
                />

                <PreferenceToggleRow
                  title="Club updates"
                  description="Get notified when clubs send invites, approve requests, or change schedules."
                  checked={preferences.clubUpdates}
                  disabled={loading || Boolean(savingPreferenceKey)}
                  saving={savingPreferenceKey === "clubUpdates"}
                  onToggle={() => handleTogglePreference("clubUpdates")}
                />
              </div>
            </section>
          </>
        ) : null}
      </main>

      <CourtFooter />
    </div>
  );
}
