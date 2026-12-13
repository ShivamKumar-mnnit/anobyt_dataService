package in.anobyt.dataservice.student;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.security.AuthUser;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.query.Criteria;

import java.util.List;

/** Student data owned by this service. Credentials and login identities stay in the Machine Token Service. */
@Getter
@Setter
@Document("student_profiles")
public class StudentProfile extends BaseDocument {

    /** "sub" claim of the access token. */
    @Indexed(unique = true)
    private String userId;
    /** Copied from the token at every visit, only to show and filter accounts. Access is always decided by the token. */
    @Indexed
    private Role role;
    private String name;
    @Indexed
    private String email;
    private String phone;
    @Indexed
    private String categoryCode;
    private String trackCode;
    private Education education;
    private List<String> goals = List.of();
    private List<String> interests = List.of();
    private String examTarget;
    private String placementTarget;
    private Integer targetYear;
    private Links links;

    public enum Role {
        USER, ADMIN, SUPER_ADMIN;

        static Role of(AuthUser user) {
            return user.roles().contains("SUPER_ADMIN") ? SUPER_ADMIN : user.isAdmin() ? ADMIN : USER;
        }
    }

    /** Accounts without administrator rights, also those stored before the role was. */
    public static Criteria notStaff(Criteria criteria) {
        return criteria.and("role").nin(Role.ADMIN, Role.SUPER_ADMIN);
    }

    public record Education(@Size(max = 150) String institution, @Size(max = 100) String degree,
                            @Size(max = 100) String branch, @Min(1990) @Max(2100) Integer graduationYear,
                            @Size(max = 20) String classGrade, @Size(max = 60) String board) {
    }

    public record Links(@Url String linkedin, @Url String github, @Url String portfolio, @Url String resume) {
    }

    /** Only http(s) links, so a stored link can never run script when the frontend renders it. */
    @java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)
    @java.lang.annotation.Target({java.lang.annotation.ElementType.FIELD, java.lang.annotation.ElementType.PARAMETER,
            java.lang.annotation.ElementType.RECORD_COMPONENT, java.lang.annotation.ElementType.TYPE_USE})
    @jakarta.validation.Constraint(validatedBy = {})
    @Pattern(regexp = "https?://\\S{3,500}")
    @jakarta.validation.ReportAsSingleViolation
    public @interface Url {
        String message() default "must be a http(s) link";

        Class<?>[] groups() default {};

        Class<? extends jakarta.validation.Payload>[] payload() default {};
    }
}
