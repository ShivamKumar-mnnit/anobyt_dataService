package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.problems.JudgeService;
import in.anobyt.dataservice.problems.ProblemSubmission;
import in.anobyt.dataservice.tests.MockTestService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** MCQs of the question bank, and tests that mix them with coding problems. */
class McqTest extends ApiTest {

    private static final String ADMIN_MCQS = "/api/v1/admin/mcqs";
    private static final String ADMIN_PROBLEMS = "/api/v1/admin/problems";
    private static final String ADMIN_TESTS = "/api/v1/admin/tests";

    @Autowired
    JudgeService judge;
    @Autowired
    MockTestService tests;

    private static Map<String, Object> mcq(String batchId) {
        return body("question", "Which structure is LIFO?", "type", "SINGLE_CHOICE", "difficulty", "EASY", "topics", List.of("stack"),
                "options", List.of(body("key", "A", "text", "Queue"), body("key", "B", "text", "Stack")),
                "correctOptions", List.of("B"), "explanation", "Last in, first out", "batchId", batchId);
    }

    /** The fake compiler prints the input. */
    private static Map<String, Object> problem(String batchId) {
        return body("title", "Echo", "statement", "Print the input", "difficulty", "EASY", "topics", List.of("io"), "batchId", batchId,
                "editorial", "secret editorial", "examples", List.of(body("input", "1", "output", "1")),
                "testCases", List.of(body("input", "hidden-1", "expectedOutput", "hidden-1"), body("input", "2", "expectedOutput", "2")));
    }

    private String create(User user, String path, Map<String, Object> body) {
        return post(user, path, body).expect(201).text("/id");
    }

    private String test(User user, String batchId) {
        return create(user, ADMIN_TESTS, body("title", "Mixed", "durationMinutes", 30, "premium", false, "status", "PUBLISHED", "batchId", batchId));
    }

    private Response addQuestions(User user, String testId, Object... questions) {
        return post(user, ADMIN_TESTS + "/" + testId + "/questions", body("questions", List.of(questions)));
    }

    private String batch(User owner) {
        return create(owner, "/api/v1/admin/batches", body("name", "Batch of " + owner.name(), "categoryCode", "COLLEGE", "startDate", "2030-01-01",
                "status", "OPEN", "capacity", 50));
    }

    private void judgeAll() {
        judge.judgeQueued();
        tests.completeJudgedResults();
    }

    @Test
    void mcqIsAnsweredWithoutTheCompiler() {
        String id = create(superAdmin, ADMIN_MCQS, mcq(null));
        User user = student();
        String path = "/api/v1/mcqs/" + id;
        assertThat(get(user, path).expect(200).body().toString()).contains("Queue").doesNotContain("correctOptions", "Last in");
        assertThat(get(user, "/api/v1/mcqs?size=100&topic=stack&difficulty=EASY").expect(200).body().toString())
                .contains(id).doesNotContain("correctOptions", "Last in");
        JsonNode wrong = post(user, path + "/answer", body("options", List.of("A"))).expect(200).body();
        assertThat(wrong.path("correct").asBoolean()).isFalse();
        assertThat(wrong.has("correctOptions")).isFalse();
        post(user, path + "/answer", body("options", List.of("Z"))).error(400, "INVALID_ANSWER");
        post(user, path + "/answer", body("options", List.of("A", "B"))).error(400, "INVALID_ANSWER");
        post(user, path + "/answer", body("options", List.of())).error(400, "VALIDATION_FAILED");
        JsonNode right = post(user, path + "/answer", body("options", List.of("B"))).expect(200).body();
        assertThat(right.path("correct").asBoolean()).isTrue();
        assertThat(right.path("attempts").asInt()).isEqualTo(2);
        assertThat(right.path("explanation").asText()).isEqualTo("Last in, first out");
        assertThat(get(user, path).body().path("solved").asBoolean()).isTrue();
        assertThat(texts(get(user, "/api/v1/activities/me").body().path("items"), "type")).containsExactly("MCQ_SOLVED");
        get(null, path).expect(401);
        get(user, ADMIN_MCQS).expect(403);
    }

    @Test
    void mcqNeedsAValidAnswerKey() {
        Map<String, Object> wrongKey = mcq(null);
        wrongKey.put("correctOptions", List.of("Z"));
        post(superAdmin, ADMIN_MCQS, wrongKey).error(400, "INVALID_QUESTION");
        Map<String, Object> two = mcq(null);
        two.put("correctOptions", List.of("A", "B"));
        post(superAdmin, ADMIN_MCQS, two).error(400, "INVALID_QUESTION");
        two.put("type", "MULTIPLE_CHOICE");
        String answer = "/api/v1/mcqs/" + create(superAdmin, ADMIN_MCQS, two) + "/answer";
        assertThat(post(student(), answer, body("options", List.of("B"))).expect(200).body().path("correct").asBoolean()).isFalse();
        assertThat(post(student(), answer, body("options", List.of("B", "A"))).expect(200).body().path("correct").asBoolean()).isTrue();
        two.remove("options");
        post(superAdmin, ADMIN_MCQS, two).error(400, "VALIDATION_FAILED");
    }

    @Test
    void studentsAddMcqsForReview() {
        User author = student();
        User other = student();
        String id = create(author, "/api/v1/mcqs", mcq(null));
        get(other, "/api/v1/mcqs/" + id).error(404, "MCQ_NOT_FOUND");
        put(other, "/api/v1/mcqs/" + id, mcq(null)).error(404, "MCQ_NOT_FOUND");
        assertThat(get(author, "/api/v1/mcqs/my-mcqs").expect(200).body().at("/items/0/status").asText()).isEqualTo("PENDING_REVIEW");
        put(superAdmin, ADMIN_MCQS + "/" + id + "/status", body("status", "PUBLISHED")).expect(200);
        get(other, "/api/v1/mcqs/" + id).expect(200);
        put(author, "/api/v1/mcqs/" + id, mcq(null)).error(409, "MCQ_PUBLISHED");
    }

    @Test
    void administratorsWorkForTheirOwnBatches() {
        User otherAdmin = new User("Other Mcq Admin", "ADMIN");
        String mine = batch(admin);
        String theirs = batch(otherAdmin);
        post(admin, ADMIN_MCQS, mcq(null)).error(400, "BATCH_REQUIRED");
        post(admin, ADMIN_MCQS, mcq(theirs)).error(400, "UNKNOWN_BATCH");
        String mcq = create(admin, ADMIN_MCQS, mcq(mine));
        String problem = create(admin, ADMIN_PROBLEMS, problem(mine));
        get(otherAdmin, ADMIN_MCQS + "/" + mcq).expect(404);

        User member = student();
        post(member, "/api/v1/batches/" + mine + "/join", null).expect(200);
        get(member, "/api/v1/mcqs/" + mcq).expect(200);
        get(student(), "/api/v1/mcqs/" + mcq).error(404, "MCQ_NOT_FOUND");

        // Questions of a batch cannot leave it through a test.
        String everybody = test(admin, null);
        addQuestions(admin, everybody, body("mcqId", mcq)).error(400, "QUESTION_NOT_USABLE");
        addQuestions(admin, everybody, body("problemId", problem)).error(400, "QUESTION_NOT_USABLE");
        post(admin, ADMIN_TESTS, body("title", "x", "durationMinutes", 5, "batchId", theirs)).error(400, "UNKNOWN_BATCH");
        String test = test(admin, mine);
        addQuestions(admin, test, body("mcqId", mcq), body("problemId", problem)).expect(201);
        put(admin, ADMIN_TESTS + "/" + test, body("title", "Mixed", "durationMinutes", 30, "status", "PUBLISHED")).error(409, "QUESTIONS_OF_OTHER_BATCH");
        get(otherAdmin, ADMIN_TESTS + "/" + test).expect(404);
        get(otherAdmin, ADMIN_TESTS + "/" + test + "/questions").expect(404);
        delete(admin, ADMIN_PROBLEMS + "/" + problem).error(409, "IN_USE");

        post(member, "/api/v1/tests/" + test + "/attempts", null).expect(200);
        post(student(), "/api/v1/tests/" + test + "/attempts", null).error(404, "TEST_NOT_FOUND");
        assertThat(texts(get(member, "/api/v1/tests?size=100").body().path("items"), "id")).contains(test);
        assertThat(texts(get(student(), "/api/v1/tests?size=100").body().path("items"), "id")).doesNotContain(test);
    }

    private String mixedTest() {
        String test = test(admin, null);
        addQuestions(admin, test,
                body("sortOrder", 1, "mcqId", create(superAdmin, ADMIN_MCQS, mcq(null)), "marks", 2, "negativeMarks", 1),
                body("sortOrder", 2, "type", "SINGLE_CHOICE", "text", "Inline", "correctOptions", List.of("A"), "marks", 2,
                        "options", List.of(body("key", "A", "text", "1"), body("key", "B", "text", "2"))),
                body("sortOrder", 3, "problemId", create(superAdmin, ADMIN_PROBLEMS, problem(null)), "marks", 10),
                body("sortOrder", 4, "problemId", create(superAdmin, ADMIN_PROBLEMS, problem(null)), "marks", 10)).expect(201);
        return test;
    }

    private static Map<String, Object> answers(JsonNode attempt, String code3, String code4) {
        JsonNode q = attempt.path("questions");
        return body("answers", body(q.at("/0/id").asText(), body("options", List.of("B")), q.at("/1/id").asText(), body("options", List.of("A")),
                q.at("/2/id").asText(), body("language", "python", "code", code3), q.at("/3/id").asText(), body("language", "python", "code", code4)));
    }

    @Test
    void oneTestMixesMcqsAndCodingProblems() {
        String test = mixedTest();
        User user = student();
        JsonNode summary = get(user, "/api/v1/tests/" + test).expect(200).body();
        assertThat(summary.path("questionCount").asInt()).isEqualTo(4);
        assertThat(summary.path("codingQuestionCount").asInt()).isEqualTo(2);
        JsonNode attempt = post(user, "/api/v1/tests/" + test + "/attempts", null).expect(200).body();
        assertThat(texts(attempt.path("questions"), "type")).containsExactly("SINGLE_CHOICE", "SINGLE_CHOICE", "CODING", "CODING");
        assertThat(attempt.at("/questions/0/text").asText()).isEqualTo("Which structure is LIFO?");
        assertThat(attempt.at("/questions/2/coding/statement").asText()).isEqualTo("Print the input");
        assertThat(attempt.toString()).doesNotContain("correctOptions", "Last in", "hidden-1", "secret editorial");

        String id = attempt.path("id").asText();
        String path = "/api/v1/tests/attempts/" + id;
        put(user, path + "/answers", answers(attempt, "print(input())", "draft")).expect(204);
        assertThat(get(user, path).body().path("answers").toString()).contains("print(input())");
        put(user, path + "/answers", body("answers", body(attempt.at("/questions/2/id").asText(), body("language", "cobol", "code", "x"))))
                .error(400, "VALIDATION_FAILED");

        JsonNode first = post(user, path + "/submit", answers(attempt, "print(input())", "wrong")).expect(200).body();
        assertThat(first.at("/result/judging").asBoolean()).isTrue();
        assertThat(first.at("/result/pending").asInt()).isEqualTo(2);
        assertThat(first.at("/result/score").asDouble()).isEqualTo(4);
        assertThat(get(user, "/api/v1/notifications").body().toString()).doesNotContain("You scored");

        judgeAll();
        tests.completeJudgedResults();
        JsonNode done = get(user, "/api/v1/tests/results/" + id).expect(200).body();
        assertThat(done.at("/result/judging").asBoolean()).isFalse();
        assertThat(done.at("/result/score").asDouble()).isEqualTo(14);
        assertThat(done.at("/result/maxScore").asDouble()).isEqualTo(24);
        assertThat(texts(done.path("solutions"), "outcome")).containsExactly("CORRECT", "CORRECT", "CORRECT", "WRONG");
        assertThat(done.at("/solutions/2/judge/passedTests").asInt()).isEqualTo(2);
        assertThat(done.at("/solutions/3/judge/verdict").asText()).isEqualTo("WRONG_ANSWER");
        assertThat(get(user, "/api/v1/notifications").body().toString()).containsOnlyOnce("You scored 14.0 out of 24.0");
        assertThat(mongo.count(Query.query(Criteria.where("attemptId").is(id)), ProblemSubmission.class)).isEqualTo(2);
    }

    @Test
    void codeIsJudgedAgainWhenTheCompilerWasNotAvailable() {
        String test = mixedTest();
        User user = student();
        JsonNode attempt = post(user, "/api/v1/tests/" + test + "/attempts", null).expect(200).body();
        String id = attempt.path("id").asText();
        post(user, "/api/v1/tests/attempts/" + id + "/submit", answers(attempt, "print(input())", "")).expect(200);
        mongo.updateFirst(Query.query(Criteria.where("attemptId").is(id)), new Update().set("status", "DONE")
                .set("verdict", "JUDGE_UNAVAILABLE").set("judgedAt", Instant.now().minusSeconds(600)), ProblemSubmission.class);
        assertThat(get(user, "/api/v1/tests/results/" + id).body().at("/result/judging").asBoolean()).isTrue();
        tests.completeJudgedResults();
        judgeAll();
        JsonNode result = get(user, "/api/v1/tests/results/" + id).expect(200).body().path("result");
        assertThat(result.path("score").asDouble()).isEqualTo(14);
        assertThat(result.path("unattempted").asInt()).isEqualTo(1);
    }

    @Test
    void questionsFromTheBankAreChecked() {
        String test = test(admin, null);
        addQuestions(admin, test, body("type", "CODING", "text", "No problem")).error(400, "INVALID_QUESTION");
        addQuestions(admin, test, body("marks", 1)).error(400, "INVALID_QUESTION");
        addQuestions(admin, test, body("mcqId", "000000000000000000000000")).error(400, "QUESTION_NOT_USABLE");
        String pending = create(student(), "/api/v1/mcqs", mcq(null));
        addQuestions(admin, test, body("mcqId", pending)).error(400, "QUESTION_NOT_USABLE");
        Object coding = body("problemId", create(superAdmin, ADMIN_PROBLEMS, problem(null)));
        addQuestions(admin, test, Collections.nCopies(10, coding).toArray()).expect(201);
        addQuestions(admin, test, coding).error(400, "TOO_MANY_CODING_QUESTIONS");
    }
}
