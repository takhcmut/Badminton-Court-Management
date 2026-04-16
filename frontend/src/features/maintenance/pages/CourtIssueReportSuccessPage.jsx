import { CheckCircle2 } from "lucide-react";
import { useLocation, useNavigate } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import {
  buildReportCourtIssuePath,
  resolveReportCourtIssueReturnTo,
} from "../utils/reportCourtIssueRouting";
import styles from "./CourtIssueReportSuccessPage.module.css";

export function CourtIssueReportSuccessPage() {
  const navigate = useNavigate();
  const location = useLocation();
  const courtId = location.state?.courtId || "";
  const returnTo = resolveReportCourtIssueReturnTo({
    returnTo: location.state?.returnTo,
    courtId,
  });

  return (
    <div className={styles.page}>
      <CourtHeader navSection="courts" />

      <main className={styles.content}>
        <section className={styles.card}>
          <div className={styles.iconWrap}>
            <CheckCircle2 className={styles.icon} />
          </div>

          <h1 className={styles.title}>Report Submitted Successfully</h1>
          <p className={styles.subtitle}>
            Thank you for reporting this issue. The court owner will be notified and will review your
            report shortly.
          </p>

          <div className={styles.actions}>
            <button type="button" className={styles.secondaryButton} onClick={() => navigate("/courts")}>
              Back to Courts
            </button>
            <button
              type="button"
              className={styles.primaryButton}
              onClick={() =>
                navigate(buildReportCourtIssuePath(courtId), {
                  replace: true,
                  state: {
                    courtId,
                    returnTo,
                  },
                })
              }
            >
              Submit Another Report
            </button>
          </div>
        </section>
      </main>

      <CourtFooter />
    </div>
  );
}
