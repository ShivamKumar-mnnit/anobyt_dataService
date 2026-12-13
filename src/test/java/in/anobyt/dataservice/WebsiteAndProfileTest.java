package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class WebsiteAndProfileTest extends ApiTest {

    @Test
    void onlyPublishedContentIsPublic() {
        post(admin, "/api/v1/admin/content", content("draft-post", "DRAFT", null)).expect(201);
        post(admin, "/api/v1/admin/content", content("future-post", "PUBLISHED", Instant.now().plusSeconds(3600))).expect(201);
        post(admin, "/api/v1/admin/content", content("live-post", "PUBLISHED", null)).expect(201);
        assertThat(texts(get(null, "/api/v1/content/blogs").expect(200).body().path("items"), "slug"))
                .contains("live-post").doesNotContain("draft-post", "future-post");
        get(null, "/api/v1/content/blogs/live-post").expect(200);
        get(null, "/api/v1/content/blogs/draft-post").error(404, "CONTENT_NOT_FOUND");
        get(null, "/api/v1/content/unknown").error(404, "CONTENT_NOT_FOUND");
        post(admin, "/api/v1/admin/content", content("live-post", "DRAFT", null)).error(409, "ALREADY_EXISTS");
    }

    private static Map<String, Object> content(String slug, String status, Instant publishAt) {
        return body("section", "BLOGS", "slug", slug, "title", slug, "body", "Text", "status", status, "publishAt", publishAt);
    }

    @Test
    void announcementsCanTargetACategory() {
        post(superAdmin, "/api/v1/admin/announcements", body("title", "Everyone", "message", "m", "status", "PUBLISHED")).expect(201);
        post(superAdmin, "/api/v1/admin/announcements", body("title", "Only JEE", "message", "m", "status", "PUBLISHED", "categoryCodes", List.of("JEE"))).expect(201);
        assertThat(texts(get(null, "/api/v1/content/announcements?category=COLLEGE").body(), "title")).contains("Everyone").doesNotContain("Only JEE");
        assertThat(texts(get(null, "/api/v1/content/announcements?category=JEE").body(), "title")).contains("Everyone", "Only JEE");
    }

    @Test
    void comparisonIsTailoredToTheCategory() {
        assertThat(texts(get(null, "/api/v1/categories").body(), "code")).contains("COLLEGE", "CLASS_11_12", "JEE", "GOVT_EXAM");
        JsonNode college = get(null, "/api/v1/plans/compare?category=COLLEGE").expect(200).body();
        JsonNode jee = get(null, "/api/v1/plans/compare?category=JEE").expect(200).body();
        assertThat(texts(college.path("plans"), "code")).containsExactly("STARTER", "GROWTH", "ELITE");
        assertThat(texts(college.path("rows"), "featureKey")).contains("RESUME_REVIEW");
        assertThat(texts(jee.path("rows"), "featureKey")).doesNotContain("RESUME_REVIEW").contains("INDUSTRY_PROJECTS");
        JsonNode projects = row(college, "INDUSTRY_PROJECTS");
        assertThat(projects.at("/values/STARTER/included").asBoolean()).isFalse();
        assertThat(projects.at("/values/GROWTH/display").asText()).isEqualTo("2 projects");
        assertThat(row(jee, "INDUSTRY_PROJECTS").path("name").asText()).isEqualTo("Guided problem-solving assignments");
        get(null, "/api/v1/plans/compare?category=NOPE").error(400, "UNKNOWN_CATEGORY");
        get(null, "/api/v1/plans/GROWTH/features?category=JEE").expect(200);
        get(null, "/api/v1/plans/NOPE").error(404, "PLAN_NOT_FOUND");
    }

    private static JsonNode row(JsonNode comparison, String key) {
        for (JsonNode row : comparison.path("rows")) {
            if (row.path("featureKey").asText().equals(key)) {
                return row;
            }
        }
        throw new AssertionError("No row " + key);
    }

    @Test
    void profileIsCreatedFromTheTokenAndValidated() {
        User user = student();
        assertThat(get(user, "/api/v1/students/me").expect(200).text("/email")).isEqualTo(user.email());
        Map<String, Object> profile = body("name", "Asha", "categoryCode", "JEE", "trackCode", "JEE_MAIN", "targetYear", 2027,
                "email", "attacker@example.com", "userId", "someone-else");
        Response updated = put(user, "/api/v1/students/me", profile).expect(200);
        assertThat(updated.text("/email")).isEqualTo(user.email());
        assertThat(updated.text("/userId")).isEqualTo(user.id());
        put(user, "/api/v1/students/me", body("name", "Asha", "categoryCode", "JEE", "trackCode", "SSC")).error(400, "UNKNOWN_TRACK");
        Response invalid = put(user, "/api/v1/students/me", body("name", "", "categoryCode", "JEE",
                "links", body("github", "javascript:alert(1)"))).error(400, "VALIDATION_FAILED");
        assertThat(invalid.body().path("fieldErrors").has("name")).isTrue();
        assertThat(invalid.body().path("fieldErrors").has("links.github")).isTrue();
    }

    @Test
    void newCategoryNeedsNoCodeChange() {
        post(admin, "/api/v1/admin/categories", body("code", "NEET", "name", "NEET Aspirants")).expect(201);
        put(student(), "/api/v1/students/me", body("name", "Ravi", "categoryCode", "NEET")).expect(200);
    }
}
