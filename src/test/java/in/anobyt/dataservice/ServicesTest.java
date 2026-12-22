package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.booking.BookingService;
import in.anobyt.dataservice.interviews.Interview;
import in.anobyt.dataservice.problems.JudgeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ServicesTest extends ApiTest {

    @Autowired
    JudgeService judge;
    @Autowired
    BookingService bookings;

    @BeforeEach
    void prices() {
        pricePlans();
    }

    private String slot(String path, String type, User mentor, Duration in, List<String> categories) {
        return post(admin, "/api/v1/admin/" + path, body("title", "Session", "type", type, "mentorId", mentorId(mentor),
                "startsAt", Instant.now().plus(in), "durationMinutes", 45, "meetingUrl", "https://meet.example.com/x", "categoryCodes", categories)).expect(201).text("/id");
    }

    @Test
    void interviewIsBookedOnceAndGetsFeedback() {
        User mentor = mentor();
        String id = slot("interviews", "TECHNICAL", mentor, Duration.ofDays(2), List.of("COLLEGE"));
        User student = subscriber("GROWTH", "COLLEGE");
        User rival = subscriber("GROWTH", "COLLEGE");
        Response available = get(student, "/api/v1/interviews?size=100").expect(200);
        assertThat(texts(available.body().path("items"), "id")).contains(id);
        assertThat(available.body().toString()).doesNotContain("meet.example.com");
        post(student(), "/api/v1/interviews/book", body("slotId", id)).error(403, "CATEGORY_MISMATCH");

        Response booked = post(student, "/api/v1/interviews/book", body("slotId", id, "note", "Java please")).expect(201);
        assertThat(booked.text("/meetingUrl")).contains("meet.example.com");
        post(rival, "/api/v1/interviews/book", body("slotId", id)).error(409, "SLOT_NOT_AVAILABLE");
        assertThat(get(rival, "/api/v1/entitlements/check/MOCK_INTERVIEWS").body().path("used").asInt()).isZero();
        // Weekly limit of the Growth plan.
        String second = slot("interviews", "HR", mentor, Duration.ofDays(3), List.of());
        post(student, "/api/v1/interviews/book", body("slotId", second)).error(403, "USAGE_LIMIT_REACHED");

        Map<String, Object> feedback = body("overallRating", 4, "summary", "Good", "criteria", List.of(body("name", "DSA", "score", 4)));
        post(mentor(), "/api/v1/mentor/interviews/" + id + "/feedback", feedback).error(404, "SESSION_NOT_FOUND");
        post(mentor, "/api/v1/mentor/interviews/" + id + "/feedback", feedback).expect(201);
        assertThat(get(student, "/api/v1/interviews/" + id + "/feedback").expect(200).text("/summary")).isEqualTo("Good");
        get(rival, "/api/v1/interviews/" + id + "/feedback").error(404, "FEEDBACK_NOT_FOUND");
    }

    @Test
    void cancellingInTimeGivesTheUseBack() {
        User mentor = mentor();
        User student = subscriber("STARTER", "COLLEGE");
        String id = slot("support-sessions", "DOUBT_SOLVING", mentor, Duration.ofDays(1), List.of());
        post(student, "/api/v1/support/sessions/book", body("slotId", id)).expect(201);
        assertThat(get(student, "/api/v1/entitlements/check/ONE_TO_ONE_SESSIONS").body().path("allowed").asBoolean()).isFalse();
        post(student, "/api/v1/support/sessions/" + id + "/cancel", null).expect(204);
        assertThat(get(student, "/api/v1/entitlements/check/ONE_TO_ONE_SESSIONS").body().path("allowed").asBoolean()).isTrue();
        String soon = slot("support-sessions", "DOUBT_SOLVING", mentor, Duration.ofHours(2), List.of());
        post(student, "/api/v1/support/sessions/book", body("slotId", soon)).expect(201);
        post(student, "/api/v1/support/sessions/" + soon + "/cancel", null).error(409, "TOO_LATE_TO_CANCEL");
        post(superAdmin, "/api/v1/admin/support-sessions/" + soon + "/cancel", null).expect(200);
        assertThat(get(student, "/api/v1/entitlements/check/ONE_TO_ONE_SESSIONS").body().path("allowed").asBoolean()).isTrue();
        String tooFar = slot("support-sessions", "DOUBT_SOLVING", mentor, Duration.ofDays(60), List.of());
        post(student, "/api/v1/support/sessions/book", body("slotId", tooFar)).error(403, "AFTER_SUBSCRIPTION_END");
    }

    @Test
    void oneSlotManyStudents() {
        String id = slot("interviews", "HR", mentor(), Duration.ofDays(2), List.of());
        List<User> students = java.util.stream.Stream.generate(() -> subscriber("STARTER", "COLLEGE")).limit(5).toList();
        java.util.concurrent.atomic.AtomicInteger next = new java.util.concurrent.atomic.AtomicInteger();
        assertThat(inParallel(5, () -> post(students.get(next.getAndIncrement()), "/api/v1/interviews/book", body("slotId", id))))
                .containsExactly(201, 409, 409, 409, 409);
        bookings.sendReminders(Interview.class);
    }

    @Test
    void workshopSeatsAndPlans() {
        String id = post(admin, "/api/v1/admin/workshops", body("title", "Resume", "startsAt", Instant.now().plus(Duration.ofDays(3)),
                "durationMinutes", 60, "capacity", 1, "status", "PUBLISHED", "meetingUrl", "https://meet.example.com/w")).expect(201).text("/id");
        String path = "/api/v1/workshops/" + id + "/register";
        post(subscriber("STARTER", "COLLEGE"), path, null).error(403, "FEATURE_NOT_INCLUDED");
        User first = subscriber("GROWTH", "COLLEGE");
        User second = subscriber("GROWTH", "COLLEGE");
        post(first, path, null).expect(201);
        post(first, path, null).error(409, "ALREADY_REGISTERED");
        post(second, path, null).error(409, "WORKSHOP_FULL");
        assertThat(get(second, "/api/v1/workshops/" + id).body().has("meetingUrl")).isFalse();
        delete(first, path).expect(204);
        post(second, path, null).expect(201);
        assertThat(get(first, "/api/v1/entitlements/check/WORKSHOPS").body().path("used").asInt()).isZero();
        // Cancelling the workshop gives the use back.
        JsonNode workshop = get(admin, "/api/v1/admin/workshops/" + id).body();
        ((com.fasterxml.jackson.databind.node.ObjectNode) workshop).put("status", "CANCELLED");
        put(admin, "/api/v1/admin/workshops/" + id, workshop).expect(200);
        assertThat(get(second, "/api/v1/entitlements/check/WORKSHOPS").body().path("used").asInt()).isZero();
    }

    @Test
    void projectFromEnrollmentToCompletion() {
        String id = post(admin, "/api/v1/admin/projects", body("title", "Payments API", "summary", "Build it", "difficulty", "ADVANCED", "status", "PUBLISHED",
                "milestones", List.of(body("key", "design", "title", "Design")), "materials", List.of(body("title", "Starter code", "url", "https://example.com/secret-repo")))).expect(201).text("/id");
        String path = "/api/v1/projects/" + id;
        User student = subscriber("GROWTH", "COLLEGE");
        assertThat(get(student, path).body().toString()).doesNotContain("secret-repo");
        post(subscriber("STARTER", "COLLEGE"), path + "/enroll", null).error(403, "FEATURE_NOT_INCLUDED");
        String assignment = post(student, path + "/enroll", null).expect(201).text("/id");
        post(student, path + "/enroll", null).error(409, "ALREADY_ENROLLED");
        assertThat(get(student, path).body().toString()).contains("secret-repo");
        put(student, path + "/milestones/design", body("completed", true)).expect(200);
        post(student, path + "/submit", body("repositoryUrl", "ftp://x")).error(400, "VALIDATION_FAILED");
        post(student, path + "/submit", body("repositoryUrl", "https://github.com/x/y")).expect(201);
        post(student, path + "/submit", body("repositoryUrl", "https://github.com/x/y")).error(409, "NOT_SUBMITTABLE");

        User mentor = mentor();
        String review = "/api/v1/mentor/projects/" + assignment + "/review";
        post(mentor, review, body("decision", "CHANGES_REQUESTED", "feedback", "Add tests")).expect(201);
        post(mentor(), review, body("decision", "APPROVED", "feedback", "ok")).error(404, "ASSIGNMENT_NOT_FOUND");
        post(student, path + "/submit", body("repositoryUrl", "https://github.com/x/y")).expect(201);
        post(mentor, review, body("decision", "APPROVED", "rating", 5, "feedback", "Great")).expect(201);
        assertThat(get(student, path + "/my-work").expect(200).text("/assignment/status")).isEqualTo("COMPLETED");
        assertThat(get(student, "/api/v1/projects/my-projects").body()).hasSize(1);
    }

    @Test
    void doubtConversation() {
        post(student(), "/api/v1/doubts", body("subject", "Maths", "title", "T", "description", "D")).error(403, "NO_ACTIVE_SUBSCRIPTION");
        User student = subscriber("GROWTH", "JEE");
        String fileId = upload(student, "%PDF-1.4 test".getBytes(), 201);
        Response doubt = post(student, "/api/v1/doubts", body("subject", "Maths", "title", "Integrals", "description", "How?", "attachments", List.of(fileId))).expect(201);
        assertThat(doubt.text("/priority")).isEqualTo("HIGH");
        String id = doubt.text("/id");
        post(subscriber("GROWTH", "JEE"), "/api/v1/doubts", body("subject", "Maths", "title", "T", "description", "D", "attachments", List.of(fileId))).error(400, "UNKNOWN_FILE");
        get(student(), "/api/v1/doubts/" + id).error(404, "DOUBT_NOT_FOUND");
        get(student(), "/api/v1/files/" + fileId).error(404, "FILE_NOT_FOUND");

        User mentor = mentor();
        post(admin, "/api/v1/admin/mentors", body("name", "Copy", "email", mentor.email())).error(409, "ALREADY_EXISTS");
        put(admin, "/api/v1/admin/doubts/" + id + "/mentor", body("mentorId", mentorId(mentor))).expect(200);
        post(mentor(), "/api/v1/mentor/doubts/" + id + "/replies", body("text", "Hi")).error(404, "DOUBT_NOT_FOUND");
        post(mentor, "/api/v1/mentor/doubts/" + id + "/replies", body("text", "Use substitution")).expect(200);
        assertThat(get(student, "/api/v1/doubts/" + id).text("/status")).isEqualTo("ANSWERED");
        assertThat(post(student, "/api/v1/doubts/" + id + "/resolve", body("rating", 5)).expect(200).text("/status")).isEqualTo("RESOLVED");
        post(student, "/api/v1/doubts/" + id + "/replies", body("text", "Again")).error(409, "DOUBT_RESOLVED");
        upload(student, "<html>not allowed</html>".getBytes(), 400);
    }

    private String upload(User user, byte[] content, int expected) {
        String boundary = "test-boundary";
        byte[] head = ("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.pdf\"\r\nContent-Type: application/pdf\r\n\r\n").getBytes();
        byte[] tail = ("\r\n--" + boundary + "--\r\n").getBytes();
        try {
            HttpResponse<String> response = HttpClient.newHttpClient().send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/files"))
                    .header("Authorization", "Bearer " + user.token()).header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArrays(List.of(head, content, tail))).build(), HttpResponse.BodyHandlers.ofString());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(expected);
            return json.readTree(response.body()).path("id").asText();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    void careerReviewUsesThePlan() {
        User student = subscriber("STARTER", "COLLEGE");
        Map<String, Object> resume = body("type", "RESUME", "url", "https://example.com/cv.pdf");
        String id = post(student, "/api/v1/career/reviews", resume).expect(201).text("/id");
        post(student, "/api/v1/career/reviews", resume).error(403, "USAGE_LIMIT_REACHED");
        post(student, "/api/v1/career/reviews/" + id + "/withdraw", null).expect(200);
        id = post(student, "/api/v1/career/reviews", resume).expect(201).text("/id");
        post(student, "/api/v1/career/reviews", body("type", "LINKEDIN", "url", "https://linkedin.com/in/x")).error(403, "FEATURE_NOT_INCLUDED");
        post(mentor(), "/api/v1/mentor/career-reviews/" + id + "/feedback", body("score", 80, "feedback", "Shorten it")).expect(200);
        assertThat(get(student, "/api/v1/career/reviews").text("/items/0/status")).isEqualTo("REVIEWED");
    }

    @Test
    void problemHasLeetcodeLinkEditorialAndMarksPerUser() {
        User author = student();
        User reader = student();
        Map<String, Object> problem = body("title", "Two Sum", "statement", "Find two numbers", "difficulty", "EASY",
                "leetcodeUrl", "https://leetcode.com/problems/two-sum/", "editorial", "Use a hash map",
                "testCases", List.of(body("input", "1", "expectedOutput", "1")));
        Map<String, Object> untested = new java.util.HashMap<>(problem);
        untested.remove("testCases");
        post(author, "/api/v1/problems", untested).error(400, "VALIDATION_FAILED");
        for (String bad : List.of("http://leetcode.com/problems/x/", "https://leetcode.com.evil.com/problems/x/", "javascript:alert(1)")) {
            Map<String, Object> wrong = new java.util.HashMap<>(problem);
            wrong.put("leetcodeUrl", bad);
            post(author, "/api/v1/problems", wrong).error(400, "VALIDATION_FAILED");
        }
        String id = post(author, "/api/v1/problems", problem).expect(201).text("/id");
        String path = "/api/v1/problems/" + id;
        put(reader, path + "/bookmark", null).error(404, "PROBLEM_NOT_FOUND");
        put(superAdmin, "/api/v1/admin/problems/" + id + "/status", body("status", "PUBLISHED")).expect(200);

        var view = get(reader, path).expect(200).body();
        assertThat(view.path("leetcodeUrl").asText()).isEqualTo("https://leetcode.com/problems/two-sum/");
        assertThat(view.path("editorial").asText()).isEqualTo("Use a hash map");

        assertThat(inParallel(6, () -> put(reader, path + "/bookmark", null))).containsOnly(200);
        put(reader, path + "/note", body("note", " ")).error(400, "VALIDATION_FAILED");
        put(reader, path + "/note", body("note", "Remember the map")).expect(200);
        put(reader, path + "/done", null).expect(200);

        var item = get(reader, "/api/v1/problems?bookmarked=true").expect(200).body().path("items");
        assertThat(item).hasSize(1);
        assertThat(item.at("/0/note").asText()).isEqualTo("Remember the map");
        assertThat(item.at("/0/hasEditorial").asBoolean()).isTrue();
        assertThat(item.at("/0/done").asBoolean()).isTrue();
        assertThat(item.at("/0/solved").asBoolean()).isFalse();
        assertThat(get(author, path).body().toString()).doesNotContain("Remember the map");
        assertThat(get(author, "/api/v1/problems?bookmarked=true").body().path("items")).isEmpty();

        delete(reader, path + "/note").expect(200);
        delete(reader, path + "/done").expect(200);
        var cleared = delete(reader, path + "/bookmark").expect(200).body();
        assertThat(cleared.has("note")).isFalse();
        assertThat(cleared.path("done").asBoolean() || cleared.path("bookmarked").asBoolean()).isFalse();
        put(null, path + "/bookmark", null).expect(401);
    }

    @Test
    void batchProblemsAreForMembersOnly() {
        String batch = post(admin, "/api/v1/admin/batches", body("name", "Closed group", "categoryCode", "JEE",
                "startDate", LocalDate.now(), "capacity", 5, "status", "CLOSED")).expect(201).text("/id");
        User member = student();
        User outsider = student();
        String members = "/api/v1/admin/batches/" + batch + "/members";
        post(admin, members, body("userId", member.id())).error(404, "STUDENT_NOT_FOUND");
        get(member, "/api/v1/students/me").expect(200);
        post(outsider, members, body("userId", outsider.id())).error(403, "FORBIDDEN");
        post(outsider, "/api/v1/batches/" + batch + "/join", null).error(409, "BATCH_NOT_OPEN");
        assertThat(post(admin, members, body("userId", member.id())).expect(201).body()).hasSize(1);

        Map<String, Object> problem = body("title", "Sum", "statement", "Add", "difficulty", "EASY",
                "testCases", List.of(body("input", "1", "expectedOutput", "1")));
        String adminPath = "/api/v1/admin/problems";
        post(admin, adminPath, problem).error(400, "BATCH_REQUIRED");
        String everybody = post(superAdmin, adminPath, problem).expect(201).text("/id");
        problem.put("batchId", "missing");
        post(admin, adminPath, problem).error(400, "UNKNOWN_BATCH");
        problem.put("batchId", batch);
        String id = post(admin, adminPath, problem).expect(201).text("/id");

        String path = "/api/v1/problems/" + id;
        get(null, "/api/v1/problems/" + everybody).expect(401);
        get(null, path).expect(401);
        get(outsider, "/api/v1/problems/" + everybody).expect(200);
        get(outsider, path).error(404, "PROBLEM_NOT_FOUND");
        post(outsider, path + "/submit", body("language", "python", "code", "x")).error(404, "PROBLEM_NOT_FOUND");
        put(outsider, path + "/bookmark", null).error(404, "PROBLEM_NOT_FOUND");
        assertThat(texts(get(outsider, "/api/v1/problems?size=100").body().path("items"), "id")).contains(everybody).doesNotContain(id);
        assertThat(get(outsider, "/api/v1/problems?batchId=" + batch).expect(200).body().path("items")).isEmpty();
        assertThat(texts(get(member, "/api/v1/problems?size=100").body().path("items"), "id")).contains(everybody, id);
        assertThat(texts(get(member, "/api/v1/problems?batchId=" + batch).body().path("items"), "id")).containsExactly(id);
        assertThat(solve(member, id, "print(input())")).isEqualTo("ACCEPTED");

        // only a super administrator opens a batch problem to everybody; students cannot choose a batch
        problem.put("batchId", null);
        put(admin, adminPath + "/" + id, problem).error(403, "SUPER_ADMIN_REQUIRED");
        problem.put("batchId", batch);
        assertThat(post(outsider, "/api/v1/problems", problem).expect(201).body().has("batchId")).isFalse();

        delete(admin, members + "/" + member.id()).expect(204);
        get(member, path).error(404, "PROBLEM_NOT_FOUND");
    }

    @Test
    void studentProblemIsReviewedAndSolved() {
        User author = student();
        Map<String, Object> problem = body("title", "Echo", "statement", "Print the input", "difficulty", "EASY", "status", "PUBLISHED",
                "testCases", List.of(body("input", "hidden-1", "expectedOutput", "hidden-1"), body("input", "2", "expectedOutput", "2 \n")));
        Response added = post(author, "/api/v1/problems", problem).expect(201);
        String id = added.text("/id");
        assertThat(added.text("/status")).isEqualTo("PENDING_REVIEW");
        User solver = student();
        get(solver, "/api/v1/problems/" + id).error(404, "PROBLEM_NOT_FOUND");
        put(superAdmin, "/api/v1/admin/problems/" + id + "/status", body("status", "PUBLISHED")).expect(200);
        assertThat(get(solver, "/api/v1/problems/" + id).expect(200).body().toString()).doesNotContain("hidden-1");
        put(author, "/api/v1/problems/" + id, problem).error(409, "PROBLEM_PUBLISHED");

        assertThat(solve(solver, id, "crash")).isEqualTo("ERROR");
        assertThat(solve(solver, id, "wrong")).isEqualTo("WRONG_ANSWER");
        assertThat(solve(solver, id, "print(input())")).isEqualTo("ACCEPTED");
        assertThat(get(solver, "/api/v1/problems/" + id).body().path("solved").asBoolean()).isTrue();
        assertThat(get(solver, "/api/v1/problems/stats").body().path("solved").asInt()).isEqualTo(1);
        assertThat(texts(get(solver, "/api/v1/activities/me").body().path("items"), "type"))
                .containsExactly("PROBLEM_SOLVED", "PROBLEM_ATTEMPTED", "PROBLEM_ATTEMPTED", "PROBLEM_ATTEMPTED");
        assertThat(texts(get(author, "/api/v1/activities/me").body().path("items"), "type")).containsExactly("PROBLEM_ADDED");
        post(solver, "/api/v1/problems/" + id + "/submit", body("language", "cobol", "code", "x")).error(400, "VALIDATION_FAILED");
    }

    @Test
    void problemsAreNumberedAndShowTheFailedTest() {
        String admin = "/api/v1/admin/problems";
        // The fake compiler prints its input: the visible cases pass, the hidden one (listed first) does not.
        Map<String, Object> problem = body("title", "Echo", "statement", "Print the input", "difficulty", "EASY",
                "testCases", List.of(body("input", "secret", "expectedOutput", "other"),
                        body("input", "a", "expectedOutput", "a", "visible", true),
                        body("input", "b", "expectedOutput", "b", "visible", true)));
        Response first = post(superAdmin, admin, problem).expect(201);
        int number = first.body().path("number").asInt();
        assertThat(number).isPositive();
        assertThat(first.text("/authorName")).isEqualTo("Anobyt");
        String id = first.text("/id");
        assertThat(post(superAdmin, admin, problem).expect(201).body().path("number").asInt()).isEqualTo(number + 1);
        // Pending student problems get their number when published, after the ones published before.
        String pending = post(student(), "/api/v1/problems", problem).expect(201).text("/id");
        assertThat(get(superAdmin, admin + "/" + pending).body().path("number").isIntegralNumber()).isFalse();
        assertThat(put(superAdmin, admin + "/" + pending + "/status", body("status", "PUBLISHED")).expect(200).body().path("number").asInt())
                .isEqualTo(number + 2);
        // Numbers survive edits; a number in the request is ignored.
        Map<String, Object> edited = new java.util.HashMap<>(problem);
        edited.put("number", 999);
        assertThat(put(superAdmin, admin + "/" + id, edited).expect(200).body().path("number").asInt()).isEqualTo(number);

        User solver = student();
        JsonNode view = get(solver, "/api/v1/problems/" + id).expect(200).body();
        assertThat(view.path("number").asInt()).isEqualTo(number);
        assertThat(view.path("totalTests").asInt()).isEqualTo(3);
        assertThat(texts(view.path("sampleTests"), "input")).containsExactly("a", "b");
        assertThat(view.toString()).doesNotContain("secret");
        assertThat(texts(get(solver, "/api/v1/problems?q=%23" + number).body().path("items"), "id")).containsExactly(id);

        String sub = post(solver, "/api/v1/problems/" + id + "/submit", body("language", "python", "code", "print(input())")).expect(202).text("/id");
        judge.judgeQueued();
        JsonNode result = get(solver, "/api/v1/problems/submissions/" + sub).expect(200).body();
        assertThat(result.path("verdict").asText()).isEqualTo("WRONG_ANSWER");
        assertThat(result.path("passedTests").asInt()).isEqualTo(2);
        JsonNode failed = result.path("failedTest");
        assertThat(failed.path("number").asInt()).isEqualTo(3);
        assertThat(failed.path("hidden").asBoolean()).isTrue();
        assertThat(failed.path("input").asText()).isEqualTo("secret");
        assertThat(failed.path("expectedOutput").asText()).isEqualTo("other");
        assertThat(failed.path("actualOutput").asText()).isEqualTo("secret\n");
        assertThat(get(solver, "/api/v1/problems/submissions?problemId=" + id).body().toString()).doesNotContain("secret");
    }

    private String solve(User user, String problemId, String code) {
        String id = post(user, "/api/v1/problems/" + problemId + "/submit", body("language", "python", "code", code)).expect(202).text("/id");
        post(user, "/api/v1/problems/" + problemId + "/submit", body("language", "python", "code", code)).error(409, "SUBMISSION_RUNNING");
        judge.judgeQueued();
        get(student(), "/api/v1/problems/submissions/" + id).error(404, "SUBMISSION_NOT_FOUND");
        return get(user, "/api/v1/problems/submissions/" + id).expect(200).text("/verdict");
    }

    @Test
    void batchRequestIsApprovedBySuperAdmin() {
        User student = student();
        post(student, "/api/v1/requests", body("type", "BATCH_CREATION", "title", "JEE evening batch")).error(400, "BATCH_DETAILS_REQUIRED");
        Map<String, Object> batch = body("name", "JEE evening", "categoryCode", "JEE", "startDate", LocalDate.now().plusDays(7), "capacity", 2);
        String id = post(student, "/api/v1/requests", body("type", "BATCH_CREATION", "title", "JEE evening batch", "batch", batch)).expect(201).text("/id");
        assertThat(get(superAdmin, "/api/v1/admin/requests?status=PENDING&size=100").expect(200).body().toString()).contains(id);
        post(admin, "/api/v1/admin/requests/" + id + "/approve", null).error(403, "FORBIDDEN");
        Response approved = post(superAdmin, "/api/v1/admin/requests/" + id + "/approve", body("response", "Go ahead")).expect(200);
        post(superAdmin, "/api/v1/admin/requests/" + id + "/reject", null).error(409, "ALREADY_DECIDED");
        String batchId = approved.text("/resultId");
        assertThat(texts(get(student, "/api/v1/batches/my-batches").body(), "id")).containsExactly(batchId);
        post(student(), "/api/v1/batches/" + batchId + "/join", null).expect(200);
        post(student(), "/api/v1/batches/" + batchId + "/join", null).error(409, "BATCH_NOT_OPEN");
        get(student(), "/api/v1/requests/" + id).error(404, "REQUEST_NOT_FOUND");
    }

    @Test
    void adminAccessNeedsPaymentAndApproval() {
        post(student(), "/api/v1/requests", body("type", "ADMIN_ACCESS", "title", "Admin please")).error(403, "PAID_PLAN_REQUIRED");
        User user = subscriber("ELITE", "COLLEGE");
        Response request = post(user, "/api/v1/requests", body("type", "ADMIN_ACCESS", "title", "Admin please")).expect(201);
        assertThat(request.text("/planCode")).isEqualTo("ELITE");
        String path = "/api/v1/admin/requests/" + request.text("/id") + "/approve";
        post(user, path, null).error(403, "FORBIDDEN");
        post(admin, path, null).error(403, "FORBIDDEN");
        FAKE.roleChangeFails = true;
        post(superAdmin, path, null).error(502, "AUTH_SERVICE_ERROR");
        FAKE.roleChangeFails = false;
        assertThat(get(user, "/api/v1/requests/" + request.text("/id")).text("/status")).isEqualTo("PENDING");
        assertThat(FAKE.changedRoles).doesNotContainKey(user.id());
        post(superAdmin, path, null).expect(200);
        assertThat(FAKE.changedRoles).containsEntry(user.id(), "ADMIN");
    }

    @Test
    void dashboardShowsEverything() {
        User student = subscriber("GROWTH", "COLLEGE");
        post(student, "/api/v1/requests", body("type", "OTHER", "title", "Invoice with GST")).expect(201);
        JsonNode dashboard = get(student, "/api/v1/students/me/dashboard").expect(200).body();
        assertThat(dashboard.at("/subscription/current/planCode").asText()).isEqualTo("GROWTH");
        assertThat(texts(dashboard.path("recentActivity"), "type")).containsExactly("REQUEST_SUBMITTED", "SUBSCRIPTION_ACTIVATED");
        assertThat(texts(dashboard.path("recentRequests"), "title")).containsExactly("Invoice with GST");
        assertThat(dashboard.path("entitlements")).isNotEmpty();
        get(student(), "/api/v1/students/me/dashboard").expect(200);
        assertThat(get(student, "/api/v1/activities/me/calendar").expect(200).body().at("/0/count").asInt()).isEqualTo(2);

        Response overview = get(superAdmin, "/api/v1/admin/analytics/overview").expect(200);
        assertThat(overview.body().at("/pending/requests").asInt()).isPositive();
        assertThat(get(superAdmin, "/api/v1/admin/analytics/revenue").expect(200).body().at("/0/revenue").asDouble()).isPositive();
        assertThat(get(superAdmin, "/api/v1/admin/activities?userId=" + student.id()).expect(200).body().path("items")).hasSize(2);
        assertThat(get(superAdmin, "/api/v1/admin/students/" + student.id()).expect(200).text("/profile/userId")).isEqualTo(student.id());
    }

    @Test
    void openApiDocumentIsGenerated() {
        assertThat(get(null, "/v3/api-docs").expect(200).body().path("paths").size()).isGreaterThan(100);
    }
}
