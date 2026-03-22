import { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { getCourts, getCourtFilterOptions } from "../api/publicCourtApi";
import { CourtFooter } from "../components/CourtFooter";
import { CourtHeader } from "../components/CourtHeader";
import { CourtCard } from "../components/CourtCard";
import { IconFilter } from "../components/icons/IconFilter";
import { IconSearch } from "../components/icons/IconSearch";
import styles from "./CourtListPage.module.css";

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

const STATUS_META = {
  ACTIVE: { label: "Active", cls: "statusActive" },
  INACTIVE: { label: "Inactive", cls: "statusInactive" },
  MAINTENANCE: { label: "Maintenance", cls: "statusMaintenance" },
};

export function getStatusMeta(status) {
  const key = String(status || "").toUpperCase();
  return STATUS_META[key] || { label: key || "Unknown", cls: "statusUnknown" };
}

export function CourtListPage({ roles = [] }) {
  const navigate = useNavigate();
  const canSeeInactive = roles.includes("ADMIN") || roles.includes("STAFF");
  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  const [city, setCity] = useState("");
  const [ward, setWard] = useState("");
  const [status, setStatus] = useState("");

  const [draftCity, setDraftCity] = useState("");
  const [draftWard, setDraftWard] = useState("");
  const [draftStatus, setDraftStatus] = useState("");

  const [showFilters, setShowFilters] = useState(false);

  const [page, setPage] = useState(1);
  const limit = 12;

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

  useEffect(() => setPage(1), [debouncedQ]);

  const queryParams = useMemo(() => {
    const page0 = Math.max(0, page - 1);

    const keywordTrim = String(debouncedQ || "").trim();
    const cityTrim = String(city || "").trim();
    const wardTrim = String(ward || "").trim();
    const statusTrim = String(status || "").trim();

    return {
      keyword: keywordTrim || undefined,
      city: cityTrim || undefined,
      ward: wardTrim || undefined,
      status: statusTrim || undefined,
      page: page0,
      size: limit,
    };
  }, [debouncedQ, city, ward, status, page, limit]);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      setLoading(true);
      setError("");

      try {
        const res = await getCourts(queryParams);
        const data = res?.data || {};
        
        if (!cancelled) {
          setPageData({
            items: data.items || [],
            total: data.total || 0,
            page: data.page || 1,
            limit: data.limit || limit,
          });
        }
      } catch (e) {
        if (!cancelled) setError(e?.message || "Something went wrong.");
      } finally {
        if (!cancelled) setLoading(false);
      }
    })();

    return () => {
      cancelled = true;
    };
  }, [queryParams, limit]);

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
  
  const visibleItems = useMemo(() => {
    const items = Array.isArray(pageData.items) ? pageData.items : [];

    if (canSeeInactive) {
      return items;
    }

    return items.filter((c) => {
      const st = String(c?.status || "").toUpperCase();
      return st === "ACTIVE" || st === "MAINTENANCE";
    });
  }, [pageData.items, canSeeInactive]);

  const provinceOptions = useMemo(() => {
    if ((filterAgg.cities || []).length) {
      return [...filterAgg.cities].sort((a, b) => a.localeCompare(b, "vi"));
    }

    const s = new Set();
    for (const c of pageData.items || []) {
      const v = String(c?.city || "").trim();
      if (v) s.add(v);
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
    for (const c of pageData.items || []) {
      const cCity = String(c?.city || "").trim();
      const w = String(c?.ward || "").trim();
      if (!w) continue;
      if (cCity !== draftCity) continue;
      s.add(w);
    }
    return Array.from(s).sort((a, b) => a.localeCompare(b, "vi"));
  }, [filterAgg.wardsByCity, draftCity, pageData.items]);

  useEffect(() => {
    if (!showFilters) return;
    setDraftCity(city);
    setDraftWard(ward);
    setDraftStatus(status);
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

  const statusOptionsView = useMemo(() => {
    const backendStatuses = Array.isArray(filterAgg.statuses) ? filterAgg.statuses : [];

    const defaultVisibleStatuses = canSeeInactive
      ? ["ACTIVE", "INACTIVE", "MAINTENANCE"]
      : ["ACTIVE", "MAINTENANCE"];

    if (backendStatuses.length) {
      const normalized = [...new Set(
        backendStatuses
          .map((s) => String(s || "").trim().toUpperCase())
          .filter(Boolean)
      )];

      const visibleStatuses = normalized.filter((s) => defaultVisibleStatuses.includes(s));

      return [
        { value: "", label: "All" },
        ...visibleStatuses.map((s) => ({ value: s, label: s })),
      ];
    }

    return [
      { value: "", label: "All" },
      ...defaultVisibleStatuses.map((s) => ({ value: s, label: s })),
    ];
  }, [filterAgg.statuses, canSeeInactive]);

  return (
    <div className={styles.page}>
      <CourtHeader />

      <Container className={styles.container}>
        <section className={styles.searchSection}>
          <h1 className={styles.h1}>Find courts</h1>
          <p className={styles.subtitle}>Book badminton courts across Ho Chi Minh City</p>

          <div className={styles.searchBarWrapper}>
            <div className={styles.searchInputGroup}>
              <IconSearch className={styles.searchIcon} />
              <input
                className={styles.searchInput}
                placeholder="Search courts..."
                value={q}
                onChange={(e) => setQ(e.target.value)}
              />
            </div>

            <button
              type="button"
              className={styles.filterBtn}
              onClick={() => setShowFilters((prev) => !prev)}
            >
              <IconFilter className={styles.filterIcon} />
              <span>Filters</span>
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
                  <select
                    className={styles.filterSelect}
                    value={draftStatus}
                    onChange={(e) => setDraftStatus(e.target.value)}
                  >
                    {statusOptionsView.map((o) => (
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
            <div className={styles.resultCount}>Found {visibleItems.length} courts</div>
            {error ? <div className={styles.errorText}>{error}</div> : null}
          </div>

          {loading && <div style={{ padding: "10px 0" }}>Loading data...</div>}
          {!loading && !error && visibleItems.length === 0 && (
            <div style={{ padding: "10px 0" }}>No courts found.</div>
          )}
          
          <div className={styles.courtGrid}>
            {visibleItems.map((c) => {
              const st = String(c?.status || "").toUpperCase();
              const canBook = st === "ACTIVE";

              return (
                <CourtCard
                  key={c.id}
                  court={c}
                  canBook={canBook}
                  onBook={() => {
                    if (!canBook) return;
                    navigate(`/courts/${c.id}`, {
                      state: { court: c },
                    });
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