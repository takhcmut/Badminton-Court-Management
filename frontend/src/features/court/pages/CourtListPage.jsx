import { useEffect, useMemo, useState } from "react";
import { FaFilter, FaMagnifyingGlass } from "react-icons/fa6";
import { Container } from "../../../shared/components/Container";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { getCourts } from "../api/courtApi";
import { CourtHeader } from "../components/CourtHeader";
import { CourtCard } from "../components/CourtCard";
import styles from "./CourtListPage.module.css";
import { CourtFooter } from "../components/CourtFooter";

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
  // chấp nhận nhiều kiểu PagedResponse để FE không chết nếu BE đổi tên field
  const d = details || {};
  const items = d.items || d.content || [];
  const total =
    (typeof d.total === "number" && d.total) ||
    (typeof d.totalElements === "number" && d.totalElements) ||
    0;

  // page BE là 0-based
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
const STATUS_META = {
  ACTIVE: { label: "Active", cls: "statusActive" },
  INACTIVE: { label: "Inactive", cls: "statusInactive" },
  MAINTENANCE: { label: "Maintenance", cls: "statusMaintenance" },
};

export function getStatusMeta(status) {
  const key = String(status || "").toUpperCase();
  return STATUS_META[key] || { label: key || "Unknown", cls: "statusUnknown" };
}

export const statusOptions = [
  { value: "", label: "All" },
  { value: "ACTIVE", label: "Active" },
  { value: "INACTIVE", label: "Inactive" },
  { value: "MAINTENANCE", label: "Maintenance" },
];

/**
 * role:
 * - "GUEST" (default)
 * - "OWNER"
 */
export function CourtListPage({ role = "GUEST" }) {
  const isOwner = role === "OWNER";

  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  // ===== Filters (đúng theo DTO: city / district / ward) =====
  const [city, setCity] = useState("");
  const [ward, setWard] = useState("");
  const [status, setStatus] = useState(""); // "" = All
  const [district, setDistrict] = useState("");

  const [draftCity, setDraftCity] = useState("");
  const [draftWard, setDraftWard] = useState("");
  const [draftStatus, setDraftStatus] = useState("");

  const [showFilters, setShowFilters] = useState(false);

  const [page, setPage] = useState(1);

  const limit = 12;

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  // GIỮ shape pageData như bạn đang dùng (page 1-based cho UI)
  const [pageData, setPageData] = useState({ items: [], total: 0, page: 1, limit });

  // q đổi => về page 1
  useEffect(() => {
    setPage(1);
  }, [debouncedQ]);

  // ====== PARAMS: map đúng BE ======
  const queryParams = useMemo(() => {
    const page0 = Math.max(0, page - 1);

    const cityTrim = typeof city === "string" ? city.trim() : "";
    const wardTrim = typeof ward === "string" ? ward.trim() : "";
    const statusTrim = typeof status === "string" ? status.trim() : "";
    const keywordTrim = typeof debouncedQ === "string" ? debouncedQ.trim() : "";

    return {
      keyword: keywordTrim ? keywordTrim : undefined,
      city: cityTrim ? cityTrim : undefined,
      ward: wardTrim ? wardTrim : undefined,
      status: statusTrim ? statusTrim : undefined,
      page: page0,
      size: limit,
    };
}, [debouncedQ, city, ward, status, page, limit]);

  useEffect(() => {
    let cancelled = false;

    async function run() {
      setLoading(true);
      setError("");

      try {
        const res = await getCourts(queryParams);
        const details = res?.data ?? res?.details ?? res;

        const norm = normalizePaged(details, limit);

        const nextPageData = {
          items: norm.items || [],
          total: norm.total || 0,
          page: (norm.page0 || 0) + 1,
          limit: norm.size || limit,
        };

        if (!cancelled) setPageData(nextPageData);
      } catch (e) {
        if (!cancelled) setError(e?.message || "Có lỗi xảy ra");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    run();
    return () => {
      cancelled = true;
    };
  }, [queryParams, limit]);

  // ===== Options lấy từ dữ liệu BE trả về (KHÔNG parse addressLine) =====
  const provinceOptions = useMemo(() => {
    const s = new Set();
    for (const c of pageData.items || []) {
      const v = String(c?.city || "").trim();
      if (v) s.add(v);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [pageData.items]);

  const wardOptions = useMemo(() => {
    if (!draftCity) return [];

    const s = new Set();
    for (const c of pageData.items || []) {
      const cCity = String(c?.city || "").trim();
      const w = String(c?.ward || "").trim();

      if (!w) continue;
      if (cCity !== draftCity) continue;

      s.add(w);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [pageData.items, draftCity]);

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

  const statusOptions = useMemo(() => {
    if (isOwner) {
      return [
        { value: "", label: "All" },
        { value: "ACTIVE", label: "ACTIVE" },
        { value: "INACTIVE", label: "INACTIVE" },
        { value: "MAINTENANCE", label: "MAINTENANCE" },
      ];
    }
    return [
      { value: "", label: "All" },
      { value: "ACTIVE", label: "ACTIVE" },
      { value: "MAINTENANCE", label: "MAINTENANCE" },
    ];
  }, [isOwner]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <section className={styles.searchSection}>
          <h1 className={styles.h1}>Find courts</h1>
          <p className={styles.subtitle}>Book badminton courts across Ho Chi Minh City</p>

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
              <FaFilter /> Filters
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
                    <option value="">{draftCity ? "All" : "Select province first"}</option>
                    {wardOptions.map((w) => (
                      <option key={w} value={w}>
                        {w}
                      </option>
                    ))}
                  </select>
                </div>

                <div className={styles.filterItem}>
                  <label className={styles.filterLabel}>Status</label>
                  <select className={styles.filterSelect} value={draftStatus} onChange={(e) => setDraftStatus(e.target.value)}>
                    {(statusOptions?.length
                      ? statusOptions
                      : [
                          { value: "", label: "All" },
                          { value: "ACTIVE", label: "Active" },
                          { value: "INACTIVE", label: "Inactive" },
                          { value: "MAINTENANCE", label: "Maintenance" },
                        ]
                    ).map((o) => (
                      <option key={o.value} value={o.value}>
                        {o.label}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className={styles.filterActions}>
                <button type="button" className={`${styles.btnOutline} ${styles.btnSoftPrimary}`} onClick={onClearFilters}>
                  Clear
                </button>
                <button type="button" className={styles.btnPrimary} onClick={onApplyFilters}>
                  Apply
                </button>
              </div>
            </div>
          )}

          <div className={styles.resultRow}>
            <div className={styles.resultCount}>{loading ? "Loading..." : `Found ${pageData.total} courts`}</div>
            {error ? <div className={styles.errorText}>{error}</div> : null}
          </div>

          {loading && <div style={{ padding: "10px 0" }}>Loading data...</div>}
          {!loading && !error && (pageData.items?.length || 0) === 0 && (
            <div style={{ padding: "10px 0" }}>No courts found.</div>
          )}

          <div className={styles.courtGrid}>
            {(pageData.items || []).map((c) => {
              const st = String(c?.status || "").toUpperCase();
              const canBook = st === "ACTIVE";
              return (
                <CourtCard
                  key={c.id}
                  court={c}
                  canBook={canBook}
                  onBook={() => {
                    if (!canBook) return;
                    alert(`Booking: ${c.name}`);
                  }}
                />
              );
            })}
          </div>

          {!loading && !error && (pageData.total || 0) > 0 && (
            <div className={styles.pg_pagination}>
              <button
                type="button"
                className={styles.pg_pageNav}
                onClick={() => setPage((p) => Math.max(1, p - 1))}
                disabled={!canPrev}
                aria-label="Previous page"
              >
                ‹
              </button>

              <div className={styles.pg_pageNums}>
                {pageItems.map((it, idx) =>
                  it === "..." ? (
                    <span className={styles.pg_ellipsis} key={`e-${idx}`}>
                      …
                    </span>
                  ) : (
                    <button
                      key={it}
                      type="button"
                      className={`${styles.pg_pageBtn} ${it === page ? styles.pg_pageActive : ""}`}
                      onClick={() => setPage(it)}
                    >
                      {it}
                    </button>
                  )
                )}
              </div>

              <button
                type="button"
                className={styles.pg_pageNav}
                onClick={() => setPage((p) => Math.min(totalPages, p + 1))}
                disabled={!canNext}
                aria-label="Next page"
              >
                ›
              </button>
            </div>
          )}
        </section>
      </Container>

      <CourtFooter />
    </div>
  );
}