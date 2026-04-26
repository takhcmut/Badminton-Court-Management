import { useEffect, useState } from "react";
import { Check, Eye, MapPin, Pencil, Settings, Users, X } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { acceptClubInvitation, declineClubInvitation, getMyClubs } from "../api/clubApi";
import { ClubSkillBadge } from "../components/ClubSkillBadge";
import styles from "./MyClubsPage.module.css";

function ClubRowCard({ club, actions }) {
  const location = [club?.district, club?.city].filter(Boolean).join(", ");

  return (
    <div className={styles.clubRowCard}>
      <div className={styles.clubInfo}>
        <div className={styles.clubName}>{club?.name}</div>
        <div className={styles.clubDescription}>
          {club?.description || "No description available for this club."}
        </div>

        <div className={styles.clubMeta}>
          <span className={styles.metaItem}>
            <MapPin className={styles.metaIcon} />
            <span>{location || "Location TBD"}</span>
          </span>

          <span className={styles.metaItem}>
            <Users className={styles.metaIcon} />
            <span>{Number(club?.memberCount || 0)} members</span>
          </span>

          <ClubSkillBadge skillLevel={club?.skillLevel} />
        </div>
      </div>

      <div className={styles.clubActions}>{actions}</div>
    </div>
  );
}

function InvitationRowCard({ invitation, actions }) {
  const location = [invitation?.district, invitation?.city].filter(Boolean).join(", ");
  const inviter = invitation?.invitedByName || invitation?.invitedByEmail || "club manager";

  return (
    <div className={styles.clubRowCard}>
      <div className={styles.clubInfo}>
        <div className={styles.clubName}>{invitation?.clubName}</div>
        <div className={styles.clubDescription}>
          Invited by {inviter}
          {invitation?.invitedAtLabel ? ` on ${invitation.invitedAtLabel}` : ""}.
        </div>

        <div className={styles.clubMeta}>
          <span className={styles.metaItem}>
            <MapPin className={styles.metaIcon} />
            <span>{location || "Location TBD"}</span>
          </span>
        </div>
      </div>

      <div className={styles.clubActions}>{actions}</div>
    </div>
  );
}

export function MyClubsPage() {
  const navigate = useNavigate();

  const [data, setData] = useState({
    managedClubs: [],
    joinedClubs: [],
    pendingInvitations: [],
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");

  const loadMyClubs = async () => {
    setLoading(true);
    setError("");

    const result = await getMyClubs();

    if (!result?.success) {
      setData({ managedClubs: [], joinedClubs: [], pendingInvitations: [] });
      setError(result?.message || "Unable to load your clubs.");
      setLoading(false);
      return;
    }

    setData(result.data || { managedClubs: [], joinedClubs: [], pendingInvitations: [] });
    setLoading(false);
  };

  useEffect(() => {
    let cancelled = false;

    (async () => {
      await loadMyClubs();
      if (cancelled) return;
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  const handleInvitationResponse = async (invitationId, action) => {
    setActionError("");

    const actionFn = action === "accept" ? acceptClubInvitation : declineClubInvitation;
    const result = await actionFn(invitationId);

    if (!result?.success) {
      setActionError(result?.message || "Unable to update the club invitation.");
      return;
    }

    await loadMyClubs();
  };

  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <Container className={styles.container}>
        <div className={styles.headingRow}>
          <div>
            <h1 className={styles.title}>My Clubs</h1>
            <p className={styles.subtitle}>Manage your clubs and memberships</p>
          </div>

          <button
            type="button"
            className={styles.createButton}
            onClick={() => navigate("/clubs/new")}
          >
            + Create Club
          </button>
        </div>

        {loading ? <div className={styles.feedback}>Loading your clubs...</div> : null}
        {!loading && error ? <div className={styles.feedback}>{error}</div> : null}
        {!loading && !error && actionError ? <div className={styles.feedback}>{actionError}</div> : null}

        {!loading && !error ? (
          <>
            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>
                Club Invitations ({data.pendingInvitations?.length || 0})
              </h2>

              {(data.pendingInvitations || []).length > 0 ? (
                <div className={styles.cardStack}>
                  {data.pendingInvitations.map((invitation) => (
                    <InvitationRowCard
                      key={invitation.id}
                      invitation={invitation}
                      actions={
                        <>
                          <button
                            type="button"
                            className={`${styles.textButton} ${styles.acceptButton}`}
                            onClick={() => handleInvitationResponse(invitation.id, "accept")}
                          >
                            <Check className={styles.iconSmall} />
                            <span>Accept</span>
                          </button>

                          <button
                            type="button"
                            className={`${styles.textButton} ${styles.declineButton}`}
                            onClick={() => handleInvitationResponse(invitation.id, "decline")}
                          >
                            <X className={styles.iconSmall} />
                            <span>Decline</span>
                          </button>
                        </>
                      }
                    />
                  ))}
                </div>
              ) : (
                <div className={styles.emptyInline}>You have no pending club invitations.</div>
              )}
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>
                Clubs I Manage ({data.managedClubs?.length || 0})
              </h2>

              <div className={styles.cardStack}>
                {(data.managedClubs || []).map((club) => (
                  <ClubRowCard
                    key={club.id}
                    club={club}
                    actions={
                      <>
                        {club.canEdit ? (
                          <button
                            type="button"
                            className={`${styles.iconButton} ${styles.iconButtonPrimary}`}
                            onClick={() => navigate(`/clubs/${club.id}/settings`)}
                            aria-label="Club settings"
                            title="Club settings"
                          >
                            <Settings className={styles.icon} />
                          </button>
                        ) : null}

                        <button
                          type="button"
                          className={styles.iconButton}
                          onClick={() => navigate(`/clubs/${club.id}`)}
                          aria-label="View club"
                          title="View club"
                        >
                          <Eye className={styles.icon} />
                        </button>

                        {club.canEdit ? (
                          <button
                            type="button"
                            className={styles.textButton}
                            onClick={() => navigate(`/clubs/${club.id}/edit`)}
                          >
                            <Pencil className={styles.iconSmall} />
                            <span>Edit Club</span>
                          </button>
                        ) : null}
                      </>
                    }
                  />
                ))}

                {(data.managedClubs || []).length === 0 ? (
                  <div className={styles.emptyInline}>You are not managing any clubs yet.</div>
                ) : null}
              </div>
            </section>

            <section className={styles.sectionCard}>
              <h2 className={styles.sectionTitle}>
                Clubs I Joined ({data.joinedClubs?.length || 0})
              </h2>

              {(data.joinedClubs || []).length > 0 ? (
                <div className={styles.cardStack}>
                  {data.joinedClubs.map((club) => (
                    <ClubRowCard
                      key={club.id}
                      club={club}
                      actions={
                        <button
                          type="button"
                          className={styles.textButton}
                          onClick={() => navigate(`/clubs/${club.id}`)}
                        >
                          <Eye className={styles.iconSmall} />
                          <span>View Club</span>
                        </button>
                      }
                    />
                  ))}
                </div>
              ) : (
                <div className={styles.emptyState}>
                  <Users className={styles.emptyIcon} />
                  <div className={styles.emptyTitle}>You haven't joined any clubs yet</div>
                  <button
                    type="button"
                    className={styles.exploreButton}
                    onClick={() => navigate("/clubs")}
                  >
                    Explore Clubs
                  </button>
                </div>
              )}
            </section>
          </>
        ) : null}
      </Container>

      <CourtFooter />
    </div>
  );
}
