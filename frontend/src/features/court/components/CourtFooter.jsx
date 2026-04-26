import { Link } from "react-router-dom";
import { IconMail } from "./icons/IconMail";
import { IconPhone } from "./icons/IconPhone";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import styles from "./CourtFooter.module.css";

export function CourtFooter() {
  const { roles } = useAuthSession();
  const isStaff = Array.isArray(roles)
    ? roles.map((role) => String(role).toUpperCase()).includes("STAFF")
    : false;

  return (
    <footer className={styles.footer}>
      <div className={styles.inner}>
        <div className={styles.brandCol}>
          <div className={styles.brand}>
            <div className={styles.logo} aria-hidden="true">
              <svg width="16" height="16" viewBox="0 0 24 24" fill="none">
                <path
                  d="M8 7.5h8M9 3h6a2 2 0 0 1 2 2v14.5a1.5 1.5 0 0 1-1.5 1.5H8.5A1.5 1.5 0 0 1 7 19.5V5a2 2 0 0 1 2-2Z"
                  stroke="white"
                  strokeWidth="2"
                  strokeLinecap="round"
                />
                <path
                  d="M12 10v8"
                  stroke="white"
                  strokeWidth="2"
                  strokeLinecap="round"
                />
              </svg>
            </div>
            <span className={styles.brandText}>Court Booking</span>
          </div>

          <p className={styles.desc}>Book badminton courts across Ho Chi Minh City with ease.</p>
        </div>

        <div className={styles.cols}>
          <div className={styles.col}>
            <h4 className={styles.title}>For Players</h4>
            <ul className={styles.list}>
              <li><Link className={styles.link} to="/dashboard">Dashboard</Link></li>
              <li><Link className={styles.link} to="/courts">Courts</Link></li>
              <li><Link className={styles.link} to="/events">Events</Link></li>
              <li><Link className={styles.link} to="/my-bookings">My Bookings</Link></li>
              {!isStaff ? <li><Link className={styles.link} to="/clubs">Clubs</Link></li> : null}
              <li><Link className={styles.link} to="/find-players">Find Players</Link></li>
            </ul>
          </div>

          <div className={styles.col}>
            <h4 className={styles.title}>For Business</h4>
            <ul className={styles.list}>
              <li><Link className={styles.link} to="/dashboard">Dashboard</Link></li>
              <li><Link className={styles.link} to="/owner/courts">Admin Courts</Link></li>
              <li><Link className={styles.link} to="/owner/courts/schedule">Schedule</Link></li>
              <li><Link className={styles.link} to="/owner/reports">Issue Reports</Link></li>
              {!isStaff ? <li><Link className={styles.link} to="/my-clubs">My Clubs</Link></li> : null}
            </ul>
          </div>

          <div className={styles.col}>
            <h4 className={styles.title}>Contact</h4>
            <ul className={styles.list}>
              <li className={styles.contactItem}>
                <IconPhone className={styles.icon} />
                <a className={styles.link} href="tel:02812345678">(028) 1234 5678</a>
              </li>
              <li className={styles.contactItem}>
                <IconMail className={styles.icon} />
                <a className={styles.link} href="mailto:info@courtbooking.vn">
                  info@courtbooking.vn
                </a>
              </li>
            </ul>
          </div>
        </div>
      </div>

      <div className={styles.bottom}>
        <div className={styles.bottomInner}>(c) 2026 Court Booking. All rights reserved.</div>
      </div>
    </footer>
  );
}
