import { useEffect, useMemo, useState } from "react";
import {
  CalendarDays,
  FileWarning,
  MapPin,
  Pencil,
  Plus,
  Search,
  Star,
  Trash2,
} from "lucide-react";
import { useNavigate } from "react-router-dom";
import { CourtFooter } from "../components/CourtFooter";
import { CourtHeader } from "../components/CourtHeader";
import { deleteCourt } from "../api/courtCommandApi";
import {
  getMyOwnerCourts,
  getMyOwnerDashboardSummary,
} from "../api/ownerCourtApi";
import { getCourtFilterOptions } from "../api/publicCourtApi";
import {
  formatPricePerHour,
  formatVndCompact,
} from "../../../shared/utils/formatters";
import { useDebounce } from "../../../shared/hooks/useDebounce";
import styles from "./OwnerListPage.module.css";

function formatRating(value) {
  const numeric = Number(value || 0);
  return Number.isFinite(numeric) ? numeric.toFixed(1) : "0.0";
}

function buildAddress(court) {
  return [court?.addressLine, court?.ward, court?.district, court?.city]
    .filter(Boolean)
    .join(", ");
}

function normalizeCourt(court) {
  return {
    ...court,
    address: buildAddress(court),
    operatingHours:
      court?.openTime && court?.closeTime
        ? `${court.openTime} - ${court.closeTime}`
        : "Updating hours",
    reportCount: Number(court?.reportCount || 0),
  };
}

export function OwnerListPage() {
  const navigate = useNavigate();

  const [query, setQuery] = useState("");
  const [filters, setFilters] = useState({
    city: "",
    ward: "",
    status: "",
  });
  const [draftFilters, setDraftFilters] = useState({
    city: "",
    ward: "",
    status: "",
  });
  const [showFilters, setShowFilters] = useState(true);
  const [courts, setCourts] = useState([]);
  const [summary, setSummary] = useState({
    totalCourts: 0,
    activeBookings: 0,
    totalRevenue: 0,
    totalReports: 0,
  });
  const [filterOptions, setFilterOptions] = useState({
    cities: [],
    wardsByCity: {},
    statuses: [],
  });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  const debouncedQuery = useDebounce(query, 250);

  useEffect(() => {
    let cancelled = false;

    async function loadData() {
      setLoading(true);
      setError("");

      try {
        const [courtResult, summaryResult] = await Promise.all([
          getMyOwnerCourts({
            keyword: debouncedQuery || undefined,
            city: filters.city || undefined,
            ward: filters.ward || undefined,
            status: filters.status || undefined,
            page: 0,
            size: 24,
          }),
          getMyOwnerDashboardSummary(),
        ]);

        if (cancelled) return;

        if (!courtResult?.success) {
          setError(courtResult?.message || "Unable to load your courts.");
          setCourts([]);
        } else {
          setCourts(
            Array.isArray(courtResult?.data?.items)
              ? courtResult.data.items.map(normalizeCourt)
              : []
          );
        }

        setSummary({
          totalCourts: Number(summaryResult?.data?.totalCourts || 0),
          activeBookings: Number(summaryResult?.data?.activeBookings || 0),
          totalRevenue: Number(summaryResult?.data?.totalRevenue || 0),
          totalReports: Number(summaryResult?.data?.totalReports || 0),
        });
      } catch (err) {
        if (cancelled) return;
        setError(err?.message || "Unable to load your courts.");
        setCourts([]);
        setSummary({
          totalCourts: 0,
          activeBookings: 0,
          totalRevenue: 0,
          totalReports: 0,
        });
      } finally {
        if (!cancelled) {
          setLoading(false);
        }
      }
    }

    loadData();

    return () => {
      cancelled = true;
    };
  }, [debouncedQuery, filters.city, filters.ward, filters.status]);

  useEffect(() => {
    let cancelled = false;

    async function loadFilterOptions() {
      try {
        const result = await getCourtFilterOptions();
        if (cancelled || !result?.success) return;

        setFilterOptions({
          cities: Array.isArray(result?.data?.cities) ? result.data.cities : [],
          wardsByCity: result?.data?.wardsByCity || {},
          statuses: Array.isArray(result?.data?.statuses)
            ? result.data.statuses
            : [],
        });
      } catch {
        if (cancelled) return;
        setFilterOptions({
          cities: [],
          wardsByCity: {},
          statuses: [],
        });
      }
    }

    loadFilterOptions();

    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    setDraftFilters(filters);
  }, [filters]);

  const wardOptions = useMemo(() => {
    if (!draftFilters.city) return [];
    const wards = filterOptions.wardsByCity?.[draftFilters.city];
    return Array.isArray(wards) ? wards : [];
  }, [draftFilters.city, filterOptions.wardsByCity]);

  const applyFilters = () => {
    setFilters(draftFilters);
  };

  const clearFilters = () => {
    const emptyFilters = { city: "", ward: "", status: "" };
    setDraftFilters(emptyFilters);
    setFilters(emptyFilters);
  };

  const handleDelete = async (court) => {
    const confirmed = window.confirm(`Delete "${court.name}"?`);
    if (!confirmed) return;

    setError("");

    try {
      const result = await deleteCourt(court.id);
      if (!result?.success) {
        setError(result?.message || "Unable to delete this court.");
        return;
      }

      setCourts((current) => current.filter((item) => item.id !== court.id));
      setSummary((current) => ({
        ...current,
        totalCourts: Math.max(0, Number(current.totalCourts || 0) - 1),
      }));
    } catch (err) {
      setError(err?.message || "Unable to delete this court.");
    }
  };

  return (
    <div className={styles.pageShell}>
      <CourtHeader value="OWNER" navSection="courts" />

      <main className={styles.page}>
        <div className={styles.hero}>
          <div>
            <h1 className={styles.title}>My Courts</h1>
            <p className={styles.subtitle}>
              Manage your badminton courts and facilities
            </p>
          </div>

          <div className={styles.heroActions}>
            <button
              type="button"
              className={styles.reportButton}
              onClick={() => navigate("/owner/reports")}
            >
              <FileWarning className={styles.buttonIcon} />
              <span>Reports</span>
            </button>

            <button
              type="button"
              className={styles.scheduleButton}
              onClick={() => navigate("/owner/courts/schedule")}
            >
              <CalendarDays className={styles.buttonIcon} />
              <span>View Schedule</span>
            </button>

            <button
              type="button"
              className={styles.addButton}
              onClick={() => navigate("/owner/courts/new")}
            >
              <Plus className={styles.buttonIcon} />
              <span>Add Court</span>
            </button>
          </div>
        </div>

        <section className={styles.summaryGrid}>
          <article className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Total Courts</div>
            <div className={styles.summaryValue}>{summary.totalCourts}</div>
          </article>

          <article className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Active Bookings</div>
            <div className={`${styles.summaryValue} ${styles.greenText}`}>
              {summary.activeBookings}
            </div>
          </article>

          <article className={styles.summaryCard}>
            <div className={styles.summaryLabel}>Total Revenue</div>
            <div className={`${styles.summaryValue} ${styles.blueText}`}>
              {formatVndCompact(summary.totalRevenue)}
            </div>
          </article>
        </section>

        <section className={styles.filterSection}>
          <div className={styles.searchRow}>
            <label className={styles.searchField}>
              <Search className={styles.searchIcon} />
              <input
                type="text"
                placeholder="Search courts..."
                value={query}
                onChange={(event) => setQuery(event.target.value)}
              />
            </label>

            <button
              type="button"
              className={styles.filterToggle}
              onClick={() => setShowFilters((value) => !value)}
            >
              {showFilters ? "Hide Filters" : "Filters"}
            </button>
          </div>

          {showFilters ? (
            <div className={styles.filterPanel}>
              <div className={styles.filterGrid}>
                <label className={styles.filterField}>
                  <span>Province</span>
                  <select
                    value={draftFilters.city}
                    onChange={(event) =>
                      setDraftFilters({
                        city: event.target.value,
                        ward: "",
                        status: draftFilters.status,
                      })
                    }
                  >
                    <option value="">All provinces</option>
                    {filterOptions.cities.map((city) => (
                      <option key={city} value={city}>
                        {city}
                      </option>
                    ))}
                  </select>
                </label>

                <label className={styles.filterField}>
                  <span>Ward</span>
                  <select
                    value={draftFilters.ward}
                    onChange={(event) =>
                      setDraftFilters((current) => ({
                        ...current,
                        ward: event.target.value,
                      }))
                    }
                    disabled={!draftFilters.city}
                  >
                    <option value="">
                      {draftFilters.city
                        ? "All wards"
                        : "Select province first"}
                    </option>
                    {wardOptions.map((ward) => (
                      <option key={ward} value={ward}>
                        {ward}
                      </option>
                    ))}
                  </select>
                </label>

                <label className={styles.filterField}>
                  <span>Status</span>
                  <select
                    value={draftFilters.status}
                    onChange={(event) =>
                      setDraftFilters((current) => ({
                        ...current,
                        status: event.target.value,
                      }))
                    }
                  >
                    <option value="">All statuses</option>
                    {filterOptions.statuses.map((statusOption) => (
                      <option key={statusOption} value={statusOption}>
                        {statusOption}
                      </option>
                    ))}
                  </select>
                </label>
              </div>

              <div className={styles.filterActions}>
                <button
                  type="button"
                  className={styles.secondaryButton}
                  onClick={clearFilters}
                >
                  Clear
                </button>
                <button
                  type="button"
                  className={styles.primaryButton}
                  onClick={applyFilters}
                >
                  Apply
                </button>
              </div>
            </div>
          ) : null}
        </section>

        {error ? <div className={styles.errorBox}>{error}</div> : null}
        {loading ? (
          <div className={styles.stateBox}>Loading your courts...</div>
        ) : null}
        {!loading && courts.length === 0 ? (
          <div className={styles.stateBox}>No courts found.</div>
        ) : null}

        {!loading
          ? courts.map((court) => (
              <article key={court.id} className={styles.courtCard}>
                <div className={styles.cardHeader}>
                  <div>
                    <h2 className={styles.courtName}>{court.name}</h2>

                    <div className={styles.locationRow}>
                      <MapPin className={styles.locationIcon} />
                      <span>{court.address}</span>
                    </div>

                    <div className={styles.ratingRow}>
                      <Star className={styles.star} fill="currentColor" />
                      <span>{formatRating(court.rating)}</span>
                      <span className={styles.reviews}>
                        ({Number(court.totalReviews || 0)} reviews)
                      </span>
                    </div>
                  </div>

                  <div className={styles.iconActions}>
                    <button
                      type="button"
                      className={styles.iconButton}
                      onClick={() =>
                        navigate(`/owner/courts/${court.id}/edit`, {
                          state: { initialValues: court },
                        })
                      }
                      aria-label="Edit court"
                    >
                      <Pencil className={styles.iconAction} />
                    </button>

                    <button
                      type="button"
                      className={`${styles.iconButton} ${styles.dangerButton}`}
                      onClick={() => handleDelete(court)}
                      aria-label="Delete court"
                    >
                      <Trash2 className={styles.iconAction} />
                    </button>
                  </div>
                </div>

                <div className={styles.detailsGrid}>
                  <div>
                    <span className={styles.detailLabel}>Operating Hours</span>
                    <span className={styles.detailValue}>
                      {court.operatingHours}
                    </span>
                  </div>

                  <div>
                    <span className={styles.detailLabel}>Base Price</span>
                    <span className={styles.detailValue}>
                      {formatPricePerHour(court.hourlyRate)}
                    </span>
                  </div>

                  <div>
                    <span className={styles.detailLabel}>Amenities</span>
                    <span className={styles.detailValue}>
                      {Number(court.amenitiesCount || 0)} features
                    </span>
                  </div>

                  <div>
                    <span className={styles.detailLabel}>Status</span>
                    <span className={styles.detailValue}>
                      {court.status || "ACTIVE"}
                    </span>
                  </div>
                </div>

                <div className={styles.cardActions}>
                  <button
                    type="button"
                    className={styles.primaryWideButton}
                    onClick={() =>
                      navigate(`/owner/courts/${court.id}/pricing`)
                    }
                  >
                    Manage Slots &amp; Pricing
                  </button>

                  <button
                    type="button"
                    className={styles.outlineButton}
                    onClick={() =>
                      navigate(`/owner/courts/${court.id}/bookings`, {
                        state: { court },
                      })
                    }
                  >
                    View Bookings
                  </button>

                  <button
                    type="button"
                    className={styles.reportOutlineButton}
                    onClick={() => navigate(`/owner/reports?courtId=${court.id}`)}
                  >
                    <FileWarning className={styles.reportIcon} />
                    <span>Reports</span>
                    <span className={styles.reportCount}>
                      {court.reportCount}
                    </span>
                  </button>
                </div>
              </article>
            ))
          : null}
      </main>

      <CourtFooter />
    </div>
  );
}