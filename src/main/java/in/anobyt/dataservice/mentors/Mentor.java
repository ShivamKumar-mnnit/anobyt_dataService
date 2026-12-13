package in.anobyt.dataservice.mentors;

import com.fasterxml.jackson.annotation.JsonProperty;
import in.anobyt.dataservice.common.BaseDocument;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

/**
 * An active mentor profile is what makes a user a mentor. It is linked to the login account by e-mail:
 * the first time the mentor signs in, their user id is stored.
 */
@Getter
@Setter
@Document("mentors")
public class Mentor extends BaseDocument {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Indexed(unique = true, sparse = true)
    private String userId;
    @NotBlank
    @Email
    @Indexed(unique = true)
    private String email;
    @NotBlank
    private String name;
    private String headline;
    private String bio;
    private String photoUrl;
    private List<String> expertise = List.of();
    private List<String> categoryCodes = List.of();
    @Valid
    private List<Availability> availability = List.of();
    private boolean active = true;

    public record Availability(@NotNull DayOfWeek day, @NotNull LocalTime from, @NotNull LocalTime to) {
    }
}
