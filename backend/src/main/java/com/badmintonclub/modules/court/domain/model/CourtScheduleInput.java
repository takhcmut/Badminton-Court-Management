package com.badmintonclub.modules.court.domain.model;

import java.time.LocalTime;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CourtScheduleInput {
    private LocalTime openTime;
    private LocalTime closeTime;
}
