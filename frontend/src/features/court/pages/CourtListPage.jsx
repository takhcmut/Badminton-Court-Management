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

  // dedupe (safety)
  return items.filter((v, i) => items.indexOf(v) === i);
}

export function CourtListPage() {
  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  const [city, setCity] = useState("");
  const [district, setDistrict] = useState("");
  const [status, setStatus] = useState("");

  const [draftCity, setDraftCity] = useState("");
  const [draftDistrict, setDraftDistrict] = useState("");
  const [draftStatus, setDraftStatus] = useState("");

  const [showFilters, setShowFilters] = useState(false);

  const [page, setPage] = useState(1);
  const limit = 12;

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [pageData, setPageData] = useState({ items: [], total: 0, page: 1, limit });

  // Khi q thay đổi => về page 1 (filters apply/clear cũng set page)
  useEffect(() => {
    setPage(1);
  }, [debouncedQ]);

  const queryParams = useMemo(
    () => ({
      q: debouncedQ,
      city: city || undefined,
      district: district || undefined,
      status: status || undefined,
      page,
      limit,
    }),
    [debouncedQ, city, district, status, page]
  );

  useEffect(() => {
    let cancelled = false;

    async function run() {
      setLoading(true);
      setError("");

      try {
        const res = await getCourts(queryParams);
        if (!res.success) throw new Error(res.message || "Request failed");
        if (!cancelled) setPageData(res.data);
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
  }, [queryParams]);

  const provinceOptions = useMemo(() => {
    const s = new Set();
    for (const c of pageData.items || []) {
      const v = (c?.city || "").trim();
      if (v) s.add(v);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [pageData.items]);

  const wardOptions = useMemo(() => {
    const s = new Set();
    for (const c of pageData.items || []) {
      const cCity = (c?.city || "").trim();
      const cWard = (c?.district || "").trim();
      if (!cWard) continue;
      if (!draftCity || cCity === draftCity) s.add(cWard);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [pageData.items, draftCity]);

  useEffect(() => {
    if (showFilters) {
      setDraftCity(city);
      setDraftDistrict(district);
      setDraftStatus(status);
    }
  }, [showFilters, city, district, status]);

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

  const totalPages = Math.max(1, Math.ceil((pageData.total || 0) / limit));
  const canPrev = page > 1;
  const canNext = page < totalPages;

  const pageItems = useMemo(() => buildPageItems(page, totalPages), [page, totalPages]);

  useEffect(() => {
    if (!loading && !error && page > totalPages) setPage(totalPages);
  }, [totalPages, loading, error]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <section className={styles.searchSection}>
          <h1 className={styles.h1}>Tìm sân</h1>
          <p className={styles.subtitle}>Book badminton courts across Ho Chi Minh City</p>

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

            <button type="button" className={styles.filterBtn} onClick={() => setShowFilters((v) => !v)}>
              <FaFilter /> Bộ lọc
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
                  <select className={styles.filterSelect} value={draftStatus} onChange={(e) => setDraftStatus(e.target.value)}>
                    <option value="">All</option>
                    <option value="ACTIVE">ACTIVE</option>
                    <option value="INACTIVE">INACTIVE</option>
                    <option value="MAINTENANCE">MAINTENANCE</option>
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
            <div className={styles.resultCount}>{loading ? "Đang tải..." : `Đã tìm thấy ${pageData.total} sân`}</div>
            {error ? <div className={styles.errorText}>{error}</div> : null}
          </div>

          {loading && <div style={{ padding: "10px 0" }}>Đang tải dữ liệu...</div>}
          {!loading && !error && (pageData.items?.length || 0) === 0 && <div style={{ padding: "10px 0" }}>Không có sân phù hợp.</div>}

          <div className={styles.courtGrid}>
            {(pageData.items || []).map((c) => (
              <CourtCard key={c.id} court={c} onBook={() => alert(`Booking: ${c.name}`)} />
            ))}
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