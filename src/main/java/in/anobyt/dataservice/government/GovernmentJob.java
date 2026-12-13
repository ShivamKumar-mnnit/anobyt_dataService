package in.anobyt.dataservice.government;

import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDate;
import java.util.Map;

@Getter
@Setter
@Document("government_jobs")
@CompoundIndex(name = "source_key", def = "{'sourceId': 1, 'sourceKey': 1}", unique = true)
@CompoundIndex(name = "status_sort", def = "{'status': 1, 'sortDate': -1}")
public class GovernmentJob extends GovernmentRecord {

    private String department;
    private String qualification;
    @PositiveOrZero
    private Integer numberOfVacancies;
    private String jobLocation;
    private String jobType;
    private LocalDate applicationStartDate;
    private LocalDate applicationLastDate;
    private Map<String, String> importantDates;
    private String applicationFee;
    private String ageLimit;
    /** Only handed out to signed-in users. */
    private String applicationUrl;
}
