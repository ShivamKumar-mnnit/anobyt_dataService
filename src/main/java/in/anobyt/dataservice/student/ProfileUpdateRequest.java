package in.anobyt.dataservice.student;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 100) String name,
        @Pattern(regexp = "\\+?[0-9]{10,15}", message = "must be 10 to 15 digits") String phone,
        @NotBlank String categoryCode,
        String trackCode,
        @Valid StudentProfile.Education education,
        @Size(max = 20) List<@NotBlank @Size(max = 200) String> goals,
        @Size(max = 20) List<@NotBlank @Size(max = 100) String> interests,
        @Size(max = 150) String examTarget,
        @Size(max = 150) String placementTarget,
        @Min(2000) @Max(2100) Integer targetYear,
        @Valid StudentProfile.Links links) {
}
