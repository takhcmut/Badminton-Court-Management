import { http } from "../../../shared/api/http";
import { extractError, extractErrorMessage, unwrapDetails } from "../../../shared/utils/courtApiHelper";

function buildSuccess(res, fallbackMessage) {
  return {
    success: true,
    data: unwrapDetails(res?.data),
    message: res?.data?.message || res?.data?.code || fallbackMessage,
    code: res?.data?.code || null,
  };
}

function buildFailure(err, fallbackData = null) {
  const error = extractError(err);
  return {
    success: false,
    data: fallbackData,
    message: error.message || extractErrorMessage(err),
    code: error.code || null,
    details: error.details,
    status: error.status,
  };
}

export async function createCourtIssueReport(payload) {
  try {
    const res = await http.post("/api/court-issue-reports", payload);
    return buildSuccess(res, "COURT_ISSUE_REPORT_CREATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}

export async function getOwnerCourtIssueReports(params = {}) {
  try {
    const res = await http.get("/api/court-issue-reports/owner", { params });
    return buildSuccess(res, "OWNER_COURT_ISSUE_REPORTS_FETCHED");
  } catch (err) {
    return buildFailure(err, {
      courtId: params?.courtId || null,
      courtName: null,
      summary: { totalReports: 0, pending: 0, inReview: 0, resolved: 0 },
      items: [],
    });
  }
}

export async function updateCourtIssueReportStatus(reportId, action) {
  try {
    const res = await http.patch(`/api/court-issue-reports/${reportId}/status`, { action });
    return buildSuccess(res, "COURT_ISSUE_REPORT_STATUS_UPDATED");
  } catch (err) {
    return buildFailure(err, null);
  }
}
