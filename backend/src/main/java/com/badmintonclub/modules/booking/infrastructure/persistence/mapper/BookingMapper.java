package com.badmintonclub.modules.booking.infrastructure.persistence.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.badmintonclub.common.response.booking.BookingItemResponse;
import com.badmintonclub.common.response.booking.BookingOrderResponse;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingItemEntity;
import com.badmintonclub.modules.booking.infrastructure.persistence.entity.BookingOrderEntity;

@Component
public class BookingMapper {

    public BookingOrderResponse toOrderResponse(BookingOrderEntity entity) {
        if (entity == null) {
            return null;
        }

        List<BookingItemResponse> itemResponses = entity.getItems() == null
                ? List.of()
                : entity.getItems().stream()
                        .map(this::toItemResponse)
                        .toList();

        return BookingOrderResponse.builder()
                .id(entity.getId())
                .bookedByUserId(
                        entity.getBookedByUser() != null ? entity.getBookedByUser().getId() : null
                )
                .guestName(entity.getGuestName())
                .guestPhone(entity.getGuestPhone())
                .note(entity.getNote())
                .status(entity.getStatus() != null ? entity.getStatus().name() : null)
                .totalPrice(entity.getTotalPrice())
                .items(itemResponses)
                .build();
    }

    public BookingItemResponse toItemResponse(BookingItemEntity entity) {
        if (entity == null) {
            return null;
        }

        return BookingItemResponse.builder()
                .id(entity.getId())
                .courtId(entity.getCourt() != null ? entity.getCourt().getId() : null)
                .courtName(entity.getCourt() != null ? entity.getCourt().getName() : null)
                .startTime(entity.getStartTime())
                .endTime(entity.getEndTime())
                .price(entity.getPrice())
                .build();
    }
}
