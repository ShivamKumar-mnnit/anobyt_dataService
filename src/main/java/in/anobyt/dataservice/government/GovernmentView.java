package in.anobyt.dataservice.government;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;

/**
 * Public form of a job or a result. {@code kind} is "jobs" or "results". The application and result links are
 * left out: they need a signed-in user.
 */
@Schema(name = "GovernmentListing")
public record GovernmentView(
        String id, String kind, String title, String organization, String department, String examinationName,
        String examinationStage, String examCategory, String state, String qualification, Integer numberOfVacancies,
        String jobLocation, String jobType, LocalDate applicationStartDate, LocalDate applicationLastDate,
        ApplicationStatus applicationStatus, Map<String, String> importantDates, String applicationFee,
        String ageLimit, String officialNotificationUrl, boolean officialLinkAvailable, String sourceName,
        String sourceUrl, Instant publishedAt, Instant updatedAt, GovernmentRecord.Status status) {

    /** UNKNOWN: the source gives no closing date. */
    public enum ApplicationStatus { UPCOMING, OPEN, CLOSED, UNKNOWN }

    static GovernmentView of(GovernmentJob j, ZoneId zone) {
        return new GovernmentView(j.getId(), "jobs", j.getTitle(), j.getOrganization(), j.getDepartment(),
                j.getExaminationName(), null, j.getExamCategory(), j.getState(), j.getQualification(),
                j.getNumberOfVacancies(), j.getJobLocation(), j.getJobType(), j.getApplicationStartDate(),
                j.getApplicationLastDate(), applicationStatus(j, LocalDate.now(zone)), j.getImportantDates(),
                j.getApplicationFee(), j.getAgeLimit(), j.getOfficialNotificationUrl(), j.getApplicationUrl() != null,
                j.getSourceName(), j.getSourceUrl(), j.getPublishedAt(), j.getUpdatedAt(), j.getStatus());
    }

    static GovernmentView of(GovernmentResult r) {
        return new GovernmentView(r.getId(), "results", r.getTitle(), r.getOrganization(), null,
                r.getExaminationName(), r.getExaminationStage(), r.getExamCategory(), r.getState(), null, null, null,
                null, null, null, null, null, null, null, r.getOfficialNotificationUrl(),
                r.getOfficialResultUrl() != null, r.getSourceName(), r.getSourceUrl(), r.getPublishedAt(),
                r.getUpdatedAt(), r.getStatus());
    }

    private static ApplicationStatus applicationStatus(GovernmentJob job, LocalDate today) {
        if (job.getApplicationLastDate() != null && job.getApplicationLastDate().isBefore(today)) {
            return ApplicationStatus.CLOSED;
        }
        if (job.getApplicationStartDate() != null && job.getApplicationStartDate().isAfter(today)) {
            return ApplicationStatus.UPCOMING;
        }
        return job.getApplicationLastDate() == null ? ApplicationStatus.UNKNOWN : ApplicationStatus.OPEN;
    }
}
