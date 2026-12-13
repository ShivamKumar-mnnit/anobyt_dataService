package in.anobyt.dataservice.student;

import in.anobyt.dataservice.audit.AuditLog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * Profiles made before the role was stored get it at the next visit. Until then administrators would be listed as
 * students, so those known from the audit log are marked here. The next visit corrects the role if it has changed.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StoredRoles implements ApplicationRunner {

    private final MongoTemplate mongo;

    @Override
    public void run(ApplicationArguments args) {
        Set<String> admins = new HashSet<>(mongo.findDistinct(
                Query.query(Criteria.where("action").regex("^(POST|PUT|PATCH|DELETE) /api/v1/admin/")), "actorId", AuditLog.class, String.class));
        admins.addAll(mongo.findDistinct(Query.query(Criteria.where("action").is("ADMIN_ROLE_GRANTED")), "details.userId",
                AuditLog.class, String.class));
        long marked = mongo.updateMulti(Query.query(Criteria.where("userId").in(admins).and("role").is(null)),
                new Update().set("role", StudentProfile.Role.ADMIN), StudentProfile.class).getModifiedCount();
        log.info("Marked {} profiles as administrators", marked);
    }
}
