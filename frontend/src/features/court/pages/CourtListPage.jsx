import React, { useEffect, useMemo, useState } from "react";
import { FaFilter, FaMagnifyingGlass, FaMagnifyingGlassLocation } from "react-icons/fa6";
import { Container } from "../../../shared/components/Container";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { getCourts } from "../api/courtApi";
import { RoleSwitch } from "../components/RoleSwitch";
import { CourtCard } from "../components/CourtCard";
import styles from "./CourtListPage.module.css";

export function CourtListPage() {
  const [role, setRole] = useState("PLAYER");
  const [q, setQ] = useState("");
  const debouncedQ = useDebounce(q, 300);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [pageData, setPageData] = useState({ items: [], total: 0, page: 1, limit: 12 });

  const queryParams = useMemo(
    () => ({ q: debouncedQ, role, page: 1, limit: 12 }),
    [debouncedQ, role]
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
        if (!cancelled) setError(e.message || "Có lỗi xảy ra");
      } finally {
        if (!cancelled) setLoading(false);
      }
    }

    run();
    return () => {
      cancelled = true;
    };
  }, [queryParams]);

  const onBook = (court) => {
    // demo action (sau này điều hướng sang booking feature)
    alert(`Booking: ${court.name}`);
  };

  return (
    <div className={styles.page}>
      <Container className={styles.container}>
        <header className={styles.header}>
          <div className={styles.logo}>
            <div className={styles.logoIcon}>
              <FaMagnifyingGlassLocation />
            </div>
            <span>Court Booking</span>
          </div>

          <RoleSwitch value={role} onChange={setRole} />
        </header>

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
              onClick={() => alert("Demo: mở bộ lọc")}
            >
              <FaFilter /> Bộ lọc
            </button>
          </div>

          <div className={styles.resultRow}>
            <div className={styles.resultCount}>
              {loading ? "Đang tải..." : `Đã tìm thấy ${pageData.total} sân`}
            </div>
            {error ? <div className={styles.errorText}>{error}</div> : null}
          </div>
            <div className={styles.courtGrid}>
            {pageData.items.map((c) => (
                <CourtCard key={c.id} court={c} onBook={onBook} />
            ))}
            </div>
        </section>
      </Container>
    </div>
  );
}
