import test from "node:test";
import assert from "node:assert/strict";

import {
  buildReportCourtIssuePath,
  resolveReportCourtIssueReturnTo,
} from "../src/features/maintenance/utils/reportCourtIssueRouting.js";

test("buildReportCourtIssuePath includes the selected court id", () => {
  assert.equal(
    buildReportCourtIssuePath("court-123"),
    "/report-court-issue?courtId=court-123"
  );
});

test("resolveReportCourtIssueReturnTo keeps explicit non-report destinations", () => {
  assert.equal(
    resolveReportCourtIssueReturnTo({
      returnTo: "/courts/court-123",
      courtId: "court-456",
    }),
    "/courts/court-123"
  );
});

test("resolveReportCourtIssueReturnTo falls back away from the success page", () => {
  assert.equal(
    resolveReportCourtIssueReturnTo({
      returnTo: "/report-court-issue/success",
      courtId: "court-123",
    }),
    "/courts/court-123"
  );
});

test("resolveReportCourtIssueReturnTo falls back to the court list when no court is known", () => {
  assert.equal(resolveReportCourtIssueReturnTo({}), "/courts");
});
