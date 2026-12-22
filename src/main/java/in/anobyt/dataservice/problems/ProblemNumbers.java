package in.anobyt.dataservice.problems;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bson.Document;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Gives problems their number: 1, 2, 3 ... in the order they are published. A number is never reused, even when a
 * problem is archived or deleted. The next number lives in the {@code counters} collection, so two administrators
 * publishing at the same moment still get different numbers (the unique index on {@code number} guards this as well).
 *
 * <p>On start, published problems that have no number yet (those from before numbering existed) are numbered in the
 * order they were created.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ProblemNumbers implements ApplicationRunner {

    private static final String COUNTERS = "counters";
    private static final String KEY = "problems";

    private final MongoTemplate mongo;

    /** Numbers the problem if it is published and has no number yet. Call before saving it. */
    public void assignIfPublished(Problem problem) {
        if (problem.getNumber() == null && problem.getStatus() == Problem.Status.PUBLISHED) {
            problem.setNumber(next());
        }
    }

    @Override
    public void run(ApplicationArguments args) {
        catchUpCounter();
        List<Problem> missing = mongo.find(Query.query(Criteria.where("status").is(Problem.Status.PUBLISHED).and("number").is(null))
                .with(Sort.by("createdAt", "id")), Problem.class);
        for (Problem p : missing) {
            // A field update, not a save: no version conflict with an administrator editing the problem right now.
            mongo.updateFirst(Query.query(Criteria.where("id").is(p.getId()).and("number").is(null)),
                    new Update().set("number", next()), Problem.class);
        }
        if (!missing.isEmpty()) {
            log.info("Numbered {} problems", missing.size());
        }
    }

    private int next() {
        Document counter = mongo.findAndModify(Query.query(Criteria.where("_id").is(KEY)), new Update().inc("seq", 1),
                FindAndModifyOptions.options().upsert(true).returnNew(true), Document.class, COUNTERS);
        return ((Number) counter.get("seq")).intValue();
    }

    /** The counter never falls behind the highest number in use, for example after a database was restored. */
    private void catchUpCounter() {
        Problem highest = mongo.findOne(Query.query(Criteria.where("number").ne(null)).with(Sort.by(Sort.Direction.DESC, "number")).limit(1),
                Problem.class);
        if (highest != null) {
            mongo.upsert(Query.query(Criteria.where("_id").is(KEY)), new Update().max("seq", highest.getNumber()), COUNTERS);
        }
    }
}
