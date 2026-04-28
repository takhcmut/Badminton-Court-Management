package com.badmintonclub.modules.dashboard.application;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.badmintonclub.modules.auth.application.CurrentUserFacade;
import com.badmintonclub.modules.auth.infrastructure.persistence.jpa.UserRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.event.domain.model.EventRegistrationStatus;
import com.badmintonclub.modules.event.domain.model.EventStatus;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRegistrationRepository;
import com.badmintonclub.modules.event.infrastructure.persistence.jpa.EventRepository;
import com.badmintonclub.modules.staff.infrastructure.persistence.jpa.CourtStaffAssignmentRepository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final CurrentUserFacade currentUserFacade;
    private final UserRepository userRepository;
    private final CourtRepository courtRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegistrationRepository;
    private final CourtStaffAssignmentRepository staffAssignmentRepository;
    private final EntityManager entityManager;

    public Map<String, Object> getDashboard(LocalDate startDate, LocalDate endDate, UUID courtId, String role, String aggregation) {
        UUID userId = currentUserFacade.getCurrentUserId();
        boolean admin = hasRole("ROLE_ADMIN");
        boolean owner = hasRole("ROLE_OWNER");
        boolean staff = hasRole("ROLE_STAFF");
        long ownedCourts = courtRepository.countByOwnerUserIdAndDeletedAtIsNull(userId);
        String requestedRole = role == null ? "" : role.trim().toUpperCase(Locale.ROOT);
        String trendAggregation = normalizeAggregation(aggregation);
        String resolvedRole = resolveDashboardRole(requestedRole, admin, owner, staff, ownedCourts);

        if ("OWNER".equals(resolvedRole)) {
            return ownerDashboard(userId, startDate, endDate, courtId, trendAggregation);
        }
        if ("ADMIN".equals(resolvedRole)) {
            return adminDashboard();
        }
        if ("STAFF".equals(resolvedRole)) {
            return staffDashboard(userId);
        }
        return userDashboard(userId);
    }

    String resolveDashboardRole(String requestedRole, boolean admin, boolean owner, boolean staff, long ownedCourts) {
        if ("OWNER".equals(requestedRole) && (admin || owner || ownedCourts > 0)) {
            return "OWNER";
        }
        if ("ADMIN".equals(requestedRole) && admin) {
            return "ADMIN";
        }
        if ("STAFF".equals(requestedRole) && (staff || admin)) {
            return "STAFF";
        }
        if ("PLAYER".equals(requestedRole) || "USER".equals(requestedRole)) {
            return "USER";
        }
        if (admin) {
            return "ADMIN";
        }
        if (owner) {
            return "OWNER";
        }
        if (staff) {
            return "STAFF";
        }
        if (ownedCourts > 0) {
            return "OWNER";
        }
        return "USER";
    }

    private Map<String, Object> ownerDashboard(UUID userId, LocalDate startDate, LocalDate endDate, UUID courtId, String aggregation) {
        LocalDate today = LocalDate.now();
        LocalDate to = endDate != null ? endDate : defaultEndDate(today, aggregation);
        LocalDate from = startDate != null ? startDate : defaultStartDate(to, aggregation);
        OffsetDateTime fromTime = from.atStartOfDay().atOffset(ZoneOffset.UTC);
        OffsetDateTime toTime = to.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);

        List<Object[]> rows = entityManager.createNativeQuery("""
            select
                c.id,
                c.name,
                count(bi.id) filter (where bi.cancelled_at is null) as bookings,
                coalesce(sum(case when bi.cancelled_at is null and bi.status::text = 'COMPLETED' then bi.price else 0 end), 0) as revenue,
                coalesce(sum(case when bi.cancelled_at is null then extract(epoch from (bi.end_time - bi.start_time)) / 3600 else 0 end), 0) as occupied_hours
            from app.courts c
            left join app.booking_items bi
              on bi.court_id = c.id
             and bi.start_time >= :fromTime
             and bi.start_time < :toTime
            where c.owner_user_id = :userId
              and c.deleted_at is null
              and (cast(:courtId as uuid) is null or c.id = cast(:courtId as uuid))
            group by c.id, c.name
            order by revenue desc, bookings desc, c.name asc
        """)
                .setParameter("userId", userId)
                .setParameter("courtId", courtId)
                .setParameter("fromTime", fromTime)
                .setParameter("toTime", toTime)
                .getResultList();

        BigDecimal totalRevenue = BigDecimal.ZERO;
        long totalBookings = 0;
        double occupiedHours = 0;
        List<Map<String, Object>> courtPerformance = new ArrayList<>();

        for (Object[] row : rows) {
            BigDecimal revenue = asBigDecimal(row[3]);
            long bookings = asLong(row[2]);
            double hours = asDouble(row[4]);
            totalRevenue = totalRevenue.add(revenue);
            totalBookings += bookings;
            occupiedHours += hours;
            courtPerformance.add(Map.of(
                    "courtId", row[0],
                    "court", row[1],
                    "bookings", bookings,
                    "revenue", revenue,
                    "avgBooking", bookings == 0 ? BigDecimal.ZERO : revenue.divide(BigDecimal.valueOf(bookings), 2, java.math.RoundingMode.HALF_UP)
            ));
        }

        List<Map<String, Object>> trend = revenueTrend(userId, from, to, courtId, aggregation);
        List<Map<String, Object>> recentBookings = recentBookings(userId, fromTime, toTime, courtId);
        List<Map<String, Object>> courtOptions = ownerCourtOptions(userId);
        Map<String, Object> topCourt = courtPerformance.isEmpty()
                ? Map.of("court", "No courts yet", "bookings", 0, "revenue", BigDecimal.ZERO)
                : courtPerformance.get(0);

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("role", "OWNER");
        details.put("aggregation", aggregation);
        details.put("dateRange", Map.of("from", from.toString(), "to", to.toString()));
        details.put("selectedCourtId", courtId);
        details.put("courtOptions", courtOptions);
        details.put("summary", Map.of(
                "totalRevenue", totalRevenue,
                "totalBookings", totalBookings,
                "avgRevenue", totalBookings == 0 ? BigDecimal.ZERO : totalRevenue.divide(BigDecimal.valueOf(totalBookings), 2, java.math.RoundingMode.HALF_UP),
                "occupiedHours", Math.round(occupiedHours * 10.0) / 10.0
        ));
        details.put("revenueTrend", trend);
        details.put("topCourt", topCourt);
        details.put("courtPerformance", courtPerformance);
        details.put("recentBookings", recentBookings);
        return details;
    }

    private List<Map<String, Object>> ownerCourtOptions(UUID userId) {
        List<Object[]> rows = entityManager.createNativeQuery("""
            select c.id, c.name
            from app.courts c
            where c.owner_user_id = :userId
              and c.deleted_at is null
            order by c.name asc
        """)
                .setParameter("userId", userId)
                .getResultList();

        return rows.stream()
                .map(row -> Map.of("courtId", row[0], "court", row[1]))
                .toList();
    }

    private Map<String, Object> adminDashboard() {
        BigDecimal revenue = asBigDecimal(entityManager.createNativeQuery("""
            select coalesce(sum(price), 0)
            from app.booking_items
            where cancelled_at is null and status::text = 'COMPLETED'
        """).getSingleResult());
        long bookings = asLong(entityManager.createNativeQuery("select count(*) from app.booking_items").getSingleResult());

        return Map.of(
                "role", "ADMIN",
                "summary", Map.of(
                        "users", userRepository.count(),
                        "courts", courtRepository.count(),
                        "bookings", bookings,
                        "revenue", revenue,
                        "events", eventRepository.count()
                ),
                "userGrowth", userGrowth(),
                "eventStats", Map.of(
                        "upcoming", eventRepository.countByStatusAndStartDatetimeGreaterThanEqual(EventStatus.OPEN_REGISTRATION, OffsetDateTime.now())
                )
        );
    }

    private Map<String, Object> staffDashboard(UUID userId) {
        long managedCourts = staffAssignmentRepository.findAllByUser_IdAndIsActiveTrue(userId).size();
        long managedEvents = eventRepository.findManagedEvents(userId, false, "").size();
        long upcomingBookings = asLong(entityManager.createNativeQuery("""
            select count(*)
            from app.booking_items bi
            join app.court_staff_assignments a on a.court_id = bi.court_id
            where a.user_id = :userId
              and a.is_active = true
              and bi.cancelled_at is null
              and bi.start_time >= now()
        """).setParameter("userId", userId).getSingleResult());

        return Map.of(
                "role", "STAFF",
                "summary", Map.of(
                        "managedCourts", managedCourts,
                        "upcomingBookings", upcomingBookings,
                        "managedEvents", managedEvents
                )
        );
    }

    private Map<String, Object> userDashboard(UUID userId) {
        long registrations = eventRegistrationRepository.countByUser_IdAndStatus(userId, EventRegistrationStatus.REGISTERED);
        long bookings = asLong(entityManager.createNativeQuery("""
            select count(*)
            from app.booking_orders bo
            where bo.booked_by_user_id = :userId
        """).setParameter("userId", userId).getSingleResult());

        return Map.of(
                "role", "USER",
                "summary", Map.of(
                        "myBookings", bookings,
                        "eventRegistrations", registrations,
                        "upcomingEvents", eventRepository.countByStatusAndStartDatetimeGreaterThanEqual(EventStatus.OPEN_REGISTRATION, OffsetDateTime.now())
                )
        );
    }

    private List<Map<String, Object>> revenueTrend(UUID userId, LocalDate from, LocalDate to, UUID courtId, String aggregation) {
        boolean yearly = "YEAR".equals(aggregation);
        String bucketSql = yearly ? "date_trunc('month', bi.start_time)::date" : "date(bi.start_time)";
        List<Object[]> rows = entityManager.createNativeQuery("""
            select %s as bucket, coalesce(sum(bi.price), 0) as revenue
            from app.booking_items bi
            join app.courts c on c.id = bi.court_id
            where c.owner_user_id = :userId
              and c.deleted_at is null
              and bi.cancelled_at is null
              and bi.status::text = 'COMPLETED'
              and bi.start_time >= :fromTime
              and bi.start_time < :toTime
              and (cast(:courtId as uuid) is null or c.id = cast(:courtId as uuid))
            group by bucket
        """.formatted(bucketSql))
                .setParameter("userId", userId)
                .setParameter("courtId", courtId)
                .setParameter("fromTime", from.atStartOfDay().atOffset(ZoneOffset.UTC))
                .setParameter("toTime", to.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC))
                .getResultList();

        Map<LocalDate, BigDecimal> revenueByDate = new LinkedHashMap<>();
        for (Object[] row : rows) {
            revenueByDate.put(asLocalDate(row[0]), asBigDecimal(row[1]));
        }

        List<Map<String, Object>> trend = new ArrayList<>();
        if (yearly) {
            LocalDate cursor = from.withDayOfMonth(1);
            LocalDate endMonth = to.withDayOfMonth(1);
            while (!cursor.isAfter(endMonth)) {
                trend.add(Map.of(
                        "date", cursor.toString(),
                        "label", cursor.getMonth().getDisplayName(java.time.format.TextStyle.SHORT, Locale.ENGLISH),
                        "revenue", revenueByDate.getOrDefault(cursor, BigDecimal.ZERO)
                ));
                cursor = cursor.plusMonths(1);
            }
            return trend;
        }

        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            trend.add(Map.of("date", day.toString(), "label", day.toString(), "revenue", revenueByDate.getOrDefault(day, BigDecimal.ZERO)));
        }
        return trend;
    }

    private String normalizeAggregation(String aggregation) {
        String value = aggregation == null ? "" : aggregation.trim().toUpperCase(Locale.ROOT);
        return switch (value) {
            case "MONTH", "YEAR" -> value;
            default -> "WEEK";
        };
    }

    private LocalDate defaultEndDate(LocalDate today, String aggregation) {
        if ("YEAR".equals(aggregation)) {
            return today.withMonth(12).withDayOfMonth(31);
        }
        if ("MONTH".equals(aggregation)) {
            return today.withDayOfMonth(today.lengthOfMonth());
        }
        return today;
    }

    private LocalDate defaultStartDate(LocalDate to, String aggregation) {
        if ("YEAR".equals(aggregation)) {
            return to.withMonth(1).withDayOfMonth(1);
        }
        if ("MONTH".equals(aggregation)) {
            return to.withDayOfMonth(1);
        }
        return to.minusDays(6);
    }

    private List<Map<String, Object>> recentBookings(UUID userId, OffsetDateTime fromTime, OffsetDateTime toTime, UUID courtId) {
        List<Object[]> rows = entityManager.createNativeQuery("""
            select bi.id, c.name, au.full_name, bo.guest_name, bi.start_time, bi.price, bi.status::text
            from app.booking_items bi
            join app.courts c on c.id = bi.court_id
            join app.booking_orders bo on bo.id = bi.booking_order_id
            left join app.auth_users au on au.id = bo.booked_by_user_id
            where c.owner_user_id = :userId
              and c.deleted_at is null
              and bi.start_time >= :fromTime
              and bi.start_time < :toTime
              and (cast(:courtId as uuid) is null or c.id = cast(:courtId as uuid))
            order by bi.start_time desc
            limit 5
        """)
                .setParameter("userId", userId)
                .setParameter("courtId", courtId)
                .setParameter("fromTime", fromTime)
                .setParameter("toTime", toTime)
                .getResultList();

        return rows.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", row[0]);
            item.put("court", row[1]);
            item.put("customer", row[2] != null ? row[2] : row[3]);
            item.put("startTime", row[4]);
            item.put("price", row[5]);
            item.put("status", row[6]);
            return item;
        }).toList();
    }

    private List<Map<String, Object>> userGrowth() {
        List<Object[]> rows = entityManager.createNativeQuery("""
            select date(created_at) as day, count(*) as users
            from app.auth_users
            where created_at >= now() - interval '6 days'
            group by date(created_at)
            order by day asc
        """).getResultList();

        return rows.stream().map(row -> {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("date", asLocalDate(row[0]).toString());
            item.put("users", asLong(row[1]));
            return item;
        }).toList();
    }

    private boolean hasRole(String role) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        return auth.getAuthorities().stream().anyMatch(a -> role.equals(a.getAuthority()));
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return BigDecimal.ZERO;
    }

    private long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return 0;
    }

    private double asDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        return 0;
    }

    private LocalDate asLocalDate(Object value) {
        if (value instanceof LocalDate localDate) {
            return localDate;
        }
        if (value instanceof Date date) {
            return date.toLocalDate();
        }
        return LocalDate.now();
    }
}
