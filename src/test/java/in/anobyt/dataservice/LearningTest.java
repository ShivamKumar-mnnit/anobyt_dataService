package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.tests.MockTestService;
import in.anobyt.dataservice.tests.TestAttempt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class LearningTest extends ApiTest {

    @Autowired
    MockTestService testService;

    @BeforeEach
    void prices() {
        pricePlans();
    }

    private String createTest(boolean premium, Integer maxAttempts) {
        String id = post(admin, "/api/v1/admin/tests", body("title", "Kinematics", "subject", "Physics", "durationMinutes", 30,
                "premium", premium, "maxAttempts", maxAttempts, "status", "PUBLISHED")).expect(201).text("/id");
        List<Map<String, Object>> options = List.of(body("key", "A", "text", "1"), body("key", "B", "text", "2"), body("key", "C", "text", "3"));
        post(admin, "/api/v1/admin/tests/" + id + "/questions", body("questions", List.of(
                body("sortOrder", 1, "type", "SINGLE_CHOICE", "text", "Q1", "options", options, "correctOptions", List.of("A"), "marks", 4, "negativeMarks", 1, "subject", "Physics", "topic", "Motion", "explanation", "Because"),
                body("sortOrder", 2, "type", "MULTIPLE_CHOICE", "text", "Q2", "options", options, "correctOptions", List.of("A", "B"), "marks", 4, "negativeMarks", 1, "subject", "Physics", "topic", "Motion"),
                body("sortOrder", 3, "type", "NUMERIC", "text", "Q3", "correctNumber", 9.8, "tolerance", 0.1, "marks", 4, "subject", "Physics", "topic", "Gravity")))).expect(201);
        return id;
    }

    private static Map<String, Object> answers(JsonNode attempt, List<String> first, List<String> second, Double number) {
        JsonNode q = attempt.path("questions");
        Map<String, Object> answers = body(q.at("/0/id").asText(), body("options", first), q.at("/1/id").asText(), body("options", second));
        if (number != null) {
            answers.put(q.at("/2/id").asText(), body("number", number));
        }
        return body("answers", answers);
    }

    @Test
    void attemptIsEvaluatedOnTheServer() {
        String testId = createTest(false, null);
        User user = student();
        Response attempt = post(user, "/api/v1/tests/" + testId + "/attempts", null).expect(200);
        assertThat(attempt.body().toString()).doesNotContain("correctOptions", "correctNumber", "Because");
        String id = attempt.text("/id");
        assertThat(post(user, "/api/v1/tests/" + testId + "/attempts", null).text("/id")).isEqualTo(id);

        JsonNode result = post(user, "/api/v1/tests/attempts/" + id + "/submit",
                answers(attempt.body(), List.of("A"), List.of("A"), 9.75)).expect(200).body();
        assertThat(result.at("/result/score").asDouble()).isEqualTo(7); // 4 - 1 + 4
        assertThat(result.at("/result/maxScore").asDouble()).isEqualTo(12);
        assertThat(result.path("rank").asInt()).isEqualTo(1);
        assertThat(result.at("/solutions/0/explanation").asText()).isEqualTo("Because");
        // Submitting again changes nothing.
        assertThat(post(user, "/api/v1/tests/attempts/" + id + "/submit", answers(attempt.body(), List.of("A"), List.of("A", "B"), 9.8))
                .expect(200).body().at("/result/score").asDouble()).isEqualTo(7);
        get(student(), "/api/v1/tests/results/" + id).error(404, "RESULT_NOT_FOUND");
        get(student(), "/api/v1/tests/attempts/" + id).error(404, "ATTEMPT_NOT_FOUND");
        assertThat(texts(get(user, "/api/v1/activities/me").body().path("items"), "type")).containsExactly("TEST_SUBMITTED", "TEST_STARTED");
    }

    @Test
    void lateAnswersAreIgnoredAndSavedOnesCount() {
        String testId = createTest(false, null);
        User user = student();
        Response attempt = post(user, "/api/v1/tests/" + testId + "/attempts", null).expect(200);
        String id = attempt.text("/id");
        put(user, "/api/v1/tests/attempts/" + id + "/answers", answers(attempt.body(), List.of("A"), List.of(), null)).expect(204);
        mongo.updateFirst(Query.query(Criteria.where("id").is(id)), new Update().set("expiresAt", Instant.now().minusSeconds(60)), TestAttempt.class);
        put(user, "/api/v1/tests/attempts/" + id + "/answers", answers(attempt.body(), List.of("A"), List.of("A", "B"), 9.8)).error(409, "ATTEMPT_CLOSED");
        testService.submitExpiredAttempts();
        assertThat(get(user, "/api/v1/tests/results/" + id).expect(200).body().at("/result/score").asDouble()).isEqualTo(4);
    }

    @Test
    void premiumTestsUseTheMonthlyLimitEvenInParallel() {
        String testId = createTest(true, null);
        post(student(), "/api/v1/tests/" + testId + "/attempts", null).error(403, "NO_ACTIVE_SUBSCRIPTION");
        User user = subscriber("STARTER", "JEE");
        List<String> tests = List.of(testId, createTest(true, null), createTest(true, null), createTest(true, null), createTest(true, null), createTest(true, null));
        java.util.Iterator<String> next = java.util.Collections.synchronizedList(new java.util.ArrayList<>(tests)).iterator();
        List<Integer> statuses = inParallel(6, () -> {
            String id;
            synchronized (next) {
                id = next.next();
            }
            return post(user, "/api/v1/tests/" + id + "/attempts", null);
        });
        assertThat(statuses).containsExactly(200, 200, 200, 200, 403, 403);
        JsonNode check = get(user, "/api/v1/entitlements/check/MOCK_TESTS").body();
        assertThat(check.path("reason").asText()).isEqualTo("USAGE_LIMIT_REACHED");
        assertThat(check.path("used").asInt()).isEqualTo(4);
    }

    @Test
    void parallelStartsCreateOneAttemptAndUseOneUnit() {
        String testId = createTest(true, 1);
        User user = subscriber("STARTER", "JEE");
        assertThat(inParallel(6, () -> post(user, "/api/v1/tests/" + testId + "/attempts", null))).containsOnly(200);
        assertThat(get(user, "/api/v1/entitlements/check/MOCK_TESTS").body().path("used").asInt()).isEqualTo(1);
    }

    @Test
    void questionsWithoutValidAnswerKeyAreRejected() {
        String id = createTest(false, null);
        post(admin, "/api/v1/admin/tests/" + id + "/questions", body("questions", List.of(body("text", "Bad", "type", "SINGLE_CHOICE",
                "options", List.of(body("key", "A", "text", "1"), body("key", "B", "text", "2")), "correctOptions", List.of("Z"))))).error(400, "INVALID_QUESTION");
    }

    @Test
    void performanceShowsWeakTopics() {
        User user = subscriber("STARTER", "JEE");
        for (int i = 0; i < 2; i++) {
            Response attempt = post(user, "/api/v1/tests/" + createTest(false, null) + "/attempts", null).expect(200);
            post(user, "/api/v1/tests/attempts/" + attempt.text("/id") + "/submit", answers(attempt.body(), List.of("B"), List.of("C"), 9.8)).expect(200);
        }
        JsonNode performance = get(user, "/api/v1/students/me/performance").expect(200).body();
        assertThat(texts(performance.path("weakTopics"), "topic")).containsExactly("Motion");
        get(student(), "/api/v1/students/me/performance").error(403, "NO_ACTIVE_SUBSCRIPTION");
    }

    @Test
    void premiumResourcesAreLockedWithoutSubscription() {
        String id = post(admin, "/api/v1/admin/resources", body("title", "Notes", "type", "NOTES", "content", "secret notes", "premium", true, "status", "PUBLISHED")).expect(201).text("/id");
        User free = student();
        assertThat(get(free, "/api/v1/resources?size=100").expect(200).body().toString()).contains("\"locked\":true").doesNotContain("secret notes");
        get(free, "/api/v1/resources/" + id).error(403, "NO_ACTIVE_SUBSCRIPTION");
        User paid = subscriber("STARTER", "COLLEGE");
        assertThat(get(paid, "/api/v1/resources/" + id).expect(200).text("/content")).isEqualTo("secret notes");
        post(paid, "/api/v1/resources/" + id + "/complete", null).expect(204);
        post(paid, "/api/v1/resources/" + id + "/complete", null).expect(204);
        assertThat(get(paid, "/api/v1/students/me/progress").body().path("resourcesCompleted").asInt()).isEqualTo(1);
    }

    @Test
    void studyPlans() {
        User user = student();
        get(user, "/api/v1/students/me").expect(200);
        Response own = post(user, "/api/v1/study-plans", body("title", "This week", "tasks", List.of(body("title", "Read chapter 1")))).expect(201);
        String plan = "/api/v1/study-plans/" + own.text("/id");
        assertThat(put(user, plan + "/tasks/" + own.text("/tasks/0/id"), body("completed", true)).expect(200).body().at("/tasks/0/completed").asBoolean()).isTrue();
        assertThat(get(user, "/api/v1/activities/me/streak").body().path("current").asInt()).isEqualTo(1);
        delete(student(), plan).error(404, "PLAN_NOT_FOUND");
        Response assigned = post(mentor(), "/api/v1/mentor/students/" + user.id() + "/study-plans", body("title", "Revision", "tasks", List.of(body("title", "Optics")))).expect(201);
        delete(user, "/api/v1/study-plans/" + assigned.text("/id")).error(403, "PLAN_ASSIGNED");
        delete(user, plan).expect(204);
    }
}
