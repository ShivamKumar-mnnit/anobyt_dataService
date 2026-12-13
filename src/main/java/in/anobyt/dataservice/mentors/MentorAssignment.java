package in.anobyt.dataservice.mentors;

import jakarta.validation.constraints.NotBlank;

/** Request body for assigning a mentor to something. */
public record MentorAssignment(@NotBlank String mentorId) {
}
