package in.anobyt.dataservice.student;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final MongoTemplate mongo;
    private final ReferenceDataService referenceData;

    /** The profile is created from the token claims the first time a signed-in user needs one. */
    public StudentProfile getOrCreate(AuthUser user) {
        StudentProfile.Role role = StudentProfile.Role.of(user);
        StudentProfile found = find(user.id()).orElseGet(() -> create(user, role));
        if (found.getRole() != role) {
            mongo.updateFirst(Query.query(Criteria.where("userId").is(user.id())), new Update().set("role", role), StudentProfile.class);
            return require(user.id());
        }
        return found;
    }

    /** The auth service gave this account administrator rights. */
    public void becameAdmin(String userId) {
        mongo.updateFirst(Query.query(Criteria.where("userId").is(userId)), new Update().set("role", StudentProfile.Role.ADMIN),
                StudentProfile.class);
    }

    private StudentProfile create(AuthUser user, StudentProfile.Role role) {
        StudentProfile profile = new StudentProfile();
        profile.setUserId(user.id());
        profile.setRole(role);
        profile.setName(user.name());
        profile.setEmail(user.email());
        try {
            return mongo.insert(profile);
        } catch (DuplicateKeyException parallelRequest) {
            return require(user.id());
        }
    }

    public Optional<StudentProfile> find(String userId) {
        return Optional.ofNullable(mongo.findOne(Query.query(Criteria.where("userId").is(userId)), StudentProfile.class));
    }

    public StudentProfile require(String userId) {
        return find(userId).orElseThrow(() -> ApiException.notFound("STUDENT_NOT_FOUND", "Student not found"));
    }

    public StudentProfile update(AuthUser user, ProfileUpdateRequest request) {
        StudentProfile profile = getOrCreate(user);
        apply(profile, request);
        profile.setEmail(user.email()); // the verified address from the token, never from the body
        return mongo.save(profile);
    }

    public StudentProfile updateByAdmin(String userId, ProfileUpdateRequest request) {
        StudentProfile profile = require(userId);
        apply(profile, request);
        return mongo.save(profile);
    }

    /** Used by checkout: remembers the category chosen there when the profile does not have one yet. */
    public StudentProfile ensureCategory(AuthUser user, String requestedCategory) {
        StudentProfile profile = getOrCreate(user);
        if (profile.getCategoryCode() != null) {
            return profile;
        }
        if (requestedCategory == null || requestedCategory.isBlank()) {
            throw ApiException.badRequest("CATEGORY_REQUIRED", "Choose a student category first");
        }
        referenceData.requireCategory(requestedCategory);
        profile.setCategoryCode(requestedCategory);
        return mongo.save(profile);
    }

    private void apply(StudentProfile profile, ProfileUpdateRequest r) {
        referenceData.requireCategory(r.categoryCode());
        boolean hasTrack = r.trackCode() != null && !r.trackCode().isBlank();
        if (hasTrack) {
            referenceData.requireTrack(r.trackCode(), r.categoryCode());
        }
        profile.setName(r.name().strip());
        profile.setPhone(r.phone());
        profile.setCategoryCode(r.categoryCode());
        profile.setTrackCode(hasTrack ? r.trackCode() : null);
        profile.setEducation(r.education());
        profile.setGoals(r.goals() == null ? List.of() : r.goals());
        profile.setInterests(r.interests() == null ? List.of() : r.interests());
        profile.setExamTarget(r.examTarget());
        profile.setPlacementTarget(r.placementTarget());
        profile.setTargetYear(r.targetYear());
        profile.setLinks(r.links());
    }
}
