import { useEffect, useState } from "react";
import { ArrowLeft, CalendarDays, Mail, MapPin, Users } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { getClubImageUrl } from "../../../shared/utils/media";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getClubDetail, leaveClub, submitClubJoinRequest } from "../api/clubApi";
import { ClubSkillBadge } from "../components/ClubSkillBadge";
import styles from "./ClubDetailPage.module.css";

function MemberCard({ member }) {
  return (
    <div className={styles.memberCard}>
      <div className={styles.memberAvatar}>{member?.initials || "?"}</div>
      <div>
        <div className={styles.memberName}>{member?.fullName || member?.email || "Member"}</div>
        <div className={styles.memberRole}>{member?.roleLabel || "Member"}</div>
      </div>
    </div>
  );
}

export function ClubDetailPage() {
  const navigate = useNavigate();
  const { clubId } = useParams();
  const { loggedIn } = useAuthSession();

  const [club, setClub] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [showJoinModal, setShowJoinModal] = useState(false);
  const [joinMessage, setJoinMessage] = useState("");
  const [joinSubmitting, setJoinSubmitting] = useState(false);
  const [actionError, setActionError] = useState("");
  const [leaveSubmitting, setLeaveSubmitting] = useState(false);

  const loadClub = async () => {
    setLoading(true);
    setError("");

    const result = await getClubDetail(clubId);

    if (!result?.success) {
      setClub(null);
      setError(result?.message || "Unable to load club details.");
      setLoading(false);
      return;
    }

    setClub(result.data || null);
    setLoading(false);
  };

  useEffect(() => {
    loadClub();
  }, [clubId]);

  const permissions = club?.permissions || {};
  const ctaLabel = permissions.canManage
    ? "Manage Club"
    : permissions.pendingInvitation
    ? "Review Invite"
    : permissions.declinedInvitation
    ? "Invitation Declined"
    : permissions.pendingJoinRequest
    ? "Request Pending"
    : permissions.member
    ? "Joined"
    : "Join Club";

  const ctaEnabled =
    permissions.canManage ||
    permissions.canJoin ||
    permissions.pendingInvitation ||
    !loggedIn;

  const handleCtaClick = async () => {
    if (permissions.canManage) {
      navigate(`/clubs/${clubId}/manage`);
      return;
    }

    if (permissions.pendingInvitation) {
      navigate("/my-clubs");
      return;
    }

    if (!loggedIn) {
      navigate("/login");
      return;
    }

    if (!permissions.canJoin) return;
    setActionError("");
    setShowJoinModal(true);
  };

  const handleSubmitJoinRequest = async () => {
    setJoinSubmitting(true);
    setActionError("");

    const result = await submitClubJoinRequest(clubId, joinMessage);

    setJoinSubmitting(false);

    if (!result?.success) {
      setActionError(result?.message || "Unable to submit join request.");
      return;
    }

    setShowJoinModal(false);
    setJoinMessage("");
    await loadClub();
  };

  const handleLeaveClub = async () => {
    const confirmed = window.confirm(`Leave ${club?.name || "this club"}?`);
    if (!confirmed) return;

    setLeaveSubmitting(true);
    setActionError("");

    const result = await leaveClub(clubId);
    setLeaveSubmitting(false);

    if (!result?.success) {
      setActionError(result?.message || "Unable to leave this club.");
      return;
    }

    await loadClub();
  };

  const joinActionLabel =
    club?.joinApprovalMode === "AUTO_APPROVE_ALL" ? "Join Club" : "Send Request";
  const joinModalSubtitle =
    club?.joinApprovalMode === "AUTO_APPROVE_ALL"
      ? "This club auto-approves join requests, so you will become a member right away."
      : club?.joinApprovalMode === "AUTO_APPROVE_BY_SKILL"
        ? "If your profile skill level matches this club's requirement, you will be approved automatically."
        : "Add a short message so the club manager knows why you want to join.";

  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <Container className={styles.container}>
        <button type="button" className={styles.backLink} onClick={() => navigate("/clubs")}>
          <ArrowLeft className={styles.backIcon} />
          <span>Back to Clubs</span>
        </button>

        {loading ? <div className={styles.feedback}>Loading club...</div> : null}
        {!loading && error ? <div className={styles.feedback}>{error}</div> : null}

        {!loading && !error && club ? (
          <>
            <img
              className={styles.hero}
              src={getClubImageUrl(club.imageUrl)}
              alt={club.name || "Club banner"}
            />

            <section className={styles.infoCard}>
              <div className={styles.headerRow}>
                <div>
                  <h1 className={styles.title}>{club.name}</h1>
                  <ClubSkillBadge skillLevel={club.skillLevel} className={styles.badge} />
                </div>

                <div className={styles.headerActions}>
                  {permissions.member ? (
                    <button
                      type="button"
                      className={`${styles.ctaButton} ${styles.leaveButton}`}
                      onClick={handleLeaveClub}
                      disabled={leaveSubmitting}
                    >
                      {leaveSubmitting ? "Leaving..." : "Leave Club"}
                    </button>
                  ) : null}

                  <button
                    type="button"
                    className={`${styles.ctaButton} ${ctaEnabled ? "" : styles.ctaButtonDisabled}`}
                    onClick={handleCtaClick}
                    disabled={!ctaEnabled}
                  >
                    {ctaLabel}
                  </button>
                </div>
              </div>

              {actionError ? <div className={styles.modalError}>{actionError}</div> : null}

              <p className={styles.description}>
                {club.description || "No club description has been added yet."}
              </p>

              <div className={styles.metaGrid}>
                <div className={styles.metaItem}>
                  <MapPin className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Location</div>
                    <div className={styles.metaValue}>{club.locationText || "Location TBD"}</div>
                  </div>
                </div>

                <div className={styles.metaItem}>
                  <Users className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Members</div>
                    <div className={styles.metaValue}>{Number(club.memberCount || 0)} members</div>
                  </div>
                </div>

                <div className={styles.metaItem}>
                  <CalendarDays className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Schedule</div>
                    <div className={styles.metaValue}>{club.scheduleText || "Contact club leader"}</div>
                  </div>
                </div>

                <div className={styles.metaItem}>
                  <Mail className={styles.metaIcon} />
                  <div>
                    <div className={styles.metaLabel}>Contact</div>
                    <div className={styles.metaValue}>{club.contactInfo || "Not provided"}</div>
                  </div>
                </div>
              </div>

              <div className={styles.rulesSection}>
                <div className={styles.rulesTitle}>Club Rules</div>
                <div className={styles.rulesText}>
                  {club.clubRules || "No club rules have been added yet."}
                </div>
              </div>
            </section>

            <section className={styles.membersSection}>
              <h2 className={styles.membersTitle}>Members ({club.members?.length || 0})</h2>

              <div className={styles.membersGrid}>
                {(club.members || []).map((member) => (
                  <MemberCard key={member.userId} member={member} />
                ))}
              </div>
            </section>
          </>
        ) : null}
      </Container>

      <CourtFooter />

      {showJoinModal ? (
        <div className={styles.modalBackdrop}>
          <div className={styles.modal}>
            <div className={styles.modalTitle}>Join {club?.name}</div>
            <p className={styles.modalSubtitle}>{joinModalSubtitle}</p>

            <textarea
              className={styles.modalTextarea}
              rows={5}
              value={joinMessage}
              onChange={(event) => setJoinMessage(event.target.value)}
              placeholder="Would love to join your club. I can play on Tuesdays and Thursdays regularly."
            />

            {actionError ? <div className={styles.modalError}>{actionError}</div> : null}

            <div className={styles.modalActions}>
              <button
                type="button"
                className={styles.modalPrimary}
                onClick={handleSubmitJoinRequest}
                disabled={joinSubmitting}
              >
                {joinSubmitting ? "Submitting..." : joinActionLabel}
              </button>

              <button
                type="button"
                className={styles.modalSecondary}
                onClick={() => setShowJoinModal(false)}
                disabled={joinSubmitting}
              >
                Cancel
              </button>
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
