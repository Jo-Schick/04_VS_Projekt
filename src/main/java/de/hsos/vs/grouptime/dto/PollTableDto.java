package de.hsos.vs.grouptime.dto;

import de.hsos.vs.grouptime.model.Option;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PollTableDto {
    private LocalDate date;
    private List<Option> options;

    public int getColspan() {
        return options != null ? options.size() : 0;
    }
}
