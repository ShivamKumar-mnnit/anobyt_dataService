package in.anobyt.dataservice.mentors;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class MentorService {

    private final MongoTemplate mongo;

    /** What website visitors see: no e-mail address or user id. */
    public record PublicMentor(String id, String name, String headline, String bio, String photoUrl,
                               List<String> expertise, List<String> categoryCodes) {
        static PublicMentor of(Mentor m) {
            return new PublicMentor(m.getId(), m.getName(), m.getHeadline(), m.getBio(), m.getPhotoUrl(),
                    m.getExpertise(), m.getCategoryCodes());
        }
    }

    public Optional<Mentor> findActive(AuthUser user) {
        Mentor mentor = mongo.findOne(Query.query(Criteria.where("userId").is(user.id())), Mentor.class);
        if (mentor == null && user.email() != null) {
            // The e-mail in the token was verified by the Machine Token Service.
            mentor = mongo.findAndModify(Query.query(Criteria.where("email").is(user.email().toLowerCase(Locale.ROOT))
                            .and("userId").is(null)), new Update().set("userId", user.id()),
                    FindAndModifyOptions.options().returnNew(true), Mentor.class);
        }
        return Optional.ofNullable(mentor).filter(Mentor::isActive);
    }

    public Mentor require(AuthUser user) {
        return findActive(user).orElseThrow(() -> ApiException.forbidden("FORBIDDEN", "Only mentors can do this"));
    }

    public Mentor requireActive(String mentorId) {
        Mentor mentor = mongo.findById(mentorId, Mentor.class);
        if (mentor == null || !mentor.isActive()) {
            throw ApiException.badRequest("UNKNOWN_MENTOR", "Unknown or inactive mentor");
        }
        return mentor;
    }

    public String nameOf(String mentorId) {
        Mentor mentor = mentorId == null ? null : mongo.findById(mentorId, Mentor.class);
        return mentor == null ? null : mentor.getName();
    }

    public List<PublicMentor> publicList(String categoryCode) {
        Criteria criteria = Criteria.where("active").is(true);
        if (categoryCode != null) {
            criteria.and("categoryCodes").is(categoryCode);
        }
        return mongo.find(Query.query(criteria).with(Sort.by("name")), Mentor.class).stream().map(PublicMentor::of).toList();
    }

    public PublicMentor publicProfile(String id) {
        Mentor mentor = mongo.findById(id, Mentor.class);
        if (mentor == null || !mentor.isActive()) {
            throw ApiException.notFound("MENTOR_NOT_FOUND", "Mentor not found");
        }
        return PublicMentor.of(mentor);
    }
}
