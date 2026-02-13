import {useMemo} from "react";
import { useNavigate } from "react-router-dom";
import styles from "./OwnerListPage.module.css";
import { formatVndCompact, formatPricePerHour } from "../../../shared/utils/formatters";
import { IconLocation } from "../components/icons/IconLocation";
import { IconEdit } from "../components/icons/IconEdit";
import { IconStar } from "../components/icons/IconStar";
import { IconTrash } from "../components/icons/IconTrash";
import { BrandIcon } from "../components/icons/BrandIcon";
import { useOwnerCourts } from "../../../shared/hooks/useOwnerCourts";
import { RoleSwitch } from "../components/RoleSwitch";
export function OwnerListPage() {
  const { loading, error, items } = useOwnerCourts({ page: 1, limit: 50 });

  const stats = useMemo(() => {
    const totalCourts = items.length;
    const activeBookings = items.reduce((s, c) => s + (Number(c.activeBookings) || 0), 0);
    const revenueVnd = items.reduce((s, c) => s + (Number(c.revenueVnd) || 0), 0);
    return { totalCourts, activeBookings, revenueVnd };
  }, [items]);

  const onAddCourt = () => {
    // navigate("/owner/courts/new");
    alert("TODO: Add Court");
  };

  const onEdit = (court) => alert(`TODO: Edit ${court.name}`);
  const onDelete = (court) => alert(`TODO: Delete ${court.name}`);
  const onManageSlots = (court) => alert(`TODO: Manage slots & pricing: ${court.name}`);
  const onViewBookings = (court) => alert(`TODO: View bookings: ${court.name}`);

  return (
    <div className={styles.wrap}>
      <div className={styles.page}>
        <div className={styles.topbar}>
          <div className={styles.brand}>
            <div className={styles.brandLogo} aria-hidden="true">
              <BrandIcon className={styles.brandSvg} />
            </div>
            Court Booking
          </div>

          <div className={styles.roleSwitch}>
            <RoleSwitch value="OWNER" />
        </div>
        </div>

        <div className={styles.headRow}>
          <div className={styles.headLeft}>
            <h1>My Courts</h1>
            <p>Manage your badminton courts and facilities</p>
          </div>

          <button className={styles.btnAdd} type="button" onClick={onAddCourt}>
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M11 5a1 1 0 1 1 2 0v6h6a1 1 0 1 1 0 2h-6v6a1 1 0 1 1-2 0v-6H5a1 1 0 1 1 0-2h6V5z" />
            </svg>
            Add Court
          </button>
        </div>

        <div className={styles.stats}>
          <div className={styles.stat}>
            <div className={styles.label}>Total Courts</div>
            <div className={styles.value}>{stats.totalCourts}</div>
          </div>

          <div className={styles.stat}>
            <div className={styles.label}>Active Bookings</div>
            <div className={`${styles.value} ${styles.green}`}>{stats.activeBookings}</div>
          </div>

          <div className={styles.stat}>
            <div className={styles.label}>Total Revenue</div>
            <div className={`${styles.value} ${styles.blue}`}>{formatVndCompact(stats.revenueVnd)}</div>
          </div>
        </div>

        {loading && <div className={styles.stateText}>Đang tải dữ liệu...</div>}
        {!loading && error && <div className={styles.stateError}>{error}</div>}

        {!loading && !error && items.length === 0 && (
          <div className={styles.stateText}>Chưa có sân nào.</div>
        )}

        {!loading &&
          !error &&
          items.map((c) => (
            <section className={styles.court} key={c.id}>
              <div className={styles.courtBody}>
                <div className={styles.courtTop}>
                  <div>
                    <h3 className={styles.courtTitle}>{c.name}</h3>

                    <div className={styles.meta}>
                      <div className={styles.metaRow}>
                        <IconLocation className={styles.metaIcon} />
                        <span>{c.address}</span>
                      </div>

                      <div className={`${styles.metaRow} ${styles.ratingLine}`}>
                        <IconStar className={styles.star} />
                        <span>{c.rating}</span>
                        <span className={styles.reviews}>({c.reviews} reviews)</span>
                      </div>
                    </div>
                  </div>

                  <div className={styles.actions}>
                    <button
                      className={`${styles.iconBtn} ${styles.edit}`}
                      type="button"
                      aria-label="Edit"
                      onClick={() => onEdit(c)}
                    >
                      <IconEdit className={styles.actionIcon} />
                    </button>
                    <button
                      className={`${styles.iconBtn} ${styles.delete}`}
                      type="button"
                      aria-label="Delete"
                      onClick={() => onDelete(c)}
                    >
                      <IconTrash className={styles.actionIcon} />
                    </button>
                  </div>
                </div>

                <div className={styles.details}>
                  <div className={styles.detail}>
                    <span className={styles.k}>Operating Hours</span>
                    <span className={styles.v}>{c.operatingHours}</span>
                  </div>

                  <div className={styles.detail}>
                    <span className={styles.k}>Base Price</span>
                    <span className={styles.v}>{formatPricePerHour(c.basePriceVndPerHour)}</span>
                  </div>

                  <div className={styles.detail}>
                    <span className={styles.k}>Amenities</span>
                    <span className={styles.v}>{c.amenitiesCount} features</span>
                  </div>
                </div>
              </div>

              <div className={styles.divider} />

              <div className={styles.courtFooter}>
                <button className={styles.btnPrimary} type="button" onClick={() => onManageSlots(c)}>
                  Manage Slots &amp; Pricing
                </button>
                <button className={styles.btnOutline} type="button" onClick={() => onViewBookings(c)}>
                  View Bookings
                </button>
              </div>
            </section>
          ))}
      </div>
    </div>
  );
}
