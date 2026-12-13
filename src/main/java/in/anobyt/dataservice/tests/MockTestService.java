package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.Categories;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.common.PublishStatus;
import in.anobyt.dataservice.entitlement.EntitlementService;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.notifications.NotificationService;
import in.anobyt.dataservice.notifications.NotificationType;
import in.anobyt.dataservice.pricing.FeatureKeys;
import in.anobyt.dataservice.tests.TestDtos.AttemptView;
import in.anobyt.dataservice.tests.TestDtos.QuestionView;
import in.anobyt.dataservice.tests.TestDtos.ResultView;
import in.anobyt.dataservice.tests.TestDtos.SolutionView;
import in.anobyt.dataservice.tests.TestDtos.TestSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class MockTestService {

    /** Network delay accepted after the time is over. */
    private static final Duration GRACE = Duration.ofSeconds(30);

    private final MongoTemplate mongo;
    private final EntitlementService entitlements;
    private final ActivityService activities;
    private final NotificationService notifications;

    public PageResponse<TestSummary> list(String userId, String category, String subject, MockTest.Type type, int page, int size) {
        Criteria criteria = Criteria.where("status").is(PublishStatus.PUBLISHED);
        if (category != null) {
            criteria.and("categoryCodes").in(Categories.orEveryone(category));
        }
        if (subject != null) {
            criteria.and("subject").is(subject);
        }
        if (type != null) {
            criteria.and("type").is(type);
        }
        return PageResponse.find(mongo, Query.query(criteria), MockTest.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
                .map(t -> summary(userId, t));
    }

    public TestSummary get(String userId, String id) {
        return summary(userId, requirePublished(id));
    }

    /** Starts an attempt, or returns the running one, so reloading the page never uses another attempt. */
    public AttemptView start(String userId, String testId) {
        MockTest test = requirePublished(testId);
        TestAttempt running = running(userId, testId);
        if (running != null && Instant.now().isBefore(running.getExpiresAt())) {
            return view(running, test);
        }
        if (running != null) {
            finish(running);
        }
        Instant now = Instant.now();
        if ((test.getAvailableFrom() != null && now.isBefore(test.getAvailableFrom()))
                || (test.getAvailableUntil() != null && now.isAfter(test.getAvailableUntil()))) {
            throw ApiException.conflict("TEST_NOT_AVAILABLE", "This test is not available right now");
        }
        if (questions(testId).isEmpty()) {
            throw ApiException.conflict("TEST_NOT_AVAILABLE", "This test has no questions yet");
        }
        String usageId;
        try {
            if (test.getMaxAttempts() != null && attempts(userId, testId) >= test.getMaxAttempts()) {
                throw ApiException.conflict("ATTEMPT_LIMIT_REACHED", "You have used all attempts for this test");
            }
            usageId = test.isPremium() ? entitlements.consume(userId, FeatureKeys.MOCK_TESTS) : null;
        } catch (ApiException limitReached) {
            // A double click: the other request may have taken the last attempt since the check above.
            TestAttempt startedInParallel = running(userId, testId);
            if (startedInParallel != null && now.isBefore(startedInParallel.getExpiresAt())) {
                return view(startedInParallel, test);
            }
            throw limitReached;
        }
        TestAttempt attempt = new TestAttempt();
        attempt.setUserId(userId);
        attempt.setTestId(testId);
        attempt.setStatus(TestAttempt.Status.IN_PROGRESS);
        attempt.setStartedAt(now);
        attempt.setExpiresAt(now.plus(Duration.ofMinutes(test.getDurationMinutes())));
        attempt.setUsageId(usageId);
        try {
            attempt = mongo.insert(attempt);
        } catch (DuplicateKeyException startedInParallel) {
            entitlements.release(usageId);
            return view(running(userId, testId), test);
        }
        activities.record(userId, ActivityType.TEST_STARTED, "Started " + test.getTitle(), testId);
        return view(attempt, test);
    }

    public AttemptView attempt(String userId, String attemptId) {
        TestAttempt attempt = requireAttempt(userId, attemptId);
        return view(attempt, mongo.findById(attempt.getTestId(), MockTest.class));
    }

    /** Replaces the saved answers of a running attempt. */
    public void saveAnswers(String userId, String attemptId, Map<String, TestAttempt.Answer> answers) {
        TestAttempt attempt = requireAttempt(userId, attemptId);
        if (!store(attempt, answers)) {
            throw ApiException.conflict("ATTEMPT_CLOSED", "The time is over or the test was already submitted");
        }
    }

    /** Answers sent after the deadline are ignored; the answers saved in time are evaluated instead. */
    public ResultView submit(String userId, String attemptId, Map<String, TestAttempt.Answer> answers) {
        TestAttempt attempt = requireAttempt(userId, attemptId);
        if (attempt.getStatus() == TestAttempt.Status.SUBMITTED) {
            return result(userId, attemptId);
        }
        store(attempt, answers);
        finish(attempt);
        return result(userId, attemptId);
    }

    private boolean store(TestAttempt attempt, Map<String, TestAttempt.Answer> answers) {
        Set<String> valid = questions(attempt.getTestId()).stream().map(TestQuestion::getId).collect(Collectors.toSet());
        Map<String, TestAttempt.Answer> known = answers.entrySet().stream()
                .filter(e -> valid.contains(e.getKey()) && e.getValue() != null && !e.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        return mongo.updateFirst(Query.query(Criteria.where("id").is(attempt.getId())
                        .and("status").is(TestAttempt.Status.IN_PROGRESS).and("expiresAt").gt(Instant.now().minus(GRACE))),
                new Update().set("answers", known), TestAttempt.class).getMatchedCount() > 0;
    }

    /** Closes the attempt and stores its result. The status change makes sure it is evaluated only once. */
    private void finish(TestAttempt attempt) {
        Instant now = Instant.now();
        TestAttempt closed = mongo.findAndModify(Query.query(Criteria.where("id").is(attempt.getId())
                        .and("status").is(TestAttempt.Status.IN_PROGRESS)),
                new Update().set("status", TestAttempt.Status.SUBMITTED)
                        .set("submittedAt", now.isBefore(attempt.getExpiresAt()) ? now : attempt.getExpiresAt()),
                FindAndModifyOptions.options().returnNew(true), TestAttempt.class);
        if (closed != null) {
            evaluate(closed);
        }
    }

    private TestResult evaluate(TestAttempt attempt) {
        MockTest test = mongo.findById(attempt.getTestId(), MockTest.class);
        TestResult result = TestEvaluator.evaluate(questions(attempt.getTestId()), attempt.getAnswers());
        result.setAttemptId(attempt.getId());
        result.setUserId(attempt.getUserId());
        result.setTestId(attempt.getTestId());
        result.setTestTitle(test == null ? "Deleted test" : test.getTitle());
        result.setTimeTakenSeconds(Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).toSeconds());
        try {
            result = mongo.insert(result);
        } catch (DuplicateKeyException evaluatedInParallel) {
            return findResult(attempt.getId());
        }
        activities.recordOnce("test:" + attempt.getId(), attempt.getUserId(), ActivityType.TEST_SUBMITTED,
                "Scored " + result.getScore() + "/" + result.getMaxScore() + " in " + result.getTestTitle(), result.getId());
        notifications.sendOnce("result:" + attempt.getId(), attempt.getUserId(), NotificationType.TEST_RESULT,
                "Result: " + result.getTestTitle(), "You scored " + result.getScore() + " out of " + result.getMaxScore() + ".", result.getId());
        return result;
    }

    /** Accepts the result id or the attempt id. */
    public ResultView result(String userId, String id) {
        TestResult result = mongo.findOne(Query.query(new Criteria().andOperator(Criteria.where("userId").is(userId),
                new Criteria().orOperator(Criteria.where("id").is(id), Criteria.where("attemptId").is(id)))), TestResult.class);
        TestAttempt attempt = mongo.findById(result == null ? id : result.getAttemptId(), TestAttempt.class);
        if (attempt == null || !attempt.getUserId().equals(userId) || attempt.getStatus() != TestAttempt.Status.SUBMITTED) {
            throw ApiException.notFound("RESULT_NOT_FOUND", "Result not found");
        }
        if (result == null) {
            result = evaluate(attempt); // the server stopped between closing and evaluating the attempt
        }
        long better = mongo.count(Query.query(Criteria.where("testId").is(result.getTestId()).and("score").gt(result.getScore())), TestResult.class);
        long participants = mongo.count(Query.query(Criteria.where("testId").is(result.getTestId())), TestResult.class);
        MockTest test = mongo.findById(result.getTestId(), MockTest.class);
        List<SolutionView> solutions = test != null && test.isSolutionsVisible() ? solutions(result, attempt) : null;
        return new ResultView(result, better + 1, participants, solutions);
    }

    public PageResponse<TestResult> results(String userId, int page, int size) {
        Query query = Query.query(Criteria.where("userId").is(userId));
        query.fields().exclude("questions");
        return PageResponse.find(mongo, query, TestResult.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public void submitExpiredAttempts() {
        for (TestAttempt attempt : mongo.find(Query.query(Criteria.where("status").is(TestAttempt.Status.IN_PROGRESS)
                .and("expiresAt").lt(Instant.now().minus(GRACE))).limit(200), TestAttempt.class)) {
            try {
                finish(attempt);
            } catch (RuntimeException e) {
                log.error("Could not submit expired attempt {}", attempt.getId(), e);
            }
        }
    }

    private List<SolutionView> solutions(TestResult result, TestAttempt attempt) {
        Map<String, TestQuestion> questions = questions(result.getTestId()).stream()
                .collect(Collectors.toMap(TestQuestion::getId, Function.identity()));
        return result.getQuestions().stream().filter(r -> questions.containsKey(r.questionId())).map(r -> {
            TestQuestion q = questions.get(r.questionId());
            return new SolutionView(q.getId(), q.getText(), q.getOptions(), r.outcome(), r.marks(),
                    attempt.getAnswers().get(q.getId()), q.getCorrectOptions(), q.getCorrectNumber(), q.getExplanation());
        }).toList();
    }

    private AttemptView view(TestAttempt a, MockTest test) {
        List<QuestionView> questions = a.getStatus() == TestAttempt.Status.IN_PROGRESS
                ? questions(a.getTestId()).stream().map(QuestionView::of).toList() : List.of();
        return new AttemptView(a.getId(), a.getTestId(), test == null ? null : test.getTitle(), a.getStatus(), a.getStartedAt(),
                a.getExpiresAt(), questions, a.getAnswers());
    }

    private TestSummary summary(String userId, MockTest t) {
        return new TestSummary(t.getId(), t.getTitle(), t.getDescription(), t.getInstructions(), t.getCategoryCodes(), t.getExam(),
                t.getSubject(), t.getType(), t.getDurationMinutes(), t.isPremium(), t.getMaxAttempts(), t.getAvailableFrom(),
                t.getAvailableUntil(), mongo.count(Query.query(Criteria.where("testId").is(t.getId())), TestQuestion.class),
                attempts(userId, t.getId()));
    }

    private long attempts(String userId, String testId) {
        return mongo.count(Query.query(Criteria.where("userId").is(userId).and("testId").is(testId)), TestAttempt.class);
    }

    private List<TestQuestion> questions(String testId) {
        return mongo.find(Query.query(Criteria.where("testId").is(testId)).with(Sort.by("sortOrder", "id")), TestQuestion.class);
    }

    private TestAttempt running(String userId, String testId) {
        return mongo.findOne(Query.query(Criteria.where("userId").is(userId).and("testId").is(testId)
                .and("status").is(TestAttempt.Status.IN_PROGRESS)), TestAttempt.class);
    }

    private TestResult findResult(String attemptId) {
        return mongo.findOne(Query.query(Criteria.where("attemptId").is(attemptId)), TestResult.class);
    }

    private TestAttempt requireAttempt(String userId, String id) {
        TestAttempt attempt = mongo.findOne(Query.query(Criteria.where("id").is(id).and("userId").is(userId)), TestAttempt.class);
        if (attempt == null) {
            throw ApiException.notFound("ATTEMPT_NOT_FOUND", "Test attempt not found");
        }
        return attempt;
    }

    private MockTest requirePublished(String id) {
        MockTest test = mongo.findById(id, MockTest.class);
        if (test == null || test.getStatus() != PublishStatus.PUBLISHED) {
            throw ApiException.notFound("TEST_NOT_FOUND", "Test not found");
        }
        return test;
    }
}
