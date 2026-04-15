import { useEffect, useMemo, useState } from "react";
import { AlertTriangle, CheckCircle2, Filter, LoaderCircle, Mail, Phone } from "lucide-react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  getOwnerCourtIssueReports,
  updateCourtIssueReportStatus,
} from "../api/courtIssueReportApi";
import { REPORT_SEVERITY_OPTIONS, REPORT_STATUS_OPTIONS } from "../constants";
import styles from "./OwnerCourtIssueReportsPage.module.css";

function formatDateLabel(value) {
  if (!value) return "";
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return "";
  return date.toLocaleDateString("en-GB");
}

function getStatusMeta(status) {
  switch (String(status || "").toUpperCase()) {
    case "PENDING":
      return { label: "pending", className: styles.statusPending };
    case "IN_REVIEW":
      return { label: "in review", className: styles.statusReview };
    case "RESOLVED":
      return { label: "resolved", className: styles.statusResolved };
    default:
      return { label: String(status || "-").toLowerCase(), className: styles.statusDefault };
  }
}

function getSeverityMeta(severity) {
  switch (String(severity || "").toUpperCase()) {
    case "LOW":
      return { label: "low", className: styles.severityLow };
    case "MEDIUM":
      return { label: "medium", className: styles.severityMedium };
    case "HIGH":
      return { label: "high", className: styles.severityHigh };
    default:
      return { label: String(severity || "-").toLowerCase(), className: styles.severityDefault };
  }
}

function SummaryCard({ label, value, accentClass }) {
  return (
    <article className={styles.summaryCard}>
      <div className={styles.summaryLabel}>{label}</div>
      <div className={`${styles.summaryValue} ${accentClass || ""}`}>{value}</div>
    </article>
  );
}

export function OwnerCourtIssueReportsPage() {
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const [data, setData] = useState({
    courtId: searchParams.get("courtId") || null,
    courtName: null,
    summary: { totalReports: 0, pending: 0, inReview: 0, resolved: 0 },
    items: [],
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [actionId, setActionId] = useState("");

  const courtId = searchParams.get("courtId") || "";
  const status = searchParams.get("status") || "";
  const severity = searchParams.get("severity") || "";

  useEffect(() => {
    let cancelled = false;

    async function loadReports() {
      setLoading(true);
      setError("");

      const result = await getOwnerCourtIssueReports({
        courtId: courtId || undefined,
        status: status || undefined,
        severity: severity || undefined,
      });

      if (cancelled) return;

      if (!result?.success) {
        setError(result?.message || "Unable to load court issue reports.");
      }

      setData(
        result?.data || {
          courtId: courtId || null,
          courtName: null,
          summary: { totalReports: 0, pending: 0, inReview: 0, resolved: 0 },
          items: [],
        }
      );
      setLoading(false);
    }

    loadReports();
    return () => {
      cancelled = true;
    };
  }, [courtId, status, severity]);

  const subtitle = useMemo(() => {
    if (data?.courtName) {
      return `View and manage reports for ${data.courtName}.`;
    }
    return "View and manage reports for all courts you own.";
  }, [data?.courtName]);

  const updateFilter = (key, value) => {
    const next = new URLSearchParams(searchParams);

    if (value) {
      next.set(key, value);
    } else {
      next.delete(key);
    }

    setSearchParams(next);
  };

  const handleAction = async (reportId, action) => {
    setActionId(reportId);
    setError("");

    const result = await updateCourtIssueReportStatus(reportId, action);
    if (!result?.success) {
      setError(result?.message || "Unable to update report status.");
      setActionId("");
      return;
    }

    const refresh = await getOwnerCourtIssueReports({
      courtId: courtId || undefined,
      status: status || undefined,
      severity: severity || undefined,
    });

    if (!refresh?.success) {
      setError(refresh?.message || "Unable to refresh report data.");
    } else {
      setData(refresh.data);
    }

    setActionId("");
  };

  return (
    <div className={styles.page}>
      <CourtHeader value="OWNER" navSection="courts" />

      <main className={styles.content}>
        <div className={styles.header}>
          <div>
            <h1 className={styles.title}>Court Issue Reports</h1>
            <p className={styles.subtitle}>{subtitle}</p>
          </div>

          {courtId ? (
            <button
              type="button"
              className={styles.ghostButton}
              onClick={() => navigate("/owner/reports")}
            >
              View All Reports
            </button>
          ) : null}
        </div>

        <section className={styles.summaryGrid}>
          <SummaryCard label="Total Reports" value={data?.summary?.totalReports || 0} />
          <SummaryCard label="Pending" value={data?.summary?.pending || 0} accentClass={styles.orangeText} />
          <SummaryCard label="In Review" value={data?.summary?.inReview || 0} accentClass={styles.blueText} />
          <SummaryCard label="Resolved" value={data?.summary?.resolved || 0} accentClass={styles.greenText} />
        </section>

        <section className={styles.filterCard}>
          <div className={styles.filterHeading}>
            <Filter className={styles.filterIcon} />
            <span>Filters</span>
          </div>

          <div className={styles.filterGrid}>
            <label className={styles.filterField}>
              <span>Status</span>
              <select value={status} onChange={(event) => updateFilter("status", event.target.value)}>
                {REPORT_STATUS_OPTIONS.map((option) => (
                  <option key={option.value || "all"} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </label>

            <label className={styles.filterField}>
              <span>Severity</span>
              <select value={severity} onChange={(event) => updateFilter("severity", event.target.value)}>
                {REPORT_SEVERITY_OPTIONS.map((option) => (
                  <option key={option.value || "all"} value={option.value}>
                    {option.label}
                  </option>
                ))}
              </select>
            </label>
          </div>
        </section>

        {error ? <div className={styles.errorBox}>{error}</div> : null}
        {loading ? (
          <div className={styles.loadingState}>
            <LoaderCircle className={styles.spin} />
            <span>Loading reports...</span>
          </div>
        ) : null}

        {!loading && (data?.items || []).length === 0 ? (
          <div className={styles.emptyState}>
            <AlertTriangle className={styles.emptyIcon} />
            <div>No reports match the selected filters.</div>
          </div>
        ) : null}

        {!loading
          ? (data?.items || []).map((report) => {
              const statusMeta = getStatusMeta(report.status);
              const severityMeta = getSeverityMeta(report.severity);
              const busy = actionId === report.id;

              return (
                <article key={report.id} className={styles.reportCard}>
                  <div className={styles.reportHeader}>
                    <div>
                      <div className={styles.reportTitleRow}>
                        <h2 className={styles.reportTitle}>{report.courtName}</h2>
                        <span className={`${styles.badge} ${statusMeta.className}`}>{statusMeta.label}</span>
                        <span className={`${styles.badge} ${severityMeta.className}`}>{severityMeta.label}</span>
                      </div>

                      <div className={styles.reportMeta}>
                        <span>{report.issueType}</span>
                        <span>Reported by {report.reporterName || "Unknown reporter"}</span>
                        <span>{formatDateLabel(report.createdAt)}</span>
                      </div>
                    </div>
                  </div>

                  <p className={styles.reportDescription}>{report.description}</p>

                  {Array.isArray(report.photoUrls) && report.photoUrls.length > 0 ? (
                    <div className={styles.photoRow}>
                      {report.photoUrls.map((url) => (
                        <a
                          key={url}
                          href={url}
                          target="_blank"
                          rel="noreferrer"
                          className={styles.photoLink}
                        >
                          View photo
                        </a>
                      ))}
                    </div>
                  ) : null}

                  {report.status === "RESOLVED" && report.resolvedAt ? (
                    <div className={styles.resolvedMeta}>
                      <CheckCircle2 className={styles.resolvedIcon} />
                      <span>Resolved on {formatDateLabel(report.resolvedAt)}</span>
                    </div>
                  ) : null}

                  <div className={styles.actionRow}>
                    {report.status === "PENDING" ? (
                      <button
                        type="button"
                        className={styles.primaryButton}
                        disabled={busy}
                        onClick={() => handleAction(report.id, "START_REVIEW")}
                      >
                        {busy ? "Updating..." : "Start Review"}
                      </button>
                    ) : null}

                    {report.status === "IN_REVIEW" ? (
                      <button
                        type="button"
                        className={styles.resolveButton}
                        disabled={busy}
                        onClick={() => handleAction(report.id, "RESOLVE")}
                      >
                        {busy ? "Updating..." : "Mark as Resolved"}
                      </button>
                    ) : null}

                    {report.reporterEmail ? (
                      <a className={styles.contactButton} href={`mailto:${report.reporterEmail}`}>
                        <Mail className={styles.contactIcon} />
                        <span>Contact Reporter</span>
                      </a>
                    ) : report.reporterPhone ? (
                      <a className={styles.contactButton} href={`tel:${report.reporterPhone}`}>
                        <Phone className={styles.contactIcon} />
                        <span>Contact Reporter</span>
                      </a>
                    ) : null}
                  </div>
                </article>
              );
            })
          : null}
      </main>

      <CourtFooter />
    </div>
  );
}
