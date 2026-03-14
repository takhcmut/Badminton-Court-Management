package com.badmintonclub.common.request.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateBookingRequest {

    @NotNull(message = "Sân không được để trống")
    private UUID courtId;

    private UUID bookedByUserId;

    @NotNull(message = "Trạng thái khách vãng lai không được để trống")
    private Boolean isGuest;

    @Size(max = 150, message = "Tên khách không được vượt quá 150 ký tự")
    private String guestName;

    @Size(max = 20, message = "Số điện thoại khách không được vượt quá 20 ký tự")
    private String guestPhone;

    @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự")
    private String note;

    @Valid
    @NotEmpty(message = "Danh sách khung giờ đặt không được rỗng")
    private List<CreateBookingItemRequest> items = new ArrayList<>();

    @AssertTrue(message = "Thông tin người đặt không hợp lệ")
    public boolean isBookerInfoValid() {
        if (Boolean.TRUE.equals(isGuest)) {
            return guestName != null && !guestName.isBlank()
                    && guestPhone != null && !guestPhone.isBlank();
        }
        return bookedByUserId != null;
    }
}