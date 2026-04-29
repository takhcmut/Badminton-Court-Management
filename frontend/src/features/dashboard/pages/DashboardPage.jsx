import { useCallback, useEffect, useMemo, useState } from "react";
import { BarChart3, CalendarDays, Clock, DollarSign, Trophy, Users } from "lucide-react";
import { useSearchParams } from "react-router-dom";
import { CourtFooter } from "../../court/components/CourtFooter";
import { CourtHeader } from "../../court/components/CourtHeader";
import { formatVnd, formatVndCompact } from "../../../shared/utils/formatters";
import { getDashboard } from "../api/dashboardApi";
import { OwnerReviewManagement } from "../../reviews/components/OwnerReviewManagement";
import styles from "./DashboardPage.module.css";

const AGGREGATIONS = [
  { key: "WEEK", label: "Week" },
  { key: "MONTH", label: "Month" },
  { key: "YEAR", label: "Year" },
];

function shortDate(date, aggregation = "WEEK") {
  const parsed = new Date(date);
  if (Number.isNaN(parsed.getTime())) return "";
  if (aggregation === "YEAR") {
    return new Intl.DateTimeFormat("en-US", { month: "short" }).format(parsed);
  }
  return new Intl.DateTimeFormat("en-US", { month: "short", day: "numeric" }).format(parsed);
}

function MetricCard({ label, value, hint, icon, color = "#2563eb", bg = "#dbeafe" }) {
  return (
    <div className={styles.metricCard}>
      <div className={styles.metricTop}>
        <span>{label}</span>
        <span className={styles.metricIcon} style={{ color, background: bg }}>{icon}</span>
      </div>
      <div className={styles.metricValue}>{value}</div>
      <div className={styles.metricHint}>{hint}</div>
    </div>
  );
}

function RevenueChart({ items, aggregation }) {
  const trend = Array.isArray(items) ? items : [];
  const width = 720;
  const height = 260;
  const padding = { top: 18, right: 18, bottom: 42, left: 58 };
  const chartWidth = width - padding.left - padding.right;
  const chartHeight = height - padding.top - padding.bottom;
  const maxRevenue = Math.max(1, ...trend.map((item) => Number(item.revenue || 0)));
  const points = trend.map((item, index) => {
    const x = padding.left + (trend.length <= 1 ? chartWidth / 2 : (index / (trend.length - 1)) * chartWidth);
    const y = padding.top + chartHeight - (Number(item.revenue || 0) / maxRevenue) * chartHeight;
    return { ...item, x, y };
  });
  const linePath = points.map((point, index) => `${index === 0 ? "M" : "L"} ${point.x} ${point.y}`).join(" ");
  const areaPath = points.length
    ? `${linePath} L ${points[points.length - 1].x} ${padding.top + chartHeight} L ${points[0].x} ${padding.top + chartHeight} Z`
    : "";

  if (!trend.length) {
    return (
      <div className={styles.emptyState}>
        <CalendarDays className={styles.emptyIcon} />
        <span>No revenue data for this period</span>
      </div>
    );
  }

  return (
    <div className={styles.chartWrap}>
      <svg className={styles.chart} viewBox={`0 0 ${width} ${height}`} role="img" aria-label="Revenue over time">
        <line className={styles.axisLine} x1={padding.left} y1={padding.top + chartHeight} x2={width - padding.right} y2={padding.top + chartHeight} />
        <line className={styles.axisLine} x1={padding.left} y1={padding.top} x2={padding.left} y2={padding.top + chartHeight} />
        {[0, 0.5, 1].map((ratio) => {
          const y = padding.top + chartHeight - ratio * chartHeight;
          return (
            <g key={ratio}>
              <line className={styles.gridLine} x1={padding.left} y1={y} x2={width - padding.right} y2={y} />
              <text className={styles.axisText} x={padding.left - 10} y={y + 4} textAnchor="end">
                {formatVndCompact(maxRevenue * ratio)}
              </text>
            </g>
          );
        })}
        {areaPath ? <path className={styles.areaPath} d={areaPath} /> : null}
        {linePath ? <path className={styles.linePath} d={linePath} /> : null}
        {points.map((point, index) => {
          const showLabel = trend.length <= 12 || index === 0 || index === trend.length - 1 || index % Math.ceil(trend.length / 6) === 0;
          return (
            <g key={`${point.date}-${index}`}>
              <circle className={styles.point} cx={point.x} cy={point.y} r="4" />
              {showLabel ? (
                <text className={styles.axisText} x={point.x} y={height - 16} textAnchor="middle">
                  {aggregation === "YEAR" ? point.label || shortDate(point.date, aggregation) : shortDate(point.date, aggregation)}
                </text>
              ) : null}
            </g>
          );
        })}
      </svg>
    </div>
  );
}

function OwnerDashboard({ data, filters, onFilter }) {
  const summary = data.summary || {};
  const trend = Array.isArray(data.revenueTrend) ? data.revenueTrend : [];
  const performance = Array.isArray(data.courtPerformance) ? data.courtPerformance : [];
  const courtOptions = Array.isArray(data.courtOptions) ? data.courtOptions : performance;
  const recentBookings = Array.isArray(data.recentBookings) ? data.recentBookings : [];
  const dateRange = data.dateRange || {};
  const startDate = filters.startDate ?? dateRange.from ?? "";
  const endDate = filters.endDate ?? dateRange.to ?? "";
  const selectedCourtId = filters.courtId ?? "";
  const selectedAggregation = filters.aggregation ?? data.aggregation ?? "WEEK";

  return (
    <>
      <h1 className={styles.title}>Finance Dashboard</h1>
      <p className={styles.subtitle}>Track revenue, bookings, and court performance</p>

      <div className={`${styles.panel} ${styles.filters}`}>
        <label className={styles.label}>
          Date Range
          <div className={styles.dateRange}>
            <input
              className={styles.input}
              type="date"
              value={startDate}
              max={endDate || undefined}
              onChange={(event) => onFilter({ startDate: event.target.value || undefined })}
            />
            <span className={styles.dateSeparator}>to</span>
            <input
              className={styles.input}
              type="date"
              value={endDate}
              min={startDate || undefined}
              onChange={(event) => onFilter({ endDate: event.target.value || undefined })}
            />
          </div>
        </label>
        <label className={styles.label}>
          Court
          <select
            className={styles.input}
            value={selectedCourtId}
            onChange={(event) => onFilter({ courtId: event.target.value || undefined })}
          >
            <option value="">All courts</option>
            {courtOptions.map((court) => (
              <option key={String(court.courtId)} value={court.courtId}>{court.court}</option>
            ))}
          </select>
        </label>
      </div>

      <div className={styles.metricGrid}>
        <MetricCard label="Total Revenue" value={formatVndCompact(summary.totalRevenue)} hint="VND" icon={<DollarSign size={17} />} color="#16a34a" bg="#dcfce7" />
        <MetricCard label="Total Bookings" value={summary.totalBookings || 0} hint="Confirmed bookings" icon={<CalendarDays size={17} />} />
        <MetricCard label="Avg Revenue" value={formatVndCompact(summary.avgRevenue)} hint="Per booking" icon={<BarChart3 size={17} />} color="#9333ea" bg="#f3e8ff" />
        <MetricCard label="Occupied Hours" value={summary.occupiedHours || 0} hint="Total hours" icon={<Clock size={17} />} color="#f97316" bg="#ffedd5" />
      </div>

      <section className={styles.panel}>
        <div className={styles.panelHeader}>
          <h2 className={styles.panelTitle}>Revenue Trend</h2>
          <div className={styles.segmented} aria-label="Revenue aggregation">
            {AGGREGATIONS.map((item) => (
              <button
                key={item.key}
                type="button"
                className={`${styles.segmentButton} ${selectedAggregation === item.key ? styles.segmentButtonActive : ""}`}
                onClick={() => onFilter({ aggregation: item.key, startDate: undefined, endDate: undefined })}
              >
                {item.label}
              </button>
            ))}
          </div>
        </div>
        <RevenueChart items={trend} aggregation={selectedAggregation} />
      </section>

      <section className={styles.panel}>
        <h2 className={styles.panelTitle}>Top Performing Court</h2>
        <div className={styles.topCourt}>
          <div>
            <strong>{data.topCourt?.court || "No courts yet"}</strong>
            <div className={styles.metricHint}>{data.topCourt?.bookings || 0} bookings • {formatVnd(data.topCourt?.revenue)}</div>
          </div>
          <Trophy color="#d97706" />
        </div>
      </section>

      <section className={styles.panel}>
        <h2 className={styles.panelTitle}>Court Performance</h2>
        <table className={styles.table}>
          <thead>
            <tr><th>Court</th><th>Bookings</th><th>Revenue</th><th>Avg/Booking</th></tr>
          </thead>
          <tbody>
            {performance.map((row) => (
              <tr key={String(row.courtId)}>
                <td>{row.court}</td>
                <td>{row.bookings}</td>
                <td>{formatVnd(row.revenue)}</td>
                <td>{formatVnd(row.avgBooking)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className={styles.panel}>
        <h2 className={styles.panelTitle}>Recent Bookings</h2>
        {recentBookings.length === 0 ? (
          <div className={styles.emptyState}>
            <CalendarDays className={styles.emptyIcon} />
            <span>No bookings in this period</span>
          </div>
        ) : (
          <table className={styles.table}>
            <tbody>
              {recentBookings.map((booking) => (
                <tr key={String(booking.id)}>
                  <td>{booking.customer || "Guest"}</td>
                  <td>{booking.court}</td>
                  <td>{formatVnd(booking.price)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <OwnerReviewManagement />
    </>
  );
}

function SimpleDashboard({ data }) {
  const summary = data.summary || {};
  const role = data.role || "USER";
  const title = role === "ADMIN" ? "System Dashboard" : role === "STAFF" ? "Staff Dashboard" : "Player Dashboard";
  const subtitle = role === "ADMIN"
    ? "Overview of users, bookings, revenue, courts, and events"
    : role === "STAFF"
      ? "Court operations and event workload"
      : "Your bookings, registrations, and activity";

  const cards = role === "ADMIN"
    ? [
        ["Users", summary.users || 0, <Users size={17} />],
        ["Bookings", summary.bookings || 0, <CalendarDays size={17} />],
        ["Revenue", formatVndCompact(summary.revenue), <DollarSign size={17} />],
        ["Courts", summary.courts || 0, <Trophy size={17} />],
        ["Events", summary.events || 0, <BarChart3 size={17} />],
      ]
    : role === "STAFF"
      ? [
          ["Managed Courts", summary.managedCourts || 0, <Trophy size={17} />],
          ["Upcoming Bookings", summary.upcomingBookings || 0, <CalendarDays size={17} />],
          ["Managed Events", summary.managedEvents || 0, <BarChart3 size={17} />],
        ]
      : [
          ["My Bookings", summary.myBookings || 0, <CalendarDays size={17} />],
          ["Event Registrations", summary.eventRegistrations || 0, <Users size={17} />],
          ["Upcoming Events", summary.upcomingEvents || 0, <BarChart3 size={17} />],
        ];

  return (
    <>
      <h1 className={styles.title}>{title}</h1>
      <p className={styles.subtitle}>{subtitle}</p>
      <div className={styles.simpleGrid}>
        {cards.map(([label, value, icon]) => (
          <MetricCard key={label} label={label} value={value} hint="" icon={icon} />
        ))}
      </div>
    </>
  );
}

export function DashboardPage() {
  const [searchParams] = useSearchParams();
  const [data, setData] = useState(null);
  const [params, setParams] = useState({});
  const [error, setError] = useState("");
  const roleParam = searchParams.get("role") || undefined;

  useEffect(() => {
    getDashboard({ ...params, role: roleParam }).then((res) => {
      setData(res.data);
      setError(res.success ? "" : res.message || "Could not load dashboard");
    });
  }, [params, roleParam]);

  const handleFilter = useCallback((nextFilters) => {
    setParams((current) => {
      const merged = { ...current, ...nextFilters };
      Object.keys(merged).forEach((key) => {
        if (merged[key] === undefined || merged[key] === "") {
          delete merged[key];
        }
      });
      return merged;
    });
  }, []);

  const content = useMemo(() => {
    if (!data) return "Loading...";
    if (data.role === "OWNER") return <OwnerDashboard data={data} filters={params} onFilter={handleFilter} />;
    return <SimpleDashboard data={data} />;
  }, [data, handleFilter, params]);

  const headerRole = data?.role === "OWNER"
    ? "OWNER"
    : data?.role === "ADMIN"
      ? "ADMIN"
    : data?.role === "STAFF"
      ? "STAFF"
      : data?.role === "USER"
        ? "PLAYER"
        : undefined;

  return (
    <div className={styles.page}>
      <CourtHeader value={headerRole} navSection="dashboard" />
      <main className={styles.main}>
        {error ? <p style={{ color: "#dc2626" }}>{error}</p> : null}
        {content}
      </main>
      <CourtFooter />
    </div>
  );
}
