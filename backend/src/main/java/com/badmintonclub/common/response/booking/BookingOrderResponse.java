package com.badmintonclub.common.response.booking;

import java.util.List;
import java.math.BigDecimal;
import java.util.UUID;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class BookingOrderResponse {
    private UUID id;
    private UUID bookedByUserId;
    private String guestName;
    private String guestPhone;
    private String note;
    private String status;
    private BigDecimal totalPrice;
    private List<BookingItemResponse> items;
}
