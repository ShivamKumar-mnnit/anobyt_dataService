package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.student.StoredRoles;
import in.anobyt.dataservice.student.StudentProfile;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** An ADMIN sees and changes only their own batches and the students in them; a SUPER_ADMIN everything. */
class AdminScopeTest extends ApiTest {

    private static final String BATCHES = "/api/v1/admin/batches";
    private static final String PROBLEMS = "/api/v1/admin/problems";

    @Autowired
    private StoredRoles storedRoles;
    private final User first = newAdmin();
    private final User second = newAdmin();

    @BeforeEach
    void prices() {
        pricePlans();
    }

    private static User newAdmin() {
        return new User("Admin " + UUID.randomUUID(), "ADMIN");
    }

    private User studentWithProfile() {
        User user = student();
        get(user, "/api/v1/students/me").expect(200);
        return user;
    }

    private static Map<String, Object> batchBody(Object... more) {
        Map<String, Object> batch = body("name", "Group", "categoryCode", "JEE", "startDate", LocalDate.now(), "capacity", 10, "status", "CLOSED");
        batch.putAll(body(more));
        return batch;
    }

    private String batch(User owner, User... members) {
        String id = post(owner, BATCHES, batchBody()).expect(201).text("/id");
        for (User member : members) {
            post(owner, BATCHES + "/" + id + "/members/emails", body("emails", List.of(member.email()))).expect(200);
        }
        return id;
    }

    private static Map<String, Object> problem(String title) {
        return body("title", title, "statement", "Print", "difficulty", "EASY", "testCases", List.of(body("input", "1", "expectedOutput", "1")));
    }

    private List<String> ids(User user, String path, String field) {
        return texts(get(user, path).expect(200).body().path("items"), field);
    }

    @Test
    void batchesBelongToOneAdministrator() {
        String own = post(first, BATCHES, batchBody("adminEmail", "someone@example.com")).expect(201).text("/id");
        assertThat(get(first, BATCHES + "/" + own).text("/adminEmail")).isEqualTo(first.email());
        assertThat(ids(first, BATCHES + "?size=100", "id")).containsExactly(own);
        assertThat(ids(second, BATCHES + "?size=100", "id")).isEmpty();
        assertThat(ids(superAdmin, BATCHES + "?size=100", "id")).contains(own);

        String path = BATCHES + "/" + own;
        get(second, path).expect(404);
        put(second, path, batchBody()).expect(404);
        delete(second, path).expect(404);
        get(second, path + "/members").expect(404);
        get(second, path + "/invites").expect(404);
        post(second, path + "/members", body("userId", "x")).expect(404);
        post(second, path + "/members/emails", body("emails", List.of("a@example.com"))).expect(404);
        post(second, path + "/join-link", null).expect(404);
        delete(second, path + "/join-link").expect(404);
        delete(second, path + "/members/x").error(404, "NOT_FOUND");

        // only the super administrator hands a batch over
        put(first, path, batchBody("adminEmail", second.email())).expect(200);
        get(second, path).expect(404);
        put(superAdmin, path, batchBody("adminEmail", second.email().toUpperCase())).expect(200);
        get(second, path).expect(200);
        get(first, path).expect(404);
        put(superAdmin, path, batchBody()).expect(200);
        get(second, path).expect(404);
    }

    @Test
    void studentsAndTheirDataAreLimitedToTheBatches() {
        User mine = subscriber("GROWTH", "COLLEGE");
        User other = subscriber("STARTER", "COLLEGE");
        String batch = batch(first, mine);
        for (User user : List.of(mine, other)) {
            post(user, "/api/v1/requests", body("type", "OTHER", "title", "Help")).expect(201);
        }

        assertThat(ids(first, "/api/v1/admin/students?size=100", "userId")).containsExactly(mine.id());
        assertThat(ids(first, "/api/v1/admin/students?q=student", "userId")).containsExactly(mine.id());
        assertThat(ids(second, "/api/v1/admin/students", "userId")).isEmpty();
        assertThat(ids(superAdmin, "/api/v1/admin/students?size=100&q=" + other.email(), "userId")).containsExactly(other.id());
        get(first, "/api/v1/admin/students/" + mine.id()).expect(200);
        get(first, "/api/v1/admin/students/" + other.id()).error(404, "STUDENT_NOT_FOUND");
        put(first, "/api/v1/admin/students/" + other.id(), body("name", "Hacked", "categoryCode", "JEE")).error(404, "STUDENT_NOT_FOUND");

        for (String list : List.of("activities", "requests", "subscriptions", "payments/orders")) {
            assertThat(ids(first, "/api/v1/admin/" + list, "userId")).as(list).isNotEmpty().containsOnly(mine.id());
            assertThat(ids(second, "/api/v1/admin/" + list, "userId")).as(list).isEmpty();
            assertThat(ids(superAdmin, "/api/v1/admin/" + list + "?size=100", "userId")).as(list).contains(mine.id(), other.id());
        }
        for (String list : List.of("activities", "subscriptions", "payments/orders")) {
            get(first, "/api/v1/admin/" + list + "?userId=" + other.id()).error(404, "STUDENT_NOT_FOUND");
        }
        String subscription = get(superAdmin, "/api/v1/admin/subscriptions?userId=" + other.id()).text("/items/0/id");
        for (String action : List.of("suspend", "resume", "cancel")) {
            post(first, "/api/v1/admin/subscriptions/" + subscription + "/" + action, body("reason", "x")).error(404, "STUDENT_NOT_FOUND");
        }
        post(first, "/api/v1/admin/subscriptions/grant", body("userId", other.id(), "plan", "ELITE", "reason", "x")).error(404, "STUDENT_NOT_FOUND");
        String order = get(superAdmin, "/api/v1/admin/payments/orders?userId=" + other.id()).text("/items/0/id");
        get(first, "/api/v1/admin/payments/orders/" + order + "/transactions").error(404, "STUDENT_NOT_FOUND");
        post(first, "/api/v1/admin/payments/orders/" + order + "/refund", body("reason", "x")).error(404, "STUDENT_NOT_FOUND");

        JsonNode overview = get(first, "/api/v1/admin/analytics/overview").expect(200).body();
        assertThat(overview.path("students").asInt()).isEqualTo(1);
        assertThat(overview.path("activeSubscriptions").asInt()).isEqualTo(1);
        assertThat(overview.at("/pending/requests").asInt()).isEqualTo(1);
        assertThat(get(second, "/api/v1/admin/analytics/overview").body().path("students").asInt()).isZero();
        assertThat(get(first, "/api/v1/admin/analytics/revenue").expect(200).body().at("/0/orders").asInt()).isEqualTo(1);
        assertThat(get(second, "/api/v1/admin/analytics/revenue").expect(200).body()).isEmpty();
        for (String list : List.of("interviews", "support-sessions", "projects/assignments", "audit-logs")) {
            get(first, "/api/v1/admin/" + list).expect(200);
        }

        // out of the batch, out of sight
        delete(first, BATCHES + "/" + batch + "/members/" + mine.id()).expect(204);
        get(first, "/api/v1/admin/students/" + mine.id()).error(404, "STUDENT_NOT_FOUND");
    }

    @Test
    void announcementsGoToABatch() {
        User mine = studentWithProfile();
        User other = studentWithProfile();
        String batch = batch(first, mine);
        String path = "/api/v1/admin/announcements";
        post(first, path, body("title", "T", "message", "m", "status", "PUBLISHED")).error(400, "BATCH_REQUIRED");
        post(second, path, body("title", "T", "message", "m", "status", "PUBLISHED", "batchId", batch)).error(400, "UNKNOWN_BATCH");
        String id = post(first, path, body("title", "Batch news", "message", "m", "status", "PUBLISHED", "batchId", batch)).expect(201).text("/id");
        post(first, path, body("title", "Batch draft", "message", "m", "batchId", batch)).expect(201);
        post(superAdmin, path, body("title", "News for all", "message", "m", "status", "PUBLISHED")).expect(201);

        JsonNode seen = get(mine, "/api/v1/announcements").expect(200).body();
        assertThat(texts(seen, "title")).contains("Batch news", "News for all").doesNotContain("Batch draft");
        assertThat(texts(seen, "batchName")).contains("Group");
        assertThat(texts(get(other, "/api/v1/announcements").body(), "title")).contains("News for all").doesNotContain("Batch news");
        assertThat(get(null, "/api/v1/content/announcements").expect(200).body().toString()).contains("News for all").doesNotContain("Batch news");
        get(null, "/api/v1/announcements").expect(401);

        assertThat(ids(first, path, "title")).containsExactlyInAnyOrder("Batch news", "Batch draft");
        assertThat(ids(second, path, "title")).isEmpty();
        delete(second, path + "/" + id).expect(404);
        put(first, path + "/" + id, body("title", "T", "message", "m", "status", "PUBLISHED")).error(400, "BATCH_REQUIRED");
        delete(first, path + "/" + id).expect(204);
    }

    @Test
    void studentsAppearInTheListAsSoonAsTheyUseTheSite() {
        User joined = student();
        String batch = batch(first);
        String code = post(first, BATCHES + "/" + batch + "/join-link", null).text("/joinCode");
        post(joined, "/api/v1/batches/join/" + code, null).expect(200);
        assertThat(ids(first, "/api/v1/admin/students", "name")).containsExactly(joined.name());

        User visitor = student();
        get(visitor, "/api/v1/announcements").expect(200);
        String search = "/api/v1/admin/students?q=" + visitor.name().replace(" ", "%20");
        assertThat(ids(superAdmin, search, "name")).containsExactly(visitor.name());
        assertThat(ids(first, search, "name")).isEmpty();
    }

    @Test
    void studentsAndAdministratorsCanBeListedSeparately() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        User learner = new User("Learner " + tag, "USER");
        User staff = new User("Staff " + tag, "ADMIN");
        User owner = new User("Owner " + tag, "SUPER_ADMIN");
        get(learner, "/api/v1/announcements").expect(200);
        get(staff, "/api/v1/admin/students").expect(200); // opening the admin area is enough
        get(owner, "/api/v1/admin/students").expect(200);

        String list = "/api/v1/admin/students?q=" + tag;
        assertThat(ids(superAdmin, list, "name")).containsExactlyInAnyOrder(learner.name(), staff.name(), owner.name());
        assertThat(ids(superAdmin, list + "&role=USER", "name")).containsExactly(learner.name());
        assertThat(ids(superAdmin, list + "&role=ADMIN", "name")).containsExactly(staff.name());
        assertThat(ids(superAdmin, list + "&role=SUPER_ADMIN", "name")).containsExactly(owner.name());
        get(superAdmin, list + "&role=BOSS").expect(400);
        assertThat(ids(first, list, "name")).isEmpty();

        // The stored role follows the token
        User promoted = new User(learner.id(), learner.name(), "ADMIN");
        get(promoted, "/api/v1/admin/students").expect(200);
        assertThat(ids(superAdmin, list + "&role=USER", "name")).isEmpty();
        assertThat(get(promoted, "/api/v1/students/me").text("/role")).isEqualTo("ADMIN");
        // and cannot be set by the account itself
        put(staff, "/api/v1/students/me", body("name", staff.name(), "categoryCode", "JEE", "role", "SUPER_ADMIN"));
        assertThat(get(staff, "/api/v1/students/me").text("/role")).isEqualTo("ADMIN");
    }

    @Test
    void administratorsFromBeforeTheRoleWasStoredAreMarked() {
        String tag = UUID.randomUUID().toString().substring(0, 8);
        User staff = new User("Old staff " + tag, "ADMIN");
        User learner = new User("Old learner " + tag, "USER");
        batch(staff);
        get(learner, "/api/v1/announcements").expect(200);
        mongo.updateMulti(new Query(), new Update().unset("role"), StudentProfile.class);
        String list = "/api/v1/admin/students?q=" + tag;
        assertThat(ids(superAdmin, list + "&role=ADMIN", "name")).isEmpty();

        storedRoles.run(null);
        assertThat(ids(superAdmin, list + "&role=ADMIN", "name")).containsExactly(staff.name());
        assertThat(ids(superAdmin, list + "&role=USER", "name")).containsExactly(learner.name());
    }

    @Test
    void announcementsCanGoToChosenStudents() {
        User chosen = studentWithProfile();
        User classmate = studentWithProfile();
        User outsider = studentWithProfile();
        String batch = batch(first, chosen, classmate);
        String path = "/api/v1/admin/announcements";
        String chosenId = get(chosen, "/api/v1/students/me").text("/userId");
        String outsiderId = get(outsider, "/api/v1/students/me").text("/userId");
        Map<String, Object> toOne = body("title", "Only one", "message", "m", "status", "PUBLISHED", "batchId", batch, "studentIds", List.of(chosenId));
        String id = post(first, path, toOne).expect(201).text("/id");
        post(first, path, body("title", "T", "message", "m", "batchId", batch, "studentIds", List.of(chosenId, outsiderId))).error(400, "UNKNOWN_STUDENT");
        post(first, path, body("title", "T", "message", "m", "studentIds", List.of(chosenId))).error(400, "BATCH_REQUIRED");
        post(superAdmin, path, body("title", "T", "message", "m", "studentIds", List.of("nobody"))).error(400, "UNKNOWN_STUDENT");
        post(superAdmin, path, body("title", "Picked by super", "message", "m", "status", "PUBLISHED", "studentIds", List.of(chosenId, outsiderId))).expect(201);

        JsonNode seen = get(chosen, "/api/v1/announcements").expect(200).body();
        assertThat(texts(seen, "title")).contains("Only one", "Picked by super");
        assertThat(seen.toString()).doesNotContain(outsiderId);
        assertThat(texts(get(classmate, "/api/v1/announcements").body(), "title")).doesNotContain("Only one", "Picked by super");
        assertThat(texts(get(outsider, "/api/v1/announcements").body(), "title")).contains("Picked by super").doesNotContain("Only one");
        assertThat(get(null, "/api/v1/content/announcements").body().toString()).doesNotContain("Only one", "Picked by super");
        assertThat(ids(first, path, "title")).containsExactly("Only one");

        // Leaving the batch ends access
        delete(first, BATCHES + "/" + batch + "/members/" + chosenId).expect(204);
        assertThat(texts(get(chosen, "/api/v1/announcements").body(), "title")).doesNotContain("Only one");
        delete(first, path + "/" + id).expect(204);
    }

    @Test
    void problemsAreReviewedByTheAdministratorOfTheBatch() {
        User mine = studentWithProfile();
        User classmate = studentWithProfile();
        User other = studentWithProfile();
        String batch = batch(first, mine, classmate);
        String fromMine = post(mine, "/api/v1/problems", problem("Mine")).expect(201).text("/id");
        String fromOther = post(other, "/api/v1/problems", problem("Other")).expect(201).text("/id");

        assertThat(ids(first, PROBLEMS + "?status=PENDING_REVIEW&size=100", "id")).containsExactly(fromMine);
        assertThat(ids(first, PROBLEMS + "?q=other", "id")).isEmpty();
        assertThat(ids(second, PROBLEMS + "?size=100", "id")).isEmpty();
        assertThat(ids(superAdmin, PROBLEMS + "?status=PENDING_REVIEW&size=100", "id")).contains(fromMine, fromOther);
        Map<String, Object> publish = body("status", "PUBLISHED");
        get(first, PROBLEMS + "/" + fromOther).expect(404);
        put(first, PROBLEMS + "/" + fromOther + "/status", publish).expect(404);
        put(first, PROBLEMS + "/" + fromOther, problem("Changed")).expect(404);
        delete(first, PROBLEMS + "/" + fromOther).expect(404);

        // an administrator publishes for the batch, the super administrator for everybody
        put(first, PROBLEMS + "/" + fromMine + "/status", body("status", "PUBLISHED", "batchId", batch(second))).error(400, "UNKNOWN_BATCH");
        assertThat(put(first, PROBLEMS + "/" + fromMine + "/status", publish).expect(200).text("/batchId")).isEqualTo(batch);
        get(classmate, "/api/v1/problems/" + fromMine).expect(200);
        get(other, "/api/v1/problems/" + fromMine).error(404, "PROBLEM_NOT_FOUND");
        put(second, PROBLEMS + "/" + fromMine + "/status", body("status", "ARCHIVED")).expect(404);
        assertThat(put(superAdmin, PROBLEMS + "/" + fromOther + "/status", publish).expect(200).body().has("batchId")).isFalse();
        get(classmate, "/api/v1/problems/" + fromOther).expect(200);
        get(first, PROBLEMS + "/" + fromOther).expect(404);

        // a student in two batches of the same administrator: the batch has to be chosen
        String secondBatch = batch(first, mine);
        String again = post(mine, "/api/v1/problems", problem("Again")).expect(201).text("/id");
        put(first, PROBLEMS + "/" + again + "/status", publish).error(400, "BATCH_REQUIRED");
        publish.put("batchId", secondBatch);
        assertThat(put(first, PROBLEMS + "/" + again + "/status", publish).expect(200).text("/batchId")).isEqualTo(secondBatch);

        Map<String, Object> foreign = problem("Foreign");
        foreign.put("batchId", batch);
        post(second, PROBLEMS, foreign).error(400, "UNKNOWN_BATCH");
    }
}
