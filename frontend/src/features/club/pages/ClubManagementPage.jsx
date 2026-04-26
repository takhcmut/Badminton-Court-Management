import { useEffect, useMemo, useState } from "react";
import { ArrowLeft, Check, Pencil, Plus, Search, Trash2, UserPlus, X } from "lucide-react";
import { useNavigate, useParams } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  approveClubJoinRequest,
  deleteClub,
  getClubManagement,
  inviteClubMember,
  rejectClubJoinRequest,
  removeClubMember,
  searchInvitableUsers,
  updateClubMemberRole,
} from "../api/clubApi";
import styles from "./ClubManagementPage.module.css";

function MemberRow({ member, canChangeRole, onRoleChange, onRemove }) {
  return (
    <div className={styles.memberRow}>
      <div className={styles.memberSummary}>
        <div className={styles.avatar}>{member?.initials || "?"}</div>
        <div>
          <div className={styles.memberNameRow}>
            <span className={styles.memberName}>{member?.fullName || member?.email || "Member"}</span>
            {member?.roleLabel === "Manager" || member?.roleLabel === "Admin" ? (
              <span className={styles.managerBadge}>{member.roleLabel}</span>
            ) : null}
          </div>
          <div className={styles.memberEmail}>{member?.email || "No email"}</div>
          <div className={styles.memberRoleLine}>{member?.roleLabel || "Member"}</div>
        </div>
      </div>

      <div className={styles.memberActions}>
        {canChangeRole ? (
          <select
            className={styles.roleSelect}
            value={member?.role || "MEMBER"}
            onChange={(event) => onRoleChange?.(member, event.target.value)}
            aria-label="Club role"
          >
            <option value="ADMIN">Admin</option>
            <option value="MANAGER">Manager</option>
            <option value="MEMBER">Member</option>
          </select>
        ) : null}

        {member?.removable ? (
          <button
            type="button"
            className={styles.removeButton}
            onClick={() => onRemove?.(member)}
            aria-label="Remove member"
            title="Remove member"
          >
            <X className={styles.removeIcon} />
          </button>
        ) : null}
      </div>
    </div>
  );
}

function JoinRequestRow({ request, onApprove, onReject }) {
  return (
    <div className={styles.requestRow}>
      <div className={styles.requestHeader}>
        <div>
          <div className={styles.requestName}>{request?.fullName || request?.email || "Requester"}</div>
          <div className={styles.requestMeta}>
            <span>{request?.email || "No email"}</span>
            {request?.requestedAtLabel ? <span>Requested {request.requestedAtLabel}</span> : null}
          </div>
        </div>

        <div className={styles.requestActions}>
          <button
            type="button"
            className={`${styles.actionIconButton} ${styles.approveButton}`}
            onClick={() => onApprove?.(request)}
            aria-label="Approve request"
          >
            <Check className={styles.actionIcon} />
          </button>

          <button
            type="button"
            className={`${styles.actionIconButton} ${styles.rejectButton}`}
            onClick={() => onReject?.(request)}
            aria-label="Reject request"
          >
            <X className={styles.actionIcon} />
          </button>
        </div>
      </div>

      <div className={styles.requestMessage}>
        {request?.message || "No message was included with this request."}
      </div>
    </div>
  );
}

export function ClubManagementPage() {
  const navigate = useNavigate();
  const { clubId } = useParams();

  const [activeTab, setActiveTab] = useState("members");
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionError, setActionError] = useState("");
  const [showInviteModal, setShowInviteModal] = useState(false);
  const [inviteKeyword, setInviteKeyword] = useState("");
  const [inviteSearchKeyword, setInviteSearchKeyword] = useState("");
  const [inviteResults, setInviteResults] = useState([]);
  const [inviteLoading, setInviteLoading] = useState(false);

  const loadManagement = async () => {
    setLoading(true);
    setError("");

    const result = await getClubManagement(clubId);

    if (!result?.success) {
      setData(null);
      setError(result?.message || "Unable to load club management.");
      setLoading(false);
      return;
    }

    setData(result.data || null);
    setLoading(false);
  };

  useEffect(() => {
    loadManagement();
  }, [clubId]);

  useEffect(() => {
    if (!showInviteModal) return;
    if (!inviteSearchKeyword) {
      setInviteResults([]);
      setInviteLoading(false);
      return;
    }

    let cancelled = false;

    (async () => {
      setInviteLoading(true);

      const result = await searchInvitableUsers(inviteSearchKeyword);

      if (cancelled) return;

      if (!result?.success) {
        setInviteResults([]);
        setInviteLoading(false);
        return;
      }

      setInviteResults(Array.isArray(result.data) ? result.data : []);
      setInviteLoading(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [inviteSearchKeyword, showInviteModal]);

  const existingMemberIds = useMemo(() => {
    return new Set((data?.club?.members || []).map((member) => member.userId));
  }, [data?.club?.members]);

  const pendingInvitationUserIds = useMemo(() => {
    return new Set(data?.pendingInvitationUserIds || []);
  }, [data?.pendingInvitationUserIds]);

  const visibleInviteResults = useMemo(() => {
    return (inviteResults || []).filter((item) => {
      return !existingMemberIds.has(item.id) && !pendingInvitationUserIds.has(item.id);
    });
  }, [inviteResults, existingMemberIds, pendingInvitationUserIds]);

  const handleApprove = async (request) => {
    setActionError("");
    const result = await approveClubJoinRequest(clubId, request.id);
    if (!result?.success) {
      setActionError(result?.message || "Unable to approve the join request.");
      return;
    }
    await loadManagement();
  };

  const handleReject = async (request) => {
    setActionError("");
    const result = await rejectClubJoinRequest(clubId, request.id);
    if (!result?.success) {
      setActionError(result?.message || "Unable to reject the join request.");
      return;
    }
    await loadManagement();
  };

  const handleRemoveMember = async (member) => {
    const confirmed = window.confirm(`Remove ${member.fullName || member.email} from this club?`);
    if (!confirmed) return;

    setActionError("");
    const result = await removeClubMember(clubId, member.userId);
    if (!result?.success) {
      setActionError(result?.message || "Unable to remove the club member.");
      return;
    }
    await loadManagement();
  };

  const handleRoleChange = async (member, role) => {
    if (!member?.userId || role === member.role) return;

    setActionError("");
    const result = await updateClubMemberRole(clubId, member.userId, role);
    if (!result?.success) {
      setActionError(result?.message || "Unable to update the member role.");
      return;
    }
    await loadManagement();
  };

  const handleInviteMember = async (userId) => {
    setActionError("");
    const result = await inviteClubMember(clubId, userId);
    if (!result?.success) {
      setActionError(result?.message || "Unable to invite this user.");
      return;
    }

    setShowInviteModal(false);
    setInviteKeyword("");
    setInviteSearchKeyword("");
    setInviteResults([]);
    await loadManagement();
  };

  const handleInviteSearch = (event) => {
    event.preventDefault();

    const normalizedKeyword = String(inviteKeyword || "").trim();

    if (normalizedKeyword.length < 2) {
      setInviteSearchKeyword("");
      setInviteResults([]);
      setInviteLoading(false);
      return;
    }

    setInviteSearchKeyword(normalizedKeyword);
  };

  const handleDeleteClub = async () => {
    const confirmed = window.confirm(
      "Delete this club permanently? You will lose access to the club management page."
    );
    if (!confirmed) return;

    const result = await deleteClub(clubId);
    if (!result?.success) {
      setActionError(result?.message || "Unable to delete the club.");
      return;
    }

    navigate("/my-clubs");
  };

  const handleInviteKeywordChange = (event) => {
    setInviteKeyword(event.target.value);
    setInviteSearchKeyword("");
    setInviteResults([]);
  };

  const closeInviteModal = () => {
    setShowInviteModal(false);
    setInviteKeyword("");
    setInviteSearchKeyword("");
    setInviteResults([]);
    setInviteLoading(false);
  };

  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <Container className={styles.container}>
        <button type="button" className={styles.backLink} onClick={() => navigate(`/clubs/${clubId}`)}>
          <ArrowLeft className={styles.backIcon} />
          <span>Back to Club</span>
        </button>

        {loading ? <div className={styles.feedback}>Loading club management...</div> : null}
        {!loading && error ? <div className={styles.feedback}>{error}</div> : null}

        {!loading && !error && data?.club ? (
          <>
            <div className={styles.headerRow}>
              <div>
                <h1 className={styles.title}>Manage {data.club.name}</h1>
                <p className={styles.subtitle}>Manage members, requests, and settings</p>
              </div>

              <div className={styles.topActions}>
                {data.club.permissions?.canEdit ? (
                  <button
                    type="button"
                    className={styles.secondaryButton}
                    onClick={() => navigate(`/clubs/${clubId}/edit`)}
                  >
                    <Pencil className={styles.buttonIcon} />
                    <span>Edit Club</span>
                  </button>
                ) : null}

                {data.club.permissions?.canInviteMember ? (
                  <button
                    type="button"
                    className={styles.primaryButton}
                    onClick={() => setShowInviteModal(true)}
                  >
                    <UserPlus className={styles.buttonIcon} />
                    <span>Invite Member</span>
                  </button>
                ) : null}
              </div>
            </div>

            <div className={styles.tabs}>
              <button
                type="button"
                className={`${styles.tabButton} ${activeTab === "members" ? styles.tabActive : ""}`}
                onClick={() => setActiveTab("members")}
              >
                Members ({data.club.members?.length || 0})
              </button>

              <button
                type="button"
                className={`${styles.tabButton} ${activeTab === "requests" ? styles.tabActive : ""}`}
                onClick={() => setActiveTab("requests")}
              >
                Join Requests
                <span className={styles.requestCountBadge}>{Number(data.pendingJoinRequestCount || 0)}</span>
              </button>
            </div>

            {actionError ? <div className={styles.errorBox}>{actionError}</div> : null}

            {activeTab === "members" ? (
              <section className={styles.contentCard}>
                <h2 className={styles.sectionTitle}>Club Members</h2>
                <div className={styles.rows}>
                  {(data.club.members || []).map((member) => (
                    <MemberRow
                      key={member.userId}
                      member={member}
                      canChangeRole={Boolean(data.club.permissions?.canChangeMemberRoles)}
                      onRoleChange={handleRoleChange}
                      onRemove={handleRemoveMember}
                    />
                  ))}
                </div>
              </section>
            ) : (
              <section className={styles.contentCard}>
                <h2 className={styles.sectionTitle}>Pending Join Requests</h2>

                {(data.joinRequests || []).length > 0 ? (
                  <div className={styles.rows}>
                    {data.joinRequests.map((request) => (
                      <JoinRequestRow
                        key={request.id}
                        request={request}
                        onApprove={handleApprove}
                        onReject={handleReject}
                      />
                    ))}
                  </div>
                ) : (
                  <div className={styles.emptyInline}>There are no pending join requests right now.</div>
                )}
              </section>
            )}

            {data.club.permissions?.canDelete ? (
              <section className={styles.dangerCard}>
                <h2 className={styles.sectionTitle}>Danger Zone</h2>
                <p className={styles.dangerText}>Once you delete a club, there is no going back.</p>

                <button type="button" className={styles.deleteButton} onClick={handleDeleteClub}>
                  <Trash2 className={styles.buttonIcon} />
                  <span>Delete Club</span>
                </button>
              </section>
            ) : null}
          </>
        ) : null}
      </Container>

      <CourtFooter />

      {showInviteModal ? (
        <div className={styles.modalBackdrop}>
          <div className={styles.modal}>
            <div className={styles.modalHeader}>
              <div>
                <div className={styles.modalTitle}>Invite Member</div>
                <div className={styles.modalSubtitle}>Search active users and send a club invitation.</div>
              </div>

              <button
                type="button"
                className={styles.modalClose}
                onClick={closeInviteModal}
                aria-label="Close invite modal"
              >
                <X className={styles.actionIcon} />
              </button>
            </div>

            <form className={styles.searchForm} onSubmit={handleInviteSearch}>
              <div className={styles.searchField}>
                <Search className={styles.searchFieldIcon} />
                <input
                  className={styles.searchInput}
                  value={inviteKeyword}
                  onChange={handleInviteKeywordChange}
                  placeholder="Search by name, email, or phone"
                />
              </div>

              <button type="submit" className={styles.secondaryButton}>
                Search
              </button>
            </form>

            <div className={styles.inviteList}>
              {inviteLoading ? <div className={styles.emptyInline}>Searching users...</div> : null}
              {!inviteLoading && !inviteSearchKeyword ? (
                <div className={styles.emptyInline}>Enter at least 2 characters and click Search.</div>
              ) : null}
              {!inviteLoading && inviteSearchKeyword && visibleInviteResults.length === 0 ? (
                <div className={styles.emptyInline}>No matching users are available to invite.</div>
              ) : null}

              {!inviteLoading
                ? visibleInviteResults.map((item) => (
                    <div key={item.id} className={styles.inviteItem}>
                      <div>
                        <div className={styles.inviteName}>{item.fullName || item.email || "User"}</div>
                        <div className={styles.inviteMeta}>{item.email || item.phone || "No contact info"}</div>
                      </div>

                      <button
                        type="button"
                        className={styles.inviteAddButton}
                        onClick={() => handleInviteMember(item.id)}
                      >
                        <Plus className={styles.buttonIcon} />
                        <span>Invite</span>
                      </button>
                    </div>
                  ))
                : null}
            </div>
          </div>
        </div>
      ) : null}
    </div>
  );
}
