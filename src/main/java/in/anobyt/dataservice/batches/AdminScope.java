package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.security.AuthUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * What the calling administrator may see. SUPER_ADMIN: everything. ADMIN: the batches with their email address and the
 * students in them. Every admin endpoint that returns or changes data of students has to ask this class.
 */
@Component
@RequiredArgsConstructor
public class AdminScope {

    private final MongoTemplate mongo;

    public boolean isSuperAdmin() {
        return caller().roles().contains("SUPER_ADMIN");
    }

    public String email() {
        String email = caller().email();
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }

    public String userId() {
        return caller().id();
    }

    /** Batches of an ADMIN. */
    public List<String> batchIds() {
        String email = email();
        return email.isEmpty() ? List.of() : mongo.find(Query.query(Criteria.where("adminEmail").is(email)), Batch.class).stream().map(Batch::getId).toList();
    }

    /** Students in the batches of an ADMIN. */
    public List<String> studentIds() {
        return mongo.findDistinct(Query.query(Criteria.where("batchId").in(batchIds())), "userId", BatchMember.class, String.class);
    }

    public boolean canSeeStudent(String userId) {
        return isSuperAdmin() || userId != null
                && mongo.exists(Query.query(Criteria.where("userId").is(userId).and("batchId").in(batchIds())), BatchMember.class);
    }

    /** 404, so an administrator cannot find out who else is on the platform. */
    public void requireStudent(String userId) {
        if (!canSeeStudent(userId)) {
            throw ApiException.notFound("STUDENT_NOT_FOUND", "Student not found");
        }
    }

    /** Content can be given to a batch only by its own administrator or by a super administrator. */
    public void requireBatch(String batchId) {
        if (isSuperAdmin() ? mongo.findById(batchId, Batch.class) == null : !batchIds().contains(batchId)) {
            throw ApiException.badRequest("UNKNOWN_BATCH", "Batch not found");
        }
    }

    /** The one batch of the administrator that the student belongs to, for content that was sent without a batch. */
    public String onlyBatchOf(String userId) {
        List<String> shared = new ArrayList<>(batchIds());
        shared.retainAll(mongo.findDistinct(Query.query(Criteria.where("userId").is(userId)), "batchId", BatchMember.class, String.class));
        if (shared.size() != 1) {
            throw ApiException.badRequest("BATCH_REQUIRED", "Choose the batch this is for");
        }
        return shared.get(0);
    }

    /** Limits a query to one student ({@code userId} may be null) and to the students the caller may see. */
    public Query limit(Query query, String field, String userId) {
        if (userId != null) {
            requireStudent(userId);
            return query.addCriteria(Criteria.where(field).is(userId));
        }
        return isSuperAdmin() ? query : query.addCriteria(Criteria.where(field).in(studentIds()));
    }

    private static AuthUser caller() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken token) {
            return AuthUser.from(token);
        }
        throw new IllegalStateException("AdminScope used without a signed-in caller");
    }
}
