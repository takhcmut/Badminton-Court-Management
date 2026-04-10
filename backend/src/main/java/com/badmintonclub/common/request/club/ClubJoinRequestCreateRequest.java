package com.badmintonclub.common.request.club;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ClubJoinRequestCreateRequest {

    @Size(max = 1000, message = "Join request message must be <= 1000 characters")
    private String message;
}
