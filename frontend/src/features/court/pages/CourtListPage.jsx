import React, { useEffect, useMemo, useState } from "react";
import { FaFilter, FaMagnifyingGlass } from "react-icons/fa6";
import { Container } from "../../../shared/components/Container";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { getCourts } from "../api/courtApi";
import { CourtHeader } from "../components/CourtHeader";
import { CourtCard } from "../components/CourtCard";
import styles from "./CourtListPage.module.css";

export function CourtListPage() {
  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  const [city, setCity] = useState("");
  const [district, setDistrict] = useState("");
  const [status, setStatus] = useState(""); // "", "ACTIVE", "INACTIVE", ...

  const [showFilters, setShowFilters] = useState(false);

  const [page, setPage] = useState(1);
  const limit = 12;

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [pageData, setPageData] = useState({ items: [], total: 0, page: 1, limit });

  useEffect(() => {
    setPage(1);
  }, [debouncedQ, city, district, status]);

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

  const onClearFilters = () => {
    setCity("");
    setDistrict("");
    setStatus("");
    setPage(1);
  };

  const canPrev = page > 1;
  const canNext = pageData.items.length === limit;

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

            <button
              type="button"
              className={styles.filterBtn}
              onClick={() => setShowFilters((v) => !v)}
            >
              <FaFilter /> Bộ lọc
            </button>
          </div>

          {showFilters && (
            <div className={styles.filterPanel}>
              <div className={styles.filterRow}>
                <div className={styles.filterItem}>
                  <label className={styles.filterLabel}>City</label>
                  <input
                    className={styles.filterInput}
                    placeholder="VD: Hồ Chí Minh"
                    value={city}
                    onChange={(e) => setCity(e.target.value)}
                  />
                </div>

                <div className={styles.filterItem}>
                  <label className={styles.filterLabel}>District</label>
                  <input
                    className={styles.filterInput}
                    placeholder="VD: Quận 7"
                    value={district}
                    onChange={(e) => setDistrict(e.target.value)}
                  />
                </div>

                <div className={styles.filterItem}>
                  <label className={styles.filterLabel}>Status</label>
                  <select
                    className={styles.filterSelect}
                    value={status}
                    onChange={(e) => setStatus(e.target.value)}
                  >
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
                <button type="button" className={styles.btnOutline} onClick={() => setShowFilters(false)}>
                  Close
                </button>
              </div>
            </div>
          )}

          <div className={styles.resultRow}>
            <div className={styles.resultCount}>
              {loading ? "Đang tải..." : `Đã tìm thấy ${pageData.total} sân`}
            </div>
            {error ? <div className={styles.errorText}>{error}</div> : null}
          </div>

          <div className={styles.courtGrid}>
            {pageData.items.map((c) => (
              <CourtCard key={c.id} court={c} onBook={() => alert(`Booking: ${c.name}`)} />
            ))}
          </div>
          {/* Vẫn chưa bổ sung vào figma */}
          {/* {!loading && !error && pageData.total > 0 && (
            <div className={styles.pagination}>
              <button
                type="button"
                className={styles.btnOutline}
                disabled={!canPrev}
                onClick={() => setPage((p) => Math.max(1, p - 1))}
              >
                Prev
              </button>
              <span className={styles.pageText}>
                Page {pageData.page}
              </span>
              <button
                type="button"
                className={styles.btnOutline}
                disabled={!canNext}
                onClick={() => setPage((p) => p + 1)}
              >
                Next
              </button>
            </div>
          )} */}
        </section>
      </Container>
    </div>
  );
}