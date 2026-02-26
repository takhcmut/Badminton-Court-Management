import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaFilter, FaMagnifyingGlass } from "react-icons/fa6";
import styles from "./OwnerListPage.module.css";
import { formatVndCompact, formatPricePerHour } from "../../../shared/utils/formatters";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { IconLocation } from "../components/icons/IconLocation";
import { IconEdit } from "../components/icons/IconEdit";
import { IconStar } from "../components/icons/IconStar";
import { IconTrash } from "../components/icons/IconTrash";
import { CourtHeader } from "../components/CourtHeader";
import { deleteCourt, getCourtsForOwner } from "../api/courtApi";
import { CourtFooter } from "../components/CourtFooter";

/** ---------- Helpers ---------- */
function buildAddress(c) {
  return (
    c?.addressLine ||
    [c?.addressLine, c?.ward, c?.district, c?.city].filter(Boolean).join(", ") ||
    ""
  );
}

function normalizeStatus(raw) {
  const s =
    raw?.status ??
    raw?.state ??
    raw?.courtStatus ??
    (typeof raw?.isActive === "boolean" ? (raw.isActive ? "ACTIVE" : "INACTIVE") : "");
  return String(s ?? "").trim().toUpperCase();
}

function toOwnerRow(c) {
  return {
    id: c?.id,
    name: c?.name,
    address: buildAddress(c),

    rating: c?.rating ?? c?.ratingAvg ?? c?.rating_avg ?? 0,
    reviews: c?.reviews ?? c?.reviewCount ?? c?.review_count ?? 0,

    operatingHours: c?.operatingHours ?? c?.operating_hours ?? "-",
    basePriceVndPerHour: c?.basePriceVndPerHour ?? c?.hourlyRate ?? c?.hourly_rate ?? 0,
    amenitiesCount: c?.amenitiesCount ?? c?.amenities_count ?? 0,

    activeBookings: c?.activeBookings ?? c?.active_bookings ?? 0,
    revenueVnd: c?.revenueVnd ?? c?.revenue_vnd ?? 0,

    // phục vụ filter giống CourtListPage naming
    city: (c?.city ?? c?.province ?? c?.address?.city ?? "").trim(),
    district: (c?.district ?? c?.ward ?? c?.address?.district ?? c?.address?.ward ?? "").trim(),
    status: normalizeStatus(c),

    raw: c,
  };
}

function textIncludes(hay, needle) {
  if (!needle) return true;
  return String(hay ?? "").toLowerCase().includes(String(needle).toLowerCase());
}

function buildPageItems(totalPages, page) {
  // kiểu  ‹  1 2 3 ... n  ›
  if (totalPages <= 1) return [1];
  const maxBtns = 5;
  const half = Math.floor(maxBtns / 2);

  const clamp = (n) => Math.max(1, Math.min(totalPages, n));
  let start = clamp(page - half);
  let end = clamp(page + half);

  if (end - start + 1 < maxBtns) {
    if (start === 1) end = clamp(start + maxBtns - 1);
    else if (end === totalPages) start = clamp(end - maxBtns + 1);
  }

  const out = [];
  if (start > 1) out.push(1);
  if (start > 2) out.push("...");

  for (let p = start; p <= end; p++) out.push(p);

  if (end < totalPages - 1) out.push("...");
  if (end < totalPages) out.push(totalPages);

  return out;
}

export function OwnerListPage() {
  const navigate = useNavigate();
  const ownerId = localStorage.getItem("userId") || "00cc8f4a-0a5a-4d1e-8977-51fae2c21c5f";

  /** ---- Search (sync CourtListPage) ---- */
  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  /** ---- Applied filters ---- */
  const [city, setCity] = useState("");
  const [district, setDistrict] = useState("");
  const [status, setStatus] = useState("");

  /** ---- Draft filters ---- */
  const [draftCity, setDraftCity] = useState("");
  const [draftDistrict, setDraftDistrict] = useState("");
  const [draftStatus, setDraftStatus] = useState("");

  const [showFilters, setShowFilters] = useState(false);

  /** ---- Pagination ---- */
  const [page, setPage] = useState(1);
  const limit = 3; // giống mockup owner (3 cards / trang). đổi nếu muốn

  /** ---- Data ---- */
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [allItems, setAllItems] = useState([]); // full list mapped
  const [pageData, setPageData] = useState({ items: [], total: 0, page: 1, limit });

  /** ---- Load (owner API lấy 1 lần, paginate client-side) ---- */
  useEffect(() => {
    let cancelled = false;

    async function run() {
      if (!ownerId) {
        setError("Thiếu ownerId (chưa đăng nhập hoặc chưa lưu userId).");
        setAllItems([]);
        return;
      }

      setLoading(true);
      setError("");

      try {
        const res = await getCourtsForOwner(ownerId, { page: 1, limit: 50 });
        if (!res.success) throw new Error(res.message || "Request failed");
        const mapped = (res.data?.items || []).map(toOwnerRow);

        if (!cancelled) {
          setAllItems(mapped);
        }
      } catch (e) {
        if (!cancelled) {
          setError(e?.message || "Có lỗi xảy ra");
          setAllItems([]);
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    run();
    return () => {
      cancelled = true;
    };
  }, [ownerId]);

  /** ---- Khi q thay đổi => về page 1 (sync CourtListPage) ---- */
  useEffect(() => {
    setPage(1);
  }, [debouncedQ]);

  /** ---- Options (chỉ lấy từ data hiện có) ---- */
  const provinceOptions = useMemo(() => {
    const s = new Set();
    for (const c of allItems) {
      const v = (c?.city || "").trim();
      if (v) s.add(v);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [allItems]);

  const wardOptions = useMemo(() => {
    const s = new Set();
    for (const c of allItems) {
      const cCity = (c?.city || "").trim();
      const cWard = (c?.district || "").trim();
      if (!cWard) continue;
      // district/ward phụ thuộc province draft đang chọn
      if (!draftCity || cCity === draftCity) s.add(cWard);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [allItems, draftCity]);

  const statusOptions = useMemo(() => {
    // nếu data có status khác ACTIVE/INACTIVE thì vẫn show luôn
    const s = new Set();
    for (const c of allItems) {
      const v = (c?.status || "").trim();
      if (v) s.add(v);
    }
    const arr = Array.from(s);
    const preferred = ["ACTIVE", "INACTIVE", "MAINTENANCE"];
    const rest = arr.filter((x) => !preferred.includes(x)).sort((a, b) => a.localeCompare(b));
    return preferred.filter((x) => arr.includes(x)).concat(rest);
  }, [allItems]);

  /** ---- Sync draft khi mở panel (sync CourtListPage) ---- */
  useEffect(() => {
    if (showFilters) {
      setDraftCity(city);
      setDraftDistrict(district);
      setDraftStatus(status);
    }
  }, [showFilters, city, district, status]);

  /** ---- Apply/Clear (sync CourtListPage) ---- */
  const onApplyFilters = () => {
    setCity(draftCity);
    setDistrict(draftDistrict);
    setStatus(draftStatus);
    setPage(1);
    setShowFilters(false);
  };

  const onClearFilters = () => {
    setDraftCity("");
    setDraftDistrict("");
    setDraftStatus("");

    setCity("");
    setDistrict("");
    setStatus("");
    setPage(1);
  };

  /** ---- Filter + search + paginate (client-side) ---- */
  const filtered = useMemo(() => {
    const qv = (debouncedQ || "").trim().toLowerCase();

    return allItems.filter((c) => {
      if (city && (c.city || "").trim() !== city) return false;
      if (district && (c.district || "").trim() !== district) return false;
      if (status && (c.status || "").trim() !== status) return false;

      if (!qv) return true;

      // search theo name + address (hợp lý cho owner)
      const hay = `${c.name || ""} | ${c.address || ""} | ${c.city || ""} | ${c.district || ""}`.toLowerCase();
      return hay.includes(qv);
    });
  }, [allItems, debouncedQ, city, district, status]);

  useEffect(() => {
    const total = filtered.length;
    const totalPages = Math.max(1, Math.ceil(total / limit));
    const safePage = Math.max(1, Math.min(page, totalPages));
    const start = (safePage - 1) * limit;

    setPageData({
      items: filtered.slice(start, start + limit),
      total,
      page: safePage,
      limit,
    });

    if (safePage !== page) setPage(safePage);
  }, [filtered, page, limit]);

  const totalPages = Math.max(1, Math.ceil(pageData.total / limit));
  const pageItems = useMemo(() => buildPageItems(totalPages, pageData.page), [totalPages, pageData.page]);

  /** ---- Stats (giữ như cũ, tính trên toàn bộ items) ---- */
  const stats = useMemo(() => {
    const totalCourts = allItems.length;
    const activeBookings = allItems.reduce((s, c) => s + (Number(c.activeBookings) || 0), 0);
    const revenueVnd = allItems.reduce((s, c) => s + (Number(c.revenueVnd) || 0), 0);
    return { totalCourts, activeBookings, revenueVnd };
  }, [allItems]);

  /** ---- Actions ---- */
  const onAddCourt = () => navigate("/owner/courts/new");

  const onEdit = (court) => {
    navigate(`/owner/courts/${court.id}/edit`, {
      state: { initialValues: court.raw ?? court },
    });
  };

  const onDelete = async (court) => {
    const ok = window.confirm(`Xoá sân "${court.name}"?`);
    if (!ok) return;

    setLoading(true);
    setError("");

    try {
      const res = await deleteCourt(court.id);
      if (!res.success) throw new Error(res.message || "Delete failed");

      // reload list
      const reload = await getCourtsForOwner(ownerId, { page: 1, limit: 50 });
      if (!reload.success) throw new Error(reload.message || "Reload failed");
      setAllItems((reload.data?.items || []).map(toOwnerRow));

      setPage(1);
    } catch (e) {
      setError(e?.message || "Có lỗi xảy ra khi xoá");
    } finally {
      setLoading(false);
    }
  };

  const onManageSlots = (court) => alert(`TODO: Manage slots & pricing: ${court.name}`);
  const onViewBookings = (court) => alert(`TODO: View bookings: ${court.name}`);

  const canPrev = pageData.page > 1;
  const canNext = pageData.page < totalPages;

  return (
    <div className={styles.wrap}>
      <CourtHeader value="OWNER" />

      <div className={styles.page}>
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

        {/* ===== Search + Filter (sync CourtListPage) ===== */}
        <div className={styles.searchBarWrapper}>
          <div className={styles.searchInputGroup}>
            <FaMagnifyingGlass className={styles.searchIcon} />
            <input
              className={styles.searchInput}
              placeholder="Tìm sân..."
              value={q}
              onChange={(e) => setQ(e.target.value)}
            />
          </div>

          <button
            type="button"
            className={styles.filterBtn}
            onClick={() => setShowFilters((v) => !v)}
          >
            <FaFilter className={styles.filterIcon} /> Bộ lọc
          </button>
        </div>

        {showFilters && (
          <div className={styles.filterPanel}>
            <div className={styles.filterRow}>
              <div className={styles.filterItem}>
                <label className={styles.filterLabel}>Province</label>
                <select
                  className={styles.filterSelect}
                  value={draftCity}
                  onChange={(e) => {
                    const next = e.target.value;
                    setDraftCity(next);
                    setDraftDistrict("");
                  }}
                >
                  <option value="">All</option>
                  {provinceOptions.map((p) => (
                    <option key={p} value={p}>
                      {p}
                    </option>
                  ))}
                </select>
              </div>

              <div className={styles.filterItem}>
                <label className={styles.filterLabel}>Ward</label>
                <select
                  className={styles.filterSelect}
                  value={draftDistrict}
                  onChange={(e) => setDraftDistrict(e.target.value)}
                  disabled={!wardOptions.length}
                >
                  <option value="">All</option>
                  {wardOptions.map((w) => (
                    <option key={w} value={w}>
                      {w}
                    </option>
                  ))}
                </select>
              </div>

              <div className={styles.filterItem}>
                <label className={styles.filterLabel}>Status</label>
                <select
                  className={styles.filterSelect}
                  value={draftStatus}
                  onChange={(e) => setDraftStatus(e.target.value)}
                >
                  <option value="">All</option>
                  {/* ưu tiên show theo data nếu có, fallback 3 option nếu trống */}
                  {(statusOptions.length ? statusOptions : ["ACTIVE", "INACTIVE", "MAINTENANCE"]).map((s) => (
                    <option key={s} value={s}>
                      {s}
                    </option>
                  ))}
                </select>
              </div>
            </div>

            <div className={styles.filterActions}>
              <button
                type="button"
                className={`${styles.btnOutline} ${styles.btnSoftPrimary}`}
                onClick={onClearFilters}
              >
                Clear
              </button>
              <button type="button" className={styles.btnPrimary} onClick={onApplyFilters}>
                Apply
              </button>
            </div>
          </div>
        )}

        {/* ===== Result Row ===== */}
        <div className={styles.resultRow}>
          <div className={styles.resultCount}>
            {loading ? "Đang tải..." : `Đã tìm thấy ${pageData.total} sân`}
          </div>
          {error ? <div className={styles.errorText}>{error}</div> : null}
        </div>

        {/* ===== List (cards giữ layout cũ) ===== */}
        {loading && <div className={styles.stateText}>Đang tải dữ liệu...</div>}
        {!loading && !error && pageData.items.length === 0 && (
          <div className={styles.stateText}>Không có sân phù hợp.</div>
        )}

        {!loading &&
          !error &&
          pageData.items.map((c) => (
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
                <button className={styles.btnPrimaryWide} type="button" onClick={() => onManageSlots(c)}>
                  Manage Slots &amp; Pricing
                </button>
                <button className={styles.btnOutlineWide} type="button" onClick={() => onViewBookings(c)}>
                  View Bookings
                </button>
              </div>
            </section>
          ))}

        {/* ===== Pagination UI ===== */}
        {!loading && !error && pageData.total > 0 && (
          <div className={styles.pagination}>
            <button
              type="button"
              className={styles.pageNav}
              onClick={() => setPage((p) => Math.max(1, p - 1))}
              disabled={!canPrev}
              aria-label="Previous page"
            >
              ‹
            </button>

            <div className={styles.pageNums}>
              {pageItems.map((it, idx) =>
                it === "..." ? (
                  <span className={styles.ellipsis} key={`e-${idx}`}>
                    …
                  </span>
                ) : (
                  <button
                    key={it}
                    type="button"
                    className={`${styles.pageBtn} ${it === pageData.page ? styles.pageActive : ""}`}
                    onClick={() => setPage(it)}
                  >
                    {it}
                  </button>
                )
              )}
            </div>

            <button
              type="button"
              className={styles.pageNav}
              onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
              disabled={!canNext}
              aria-label="Next page"
            >
              ›
            </button>
          </div>
        )}
      </div>

      <CourtFooter />
    </div>
  );
}