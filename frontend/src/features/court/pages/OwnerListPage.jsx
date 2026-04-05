import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { FaMagnifyingGlass } from "react-icons/fa6";
import styles from "./OwnerListPage.module.css";
import { formatVndCompact, formatPricePerHour } from "../../../shared/utils/formatters";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { IconLocation } from "../components/icons/IconLocation";
import { IconEdit } from "../components/icons/IconEdit";
import { IconStar } from "../components/icons/IconStar";
import { IconTrash } from "../components/icons/IconTrash";
import { CourtHeader } from "../components/CourtHeader";
import { getCourtFilterOptions } from "../api/publicCourtApi";
import { deleteCourt } from "../api/courtCommandApi";
import { getCourtsForOwner } from "../api/ownerCourtApi";
import { CourtFooter } from "../components/CourtFooter";
import { IconFilter } from "../components/icons/IconFilter";
import { getCurrentUserId } from "../../auth/utils/authStorage";

/** ---------- Helpers ---------- */
function buildPageItems(page, totalPages) {
  if (totalPages <= 1) return [1];

  const items = [];
  const push = (v) => items.push(v);

  const start = Math.max(1, page - 1);
  const end = Math.min(totalPages, page + 1);

  push(1);

  if (start > 2) push("...");

  for (let p = start; p <= end; p++) {
    if (p !== 1 && p !== totalPages) push(p);
  }

  if (end < totalPages - 1) push("...");

  if (totalPages !== 1) push(totalPages);
  return items.filter((v, i) => items.indexOf(v) === i);
}

function normalizePaged(details, fallbackLimit) {
  const d = details || {};
  const items = d.items || d.content || [];
  const total =
    (typeof d.total === "number" && d.total) ||
    (typeof d.totalElements === "number" && d.totalElements) ||
    0;

  const page0 =
    (typeof d.page === "number" && d.page) ||
    (typeof d.number === "number" && d.number) ||
    0;

  const size =
    (typeof d.size === "number" && d.size) ||
    (typeof d.limit === "number" && d.limit) ||
    fallbackLimit;

  return { items, total, page0, size };
}

function buildAddress(c) {
  const line = String(c?.addressLine || "").trim();
  const ward = String(c?.ward || "").trim();
  const district = String(c?.district || "").trim();
  const city = String(c?.city || "").trim();

  const tail = [ward, district, city].filter(Boolean).join(", ");
  if (!line) return tail;
  if (!tail) return line;
  return `${line}, ${tail}`;
}

function getStatusMeta(statusRaw) {
  const s = String(statusRaw || "").trim().toUpperCase();
  switch (s) {
    case "ACTIVE":
      return { label: "ACTIVE", cls: "badgeActive" };
    case "INACTIVE":
      return { label: "INACTIVE", cls: "badgeInactive" };
    case "MAINTENANCE":
      return { label: "MAINTENANCE", cls: "badgeMaintenance" };
    default:
      return { label: s || "-", cls: "badgeDefault" };
  }
}

function toOwnerRow(c) {
  const open = String(c?.openTime || "").trim();
  const close = String(c?.closeTime || "").trim();
  const st = getStatusMeta(c?.status);

  return {
    id: c?.id,
    name: c?.name,
    address: buildAddress(c),

    rating: c?.rating ?? c?.avgRating ?? 0,
    reviews: c?.totalReviews ?? c?.reviewCount ?? 0,

    operatingHours: open && close ? `${open} - ${close}` : "-",
    basePriceVndPerHour: c?.hourlyRate ?? c?.baseHourlyRate ?? 0,
    amenitiesCount: c?.amenitiesCount ?? 0,

    activeBookings: 0,
    revenueVnd: 0,

    city: String(c?.city || "").trim(),
    ward: String(c?.ward || "").trim(),
    district: String(c?.district || "").trim(),
    status: String(c?.status || "").trim(),

    statusLabel: st.label,
    statusCls: st.cls,

    raw: c,
  };
}

export function OwnerListPage() {
  const navigate = useNavigate();
  const ownerId = getCurrentUserId();

  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  const [city, setCity] = useState("");
  const [ward, setWard] = useState("");
  const [status, setStatus] = useState("");
  const [district, setDistrict] = useState("");

  const [draftCity, setDraftCity] = useState("");
  const [draftWard, setDraftWard] = useState("");
  const [draftStatus, setDraftStatus] = useState("");

  const [showFilters, setShowFilters] = useState(false);

  const [page, setPage] = useState(1);
  const limit = 6;

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const [pageData, setPageData] = useState({
    items: [],
    total: 0,
    page: 1,
    limit,
  });

  const [filterAgg, setFilterAgg] = useState({
    cities: [],
    districtsByCity: {},
    wardsByCity: {},
    statuses: [],
  });

  useEffect(() => {
    setPage(1);
  }, [debouncedQ]);

  const queryParams = useMemo(() => {
    const page0 = Math.max(0, page - 1);

    const cityTrim = typeof city === "string" ? city.trim() : "";
    const wardTrim = typeof ward === "string" ? ward.trim() : "";
    const districtTrim = typeof district === "string" ? district.trim() : "";
    const statusTrim = typeof status === "string" ? status.trim() : "";
    const keywordTrim = typeof debouncedQ === "string" ? debouncedQ.trim() : "";

    return {
      keyword: keywordTrim || undefined,
      city: cityTrim || undefined,
      ward: wardTrim || undefined,
      district: districtTrim || undefined,
      status: statusTrim || undefined,
      page: page0,
      size: limit,
    };
  }, [debouncedQ, city, ward, district, status, page, limit]);

  useEffect(() => {
    let cancelled = false;

    async function run() {
      if (!ownerId) {
        setError("Invalid token");
        setPageData({ items: [], total: 0, page: 1, limit });
        return;
      }

      setLoading(true);
      setError("");

      try {
        const res = await getCourtsForOwner(ownerId, queryParams);
        if (!res.success) throw new Error(res.message || "Request failed");

        const mapped = (res.data?.items || []).map(toOwnerRow);

        const details = {
          items: mapped,
          total: res.data?.total ?? 0,
          page: queryParams.page ?? 0,
          size: queryParams.size ?? limit,
        };

        const norm = normalizePaged(details, limit);

        if (!cancelled) {
          setPageData({
            items: norm.items || [],
            total: norm.total || 0,
            page: (norm.page0 || 0) + 1,
            limit: norm.size || limit,
          });
        }
      } catch (e) {
        if (!cancelled) {
          setError(e?.message || "Something went wrong");
          setPageData({ items: [], total: 0, page: 1, limit });
        }
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    run();

    return () => {
      cancelled = true;
    };
  }, [ownerId, queryParams, limit]);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      try {
        const res = await getCourtFilterOptions();
        const data = res?.data || {};

        if (cancelled) return;

        setFilterAgg({
          cities: Array.isArray(data.cities) ? data.cities : [],
          districtsByCity:
            data.districtsByCity && typeof data.districtsByCity === "object"
              ? data.districtsByCity
              : {},
          wardsByCity:
            data.wardsByCity && typeof data.wardsByCity === "object"
              ? data.wardsByCity
              : {},
          statuses: Array.isArray(data.statuses) ? data.statuses : [],
        });
      } catch {
        if (!cancelled) {
          setFilterAgg({
            cities: [],
            districtsByCity: {},
            wardsByCity: {},
            statuses: [],
          });
        }
      }
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  const provinceOptions = useMemo(() => {
    if ((filterAgg.cities || []).length) {
      return [...filterAgg.cities].sort((a, b) => a.localeCompare(b, "vi"));
    }

    const s = new Set();
    for (const it of pageData.items || []) {
      const c = String(it?.city || "").trim();
      if (c) s.add(c);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [filterAgg.cities, pageData.items]);

  const wardOptions = useMemo(() => {
    if (!draftCity) return [];

    const fromAgg = filterAgg.wardsByCity?.[draftCity];
    if (Array.isArray(fromAgg) && fromAgg.length) {
      return [...fromAgg].sort((a, b) => a.localeCompare(b, "vi"));
    }

    const s = new Set();
    for (const it of pageData.items || []) {
      const c = String(it?.city || "").trim();
      const w = String(it?.ward || "").trim();
      if (!c || !w) continue;
      if (c !== draftCity) continue;
      s.add(w);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [filterAgg.wardsByCity, draftCity, pageData.items]);

  const statusOptions = useMemo(() => {
    const backendStatuses = Array.isArray(filterAgg.statuses) ? filterAgg.statuses : [];

    if (backendStatuses.length) {
      const normalized = backendStatuses
        .map((s) => String(s || "").trim().toUpperCase())
        .filter(Boolean);

      return [
        { value: "", label: "All" },
        ...normalized.map((s) => ({ value: s, label: s })),
      ];
    }

    return [
      { value: "", label: "All" },
      { value: "ACTIVE", label: "ACTIVE" },
      { value: "INACTIVE", label: "INACTIVE" },
      { value: "MAINTENANCE", label: "MAINTENANCE" },
    ];
  }, [filterAgg.statuses]);

  useEffect(() => {
    if (showFilters) {
      setDraftCity(city);
      setDraftWard(ward);
      setDraftStatus(status);
    }
  }, [showFilters, city, ward, status]);

  const onApplyFilters = () => {
    setCity(draftCity);
    setWard(draftWard);
    setStatus(draftStatus);
    setPage(1);
    setShowFilters(false);
  };

  const onClearFilters = () => {
    setDraftCity("");
    setDraftWard("");
    setDraftStatus("");

    setCity("");
    setWard("");
    setStatus("");
    setPage(1);
  };

  const totalPages = Math.max(1, Math.ceil((pageData.total || 0) / limit));
  const canPrev = page > 1;
  const canNext = page < totalPages;
  const pageItems = useMemo(() => buildPageItems(page, totalPages), [page, totalPages]);

  useEffect(() => {
    if (!loading && !error && page > totalPages) setPage(totalPages);
  }, [totalPages, loading, error, page]);

  const stats = useMemo(() => {
    const totalCourts = pageData.total || 0;
    return { totalCourts, activeBookings: 0, revenueVnd: 0 };
  }, [pageData.total]);

  const onAddCourt = () => navigate("/owner/courts/new");

  const onEdit = (court) => {
    navigate(`/owner/courts/${court.id}/edit`, {
      state: { initialValues: court.raw ?? court },
    });
  };

  const onDelete = async (court) => {
    const ok = window.confirm(`Delete court "${court.name}"?`);
    if (!ok) return;

    setLoading(true);
    setError("");

    try {
      const res = await deleteCourt(court.id);
      if (!res.success) throw new Error(res.message || "Delete failed");

      const reload = await getCourtsForOwner(ownerId, queryParams);
      if (!reload.success) throw new Error(reload.message || "Reload failed");

      const mapped = (reload.data?.items || []).map(toOwnerRow);

      setPageData({
        items: mapped,
        total: reload.data?.total ?? 0,
        page: reload.data?.page ?? (queryParams.page ?? 0) + 1,
        limit: reload.data?.limit ?? limit,
      });
    } catch (e) {
      setError(e?.message || "Something went wrong");
    } finally {
      setLoading(false);
    }
  };

  const onManageSlots = (court) => {
    navigate(`/owner/courts/${court.id}/pricing`);
  };

  const onViewBookings = (court) => {
    navigate(`/owner/courts/${court.id}/bookings`, {
      state: { court },
    });
  };

  const onViewSchedule = () => {
    navigate("/owner/courts/schedule");
  };

  return (
    <div className={styles.wrap}>
      <CourtHeader value="OWNER" />

      <div className={styles.page}>
        <div className={styles.headRow}>
          <div className={styles.headLeft}>
            <h1>My Courts</h1>
            <p>Manage your badminton courts and facilities</p>
          </div>

          <div className={styles.headActions}>
            <button className={styles.btnSchedule} type="button" onClick={onViewSchedule}>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M7 2a1 1 0 0 1 1 1v1h8V3a1 1 0 1 1 2 0v1h1a3 3 0 0 1 3 3v11a3 3 0 0 1-3 3H5a3 3 0 0 1-3-3V7a3 3 0 0 1 3-3h1V3a1 1 0 0 1 1-1Zm12 8H5v8a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-8ZM6 6a1 1 0 0 0-1 1v1h14V7a1 1 0 0 0-1-1h-1v1a1 1 0 1 1-2 0V6H8v1a1 1 0 1 1-2 0V6H6Z" />
              </svg>
              View Schedule
            </button>

            <button className={styles.btnAdd} type="button" onClick={onAddCourt}>
              <svg viewBox="0 0 24 24" aria-hidden="true">
                <path d="M11 5a1 1 0 1 1 2 0v6h6a1 1 0 1 1 0 2h-6v6a1 1 0 1 1-2 0v-6H5a1 1 0 1 1 0-2h6V5z" />
              </svg>
              Add Court
            </button>
          </div>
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

        <div className={styles.searchBarWrapper}>
          <div className={styles.searchInputGroup}>
            <FaMagnifyingGlass className={styles.searchIcon} />
            <input
              className={styles.searchInput}
              placeholder="Search courts..."
              value={q}
              onChange={(e) => setQ(e.target.value)}
            />
          </div>

          <button type="button" className={styles.filterBtn} onClick={() => setShowFilters((v) => !v)}>
            <IconFilter className={styles.filterIcon} /> Filters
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
                    setDraftWard("");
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
                  value={draftWard}
                  onChange={(e) => setDraftWard(e.target.value)}
                  disabled={!draftCity}
                >
                  <option value="">{draftCity ? "All" : "Select a province first"}</option>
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
                  {statusOptions.map((o) => (
                    <option key={o.value} value={o.value}>
                      {o.label}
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

        <div className={styles.resultRow}>
          <div className={styles.resultCount}>Found {pageData.total} courts</div>
          {error ? <div className={styles.errorText}>{error}</div> : null}
        </div>

        {loading && <div className={styles.stateText}>Loading data...</div>}
        {!loading && !error && (pageData.items?.length || 0) === 0 && (
          <div className={styles.stateText}>No matching courts found.</div>
        )}

        {!loading &&
          !error &&
          (pageData.items || []).map((c) => (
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

                  <div className={styles.detail}>
                    <span className={styles.k}>Status</span>
                    <span className={styles.v}>{c.status || ""}</span>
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

        {!loading && !error && (pageData.total || 0) > 0 && (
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
                    className={`${styles.pageBtn} ${it === page ? styles.pageActive : ""}`}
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