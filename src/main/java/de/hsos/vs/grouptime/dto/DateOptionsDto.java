package de.hsos.vs.grouptime.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DateOptionsDto {
    private LocalDate date;
    private List<TimeRangeDto> timeRanges = new ArrayList<>();
}