import { useEffect, useMemo, useState } from "react";
import { Funnel, Search } from "lucide-react";
import { useNavigate } from "react-router-dom";
import { Container } from "../../../shared/components/Container";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import { useAuthSession } from "../../../shared/hooks/useAuthSession";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { getClubFilterOptions, getExploreClubs } from "../api/clubApi";
import { ClubCard } from "../components/ClubCard";
import { SKILL_LEVEL_OPTIONS } from "../components/ClubSkillBadge";
import styles from "./ExploreClubsPage.module.css";

function FilterGroup({ label, options, selected, onSelect }) {
  return (
    <div className={styles.filterGroup}>
      <div className={styles.filterLabel}>{label}</div>
      <div className={styles.filterPills}>
        {options.map((option) => {
          const active = selected === option.value;

          return (
            <button
              key={option.value || option.label}
              type="button"
              className={`${styles.filterPill} ${active ? styles.filterPillActive : ""}`}
              onClick={() => onSelect(option.value)}
            >
              {option.label}
            </button>
          );
        })}
      </div>
    </div>
  );
}

export function ExploreClubsPage() {
  const navigate = useNavigate();
  const { loggedIn, roles } = useAuthSession();
  const isStaff = Array.isArray(roles)
    ? roles.map((role) => String(role).toUpperCase()).includes("STAFF")
    : false;

  const [keyword, setKeyword] = useState("");
  const debouncedKeyword = useDebounce(keyword, 250);
  const [skillLevel, setSkillLevel] = useState("");
  const [district, setDistrict] = useState("");
  const [showFilters, setShowFilters] = useState(true);

  const [items, setItems] = useState([]);
  const [total, setTotal] = useState(0);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const [filterOptions, setFilterOptions] = useState({
    skillLevels: [],
    districts: [],
  });

  useEffect(() => {
    let cancelled = false;

    (async () => {
      const result = await getClubFilterOptions();
      if (cancelled || !result?.success) return;
      setFilterOptions(result.data);
    })();

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    let cancelled = false;

    (async () => {
      setLoading(true);
      setError("");

      const result = await getExploreClubs({
        keyword: debouncedKeyword,
        skillLevel,
        district,
        size: 24,
      });

      if (cancelled) return;

      if (!result?.success) {
        setItems([]);
        setTotal(0);
        setError(result?.message || "Unable to load clubs.");
        setLoading(false);
        return;
      }

      setItems(Array.isArray(result?.data?.items) ? result.data.items : []);
      setTotal(Number(result?.data?.total || 0));
      setLoading(false);
    })();

    return () => {
      cancelled = true;
    };
  }, [debouncedKeyword, skillLevel, district]);

  const skillOptions = useMemo(() => {
    const raw = filterOptions.skillLevels?.length ? filterOptions.skillLevels : SKILL_LEVEL_OPTIONS;
    return [{ label: "All", value: "" }, ...raw.map((item) => ({ label: item, value: item }))];
  }, [filterOptions.skillLevels]);

  const districtOptions = useMemo(() => {
    const raw = Array.isArray(filterOptions.districts) ? filterOptions.districts : [];
    return [{ label: "All", value: "" }, ...raw.map((item) => ({ label: item, value: item }))];
  }, [filterOptions.districts]);

  return (
    <div className={styles.page}>
      <CourtHeader showNavigation navSection="clubs" />

      <Container className={styles.container}>
        <section className={styles.section}>
          <div className={styles.headingRow}>
            <div>
              <h1 className={styles.title}>Explore Clubs</h1>
              <p className={styles.subtitle}>Find and join badminton clubs in your area</p>
            </div>

            {loggedIn && !isStaff ? (
              <button
                type="button"
                className={styles.createButton}
                onClick={() => navigate("/clubs/new")}
              >
                Create Club
              </button>
            ) : null}
          </div>

          <div className={styles.searchRow}>
            <div className={styles.searchBox}>
              <Search className={styles.searchIcon} />
              <input
                className={styles.searchInput}
                value={keyword}
                onChange={(event) => setKeyword(event.target.value)}
                placeholder="Search clubs..."
              />
            </div>

            <button
              type="button"
              className={styles.filterToggle}
              onClick={() => setShowFilters((prev) => !prev)}
            >
              <Funnel className={styles.filterToggleIcon} />
              <span>Filters</span>
            </button>
          </div>

          {showFilters ? (
            <div className={styles.filterPanel}>
              <div className={styles.filterPanelTitle}>Filters</div>

              <FilterGroup
                label="Skill Level"
                options={skillOptions}
                selected={skillLevel}
                onSelect={setSkillLevel}
              />

              <FilterGroup
                label="District"
                options={districtOptions}
                selected={district}
                onSelect={setDistrict}
              />
            </div>
          ) : null}

          <div className={styles.resultCount}>{total} clubs found</div>

          {loading ? <div className={styles.feedback}>Loading clubs...</div> : null}
          {!loading && error ? <div className={styles.feedback}>{error}</div> : null}
          {!loading && !error && items.length === 0 ? (
            <div className={styles.feedback}>No clubs match your current filters.</div>
          ) : null}

          <div className={styles.grid}>
            {items.map((club) => (
              <ClubCard
                key={club.id}
                club={club}
                onView={() => navigate(`/clubs/${club.id}`)}
              />
            ))}
          </div>
        </section>
      </Container>

      <CourtFooter />
    </div>
  );
}
