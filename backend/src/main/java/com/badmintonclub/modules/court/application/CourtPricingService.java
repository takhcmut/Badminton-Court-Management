package com.badmintonclub.modules.court.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.badmintonclub.common.exception.BadRequestException;
import com.badmintonclub.common.exception.NotFoundException;
import com.badmintonclub.common.request.CourtPricingSaveRequest;
import com.badmintonclub.common.request.PricingRuleSaveItem;
import com.badmintonclub.common.response.CourtPricingDetailResponse;
import com.badmintonclub.modules.court.domain.model.PricingRuleViewItem;
import com.badmintonclub.modules.court.domain.model.SchedulePreviewItem;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.Court;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtPricingRule;
import com.badmintonclub.modules.court.infrastructure.persistence.entity.CourtSchedule;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtPricingRuleRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtRepository;
import com.badmintonclub.modules.court.infrastructure.persistence.jpa.CourtScheduleRepository;

import jakarta.transaction.Transactional;

@Service
public class CourtPricingService {

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");

    private final CourtRepository courtRepository;
    private final CourtScheduleRepository courtScheduleRepository;
    private final CourtPricingRuleRepository courtPricingRuleRepository;

    public CourtPricingService(
        CourtRepository courtRepository,
        CourtScheduleRepository courtScheduleRepository,
        CourtPricingRuleRepository courtPricingRuleRepository
    ) {
        this.courtRepository = courtRepository;
        this.courtScheduleRepository = courtScheduleRepository;
        this.courtPricingRuleRepository = courtPricingRuleRepository;
    }

    public CourtPricingDetailResponse getDetail(UUID courtId) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

        List<CourtSchedule> schedules = courtScheduleRepository.findByCourtIdOrderByDayOfWeekAsc(courtId);
        List<CourtPricingRule> rules = courtPricingRuleRepository.findByCourtIdOrderByDayOfWeekAscStartTimeAsc(courtId);

        LocalTime openTime;
        LocalTime closeTime;

        if (!schedules.isEmpty()) {
            CourtSchedule first = schedules.get(0);
            openTime = first.getOpenTime();
            closeTime = first.getCloseTime();
        } else {
            openTime = LocalTime.of(6, 0);
            closeTime = LocalTime.of(22, 0);
        }

        Map<String, RuleGroup> grouped = new LinkedHashMap<>();
        for (CourtPricingRule rule : rules) {
            String key = rule.getStartTime() + "|" + rule.getEndTime() + "|" + rule.getPricePerHour();
            RuleGroup group = grouped.computeIfAbsent(key, k -> new RuleGroup(rule));
            group.days.add(toDayKey(rule.getDayOfWeek()));
        }

        BigDecimal basePrice = court.getHourlyRate() == null ? BigDecimal.ZERO : court.getHourlyRate();

        List<PricingRuleViewItem> pricingRuleViews = grouped.values().stream()
            .map(group -> PricingRuleViewItem.builder()
                .id(group.sample.getId())
                .name(buildRuleName(group.sample))
                .startTime(group.sample.getStartTime().format(HM))
                .endTime(group.sample.getEndTime().format(HM))
                .multiplier(resolveMultiplier(basePrice, group.sample.getPricePerHour()))
                .activeDays(group.days)
                .build())
            .collect(Collectors.toList());

        List<SchedulePreviewItem> preview = buildSchedulePreview(openTime, closeTime, basePrice, rules);

        return CourtPricingDetailResponse.builder()
            .courtId(court.getId())
            .courtName(court.getName())
            .role("OWNER")
            .basePrice(basePrice)
            .openingTime(openTime.format(HM))
            .closingTime(closeTime.format(HM))
            .pricingRules(pricingRuleViews)
            .schedulePreview(preview)
            .build();
    }

    @Transactional
    public void save(UUID courtId, CourtPricingSaveRequest request) {
        Court court = courtRepository.findById(courtId)
            .orElseThrow(() -> new NotFoundException("404", "Court not found with id: " + courtId));

        if (court.getOwnerUserId() == null) {
            throw new BadRequestException("400", "Invalid court owner");
        }

        if (!court.getOwnerUserId().equals(request.getOwnerId())) {
            throw new BadRequestException("400", "ownerId does not match court owner");
        }

        if (request.getBasePrice() == null || request.getBasePrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("400", "basePrice must be greater than or equal to 0");
        }

        LocalTime openingTime = parseTime(request.getOpeningTime(), "openingTime");
        LocalTime closingTime = parseTime(request.getClosingTime(), "closingTime");

        if (!openingTime.isBefore(closingTime)) {
            throw new BadRequestException("400", "openingTime must be earlier than closingTime");
        }

        validateRules(request, openingTime, closingTime);

        court.setHourlyRate(request.getBasePrice());
        courtRepository.save(court);

        upsertSchedules(courtId, openingTime, closingTime);
        replacePricingRules(courtId, request);
    }

    private void validateRules(CourtPricingSaveRequest request, LocalTime openingTime, LocalTime closingTime) {
        List<PricingRuleSaveItem> rules = request.getPricingRules();
        if (rules == null) return;

        Map<String, List<TimeRange>> rangesByDay = new HashMap<>();

        for (int i = 0; i < rules.size(); i++) {
            PricingRuleSaveItem rule = rules.get(i);

            if (rule.getMultiplier() == null || rule.getMultiplier().compareTo(BigDecimal.ONE) < 0) {
                throw new BadRequestException(
                    "400",
                    "pricingRules[" + i + "].multiplier must be greater than or equal to 1"
                );
            }

            LocalTime start = parseTime(rule.getStartTime(), "pricingRules[" + i + "].startTime");
            LocalTime end = parseTime(rule.getEndTime(), "pricingRules[" + i + "].endTime");

            if (!start.isBefore(end)) {
                throw new BadRequestException(
                    "400",
                    "pricingRules[" + i + "] startTime must be earlier than endTime"
                );
            }

            if (start.isBefore(openingTime) || end.isAfter(closingTime)) {
                throw new BadRequestException(
                    "400",
                    "pricingRules[" + i + "] must be within the court operating hours"
                );
            }

            List<String> activeDays = rule.getActiveDays();
            if (activeDays == null) {
                continue;
            }

            for (String day : activeDays) {
                String normalizedDay = normalizeDay(day);

                List<TimeRange> existing = rangesByDay.computeIfAbsent(normalizedDay, k -> new ArrayList<>());
                TimeRange current = new TimeRange(start, end);

                boolean overlap = existing.stream().anyMatch(old -> old.overlaps(current));
                if (overlap) {
                    throw new BadRequestException(
                        "400",
                        "pricingRules[" + i + "] overlaps another rule on " + normalizedDay
                    );
                }

                existing.add(current);
            }
        }
    }

    private void upsertSchedules(UUID courtId, LocalTime openingTime, LocalTime closingTime) {
        for (short day = 0; day <= 6; day++) {
            CourtSchedule schedule = courtScheduleRepository.findByCourtIdAndDayOfWeek(courtId, day)
                .orElseGet(CourtSchedule::new);

            schedule.setCourtId(courtId);
            schedule.setDayOfWeek(day);
            schedule.setOpenTime(openingTime);
            schedule.setCloseTime(closingTime);

            courtScheduleRepository.save(schedule);
        }
    }

    private void replacePricingRules(UUID courtId, CourtPricingSaveRequest request) {
        courtPricingRuleRepository.deleteByCourtId(courtId);

        if (request.getPricingRules() == null || request.getPricingRules().isEmpty()) {
            return;
        }

        BigDecimal basePrice = request.getBasePrice();
        List<CourtPricingRule> entities = new ArrayList<>();

        for (PricingRuleSaveItem item : request.getPricingRules()) {
            LocalTime start = parseTime(item.getStartTime(), "startTime");
            LocalTime end = parseTime(item.getEndTime(), "endTime");

            BigDecimal finalPrice = basePrice.multiply(item.getMultiplier())
                .setScale(2, RoundingMode.HALF_UP);

            List<String> activeDays = item.getActiveDays();
            if (activeDays == null || activeDays.isEmpty()) {
                continue;
            }

            for (String dayKey : activeDays) {
                CourtPricingRule entity = new CourtPricingRule();
                entity.setCourtId(courtId);
                entity.setDayOfWeek(toDayOfWeek(dayKey));
                entity.setStartTime(start);
                entity.setEndTime(end);
                entity.setPricePerHour(finalPrice);
                entities.add(entity);
            }
        }

        courtPricingRuleRepository.saveAll(entities);
    }

    private List<SchedulePreviewItem> buildSchedulePreview(
        LocalTime openTime,
        LocalTime closeTime,
        BigDecimal basePrice,
        List<CourtPricingRule> rules
    ) {
        short today = currentDayOfWeekKey();

        List<CourtPricingRule> todayRules = rules.stream()
            .filter(r -> Objects.equals(r.getDayOfWeek(), today))
            .sorted(Comparator.comparing(CourtPricingRule::getStartTime))
            .toList();

        List<SchedulePreviewItem> items = new ArrayList<>();
        LocalTime cursor = openTime;

        while (cursor.isBefore(closeTime)) {
            BigDecimal price = resolvePriceForTime(cursor, basePrice, todayRules);

            items.add(SchedulePreviewItem.builder()
                .time(cursor.format(HM))
                .status("AVAILABLE")
                .price(price)
                .build());

            cursor = cursor.plusHours(1);
        }

        return items;
    }

    private short currentDayOfWeekKey() {
        return switch (LocalDate.now().getDayOfWeek()) {
            case SUNDAY -> 0;
            case MONDAY -> 1;
            case TUESDAY -> 2;
            case WEDNESDAY -> 3;
            case THURSDAY -> 4;
            case FRIDAY -> 5;
            case SATURDAY -> 6;
        };
    }

    private BigDecimal resolvePriceForTime(LocalTime time, BigDecimal basePrice, List<CourtPricingRule> rules) {
        for (CourtPricingRule rule : rules) {
            if (!time.isBefore(rule.getStartTime()) && time.isBefore(rule.getEndTime())) {
                return rule.getPricePerHour();
            }
        }
        return basePrice;
    }

    private BigDecimal resolveMultiplier(BigDecimal basePrice, BigDecimal finalPrice) {
        if (basePrice == null || basePrice.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ONE;
        }
        return finalPrice.divide(basePrice, 2, RoundingMode.HALF_UP);
    }

    private String buildRuleName(CourtPricingRule rule) {
        return "Rule " + rule.getStartTime().format(HM) + " - " + rule.getEndTime().format(HM);
    }

    private LocalTime parseTime(String value, String field) {
        try {
            return LocalTime.parse(value, HM);
        } catch (Exception e) {
            throw new BadRequestException("400", field + " must match HH:mm format");
        }
    }

    private String normalizeDay(String day) {
        if (day == null) {
            throw new BadRequestException("400", "activeDays must not contain null values");
        }
        return day.trim().toUpperCase();
    }

    private short toDayOfWeek(String dayKey) {
        return switch (normalizeDay(dayKey)) {
            case "SUN" -> 0;
            case "MON" -> 1;
            case "TUE" -> 2;
            case "WED" -> 3;
            case "THU" -> 4;
            case "FRI" -> 5;
            case "SAT" -> 6;
            default -> throw new BadRequestException(
                "400",
                "activeDays only accepts: MON, TUE, WED, THU, FRI, SAT, SUN"
            );
        };
    }

    private String toDayKey(short dayOfWeek) {
        return switch (dayOfWeek) {
            case 0 -> "SUN";
            case 1 -> "MON";
            case 2 -> "TUE";
            case 3 -> "WED";
            case 4 -> "THU";
            case 5 -> "FRI";
            case 6 -> "SAT";
            default -> throw new BadRequestException("400", "Invalid day_of_week: " + dayOfWeek);
        };
    }

    private static class TimeRange {
        private final LocalTime start;
        private final LocalTime end;

        private TimeRange(LocalTime start, LocalTime end) {
            this.start = start;
            this.end = end;
        }

        private boolean overlaps(TimeRange other) {
            return start.isBefore(other.end) && other.start.isBefore(end);
        }
    }

    private static class RuleGroup {
        private final CourtPricingRule sample;
        private final List<String> days = new ArrayList<>();

        private RuleGroup(CourtPricingRule sample) {
            this.sample = sample;
        }
    }
}