package de.hsos.vs.grouptime.dto;

import de.hsos.vs.grouptime.model.Option;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PollCreateDto {
    private String title;
    private String description;
    private List<DateOptionsDto> dateOptions =  new ArrayList<>();
}