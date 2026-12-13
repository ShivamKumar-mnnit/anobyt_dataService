package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import org.dhatim.fastexcel.Workbook;
import org.dhatim.fastexcel.Worksheet;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BatchMembersTest extends ApiTest {

    private static final String ADMIN = "/api/v1/admin/batches/";

    private String batch(int capacity) {
        return post(admin, "/api/v1/admin/batches", body("name", "Private group", "categoryCode", "JEE", "startDate", LocalDate.now(),
                "capacity", capacity, "status", "CLOSED")).expect(201).text("/id");
    }

    private int count(String id) {
        return get(admin, ADMIN + id).body().path("memberCount").asInt();
    }

    private static User newcomer() {
        return new User("New " + UUID.randomUUID(), "USER");
    }

    @Test
    void joinLink() {
        String id = batch(2);
        User user = student();
        post(user, ADMIN + id + "/join-link", null).error(403, "FORBIDDEN");
        String old = post(admin, ADMIN + id + "/join-link", null).expect(200).text("/joinCode");
        Response link = post(admin, ADMIN + id + "/join-link", null).expect(200);
        String code = link.text("/joinCode");
        assertThat(link.text("/path")).isEqualTo("/join-batch/" + code);
        get(user, "/api/v1/batches/join/" + old).error(404, "JOIN_LINK_INVALID");
        get(null, "/api/v1/batches/join/" + code).expect(401);
        Response preview = get(user, "/api/v1/batches/join/" + code).expect(200);
        assertThat(preview.text("/name")).isEqualTo("Private group");
        assertThat(preview.body().has("joinCode")).isFalse();

        // editing the batch keeps the link
        put(admin, ADMIN + id, get(admin, ADMIN + id).body()).expect(200);
        assertThat(inParallel(5, () -> post(user, "/api/v1/batches/join/" + code, null))).containsOnlyOnce(200);
        assertThat(count(id)).isEqualTo(1);
        post(student(), "/api/v1/batches/join/" + code, null).expect(200);
        post(student(), "/api/v1/batches/join/" + code, null).error(409, "BATCH_NOT_OPEN");
        delete(admin, ADMIN + id + "/join-link").expect(204);
        post(student(), "/api/v1/batches/join/" + code, null).error(404, "JOIN_LINK_INVALID");
    }

    @Test
    void emailsAddOnlyPeopleOnThePlatform() {
        String id = batch(10);
        User user = student();
        get(user, "/api/v1/students/me").expect(200);
        JsonNode result = post(admin, ADMIN + id + "/members/emails",
                body("emails", List.of(" " + user.email().toUpperCase(), user.email(), "nobody@example.com", "broken"))).expect(200).body();
        assertThat(result.path("added")).hasSize(1);
        assertThat(result.at("/notOnPlatform/0").asText()).isEqualTo("nobody@example.com");
        assertThat(result.at("/invalid/0").asText()).isEqualTo("broken");
        assertThat(count(id)).isEqualTo(1);
        assertThat(get(user, "/api/v1/batches/my-batches").body()).hasSize(1);
        post(user, ADMIN + id + "/members/emails", body("emails", List.of("a@example.com"))).error(403, "FORBIDDEN");
        post(admin, ADMIN + id + "/members/emails", body("emails", List.of())).error(400, "VALIDATION_FAILED");
    }

    @Test
    void excelAlsoAddsPeopleWhoAreNotOnThePlatformYet() throws IOException {
        String id = batch(3);
        User known = student();
        get(known, "/api/v1/students/me").expect(200);
        User later = newcomer();
        byte[] file = excel("Name", "Email ID", "A", known.email(), "B", later.email().toUpperCase(), "C", "wrong@example.com", "D", "full@example.com", "E", "no-address");

        JsonNode result = upload(id, "list.xlsx", file);
        assertThat(result.at("/added/0").asText()).isEqualTo(known.email());
        assertThat(result.path("invited")).hasSize(2);
        assertThat(result.at("/noSeat/0").asText()).isEqualTo("full@example.com");
        assertThat(result.at("/invalid/0").asText()).isEqualTo("no-address");
        assertThat(upload(id, "list.xlsx", file).path("alreadyInBatch")).hasSize(3);
        assertThat(count(id)).isEqualTo(3);

        JsonNode invites = get(admin, ADMIN + id + "/invites").expect(200).body();
        assertThat(invites).hasSize(2);
        for (JsonNode invite : invites) {
            if (invite.path("email").asText().startsWith("wrong")) {
                delete(admin, ADMIN + id + "/invites/" + invite.path("id").asText()).expect(204);
            }
        }
        String problem = post(admin, "/api/v1/admin/problems", body("title", "Sum", "statement", "Add", "difficulty", "EASY", "batchId", id,
                "testCases", List.of(body("input", "1", "expectedOutput", "1")))).expect(201).text("/id");

        // the first requests after signing up, several at once
        assertThat(inParallel(5, () -> get(later, "/api/v1/problems/" + problem))).containsOnly(200);
        assertThat(get(later, "/api/v1/batches/my-batches").body()).hasSize(1);
        assertThat(get(admin, ADMIN + id + "/invites").body()).isEmpty();
        assertThat(get(admin, ADMIN + id + "/members").body()).hasSize(2);
        assertThat(count(id)).isEqualTo(2);
        get(newcomer(), "/api/v1/problems/" + problem).error(404, "PROBLEM_NOT_FOUND");
    }

    @Test
    void csvIsReadAndOtherFilesAreRefused() {
        String id = batch(5);
        assertThat(upload(id, "list.csv", "\uFEFFx@example.com;Some name\r\n\"y@example.com\";Other\r\n".getBytes(StandardCharsets.UTF_8)).path("invited")).hasSize(2);
        assertThat(upload(id, "old.xls", new byte[]{(byte) 0xD0, (byte) 0xCF, 0x11, 0, 0}).path("error").asText()).isEqualTo("UNSUPPORTED_FILE_TYPE");
        assertThat(upload(id, "bad.xlsx", "PK broken".getBytes()).path("error").asText()).isEqualTo("UPLOAD_FAILED");
        assertThat(upload(id, "empty.csv", "nothing here".getBytes()).path("error").asText()).isEqualTo("NO_EMAILS");
    }

    private static byte[] excel(String... pairs) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Workbook workbook = new Workbook(out, "test", "1.0")) {
            Worksheet sheet = workbook.newWorksheet("Students");
            for (int i = 0; i < pairs.length; i++) {
                sheet.value(i / 2, i % 2, pairs[i]);
            }
        }
        return out.toByteArray();
    }

    private JsonNode upload(String batchId, String name, byte[] content) {
        LinkedMultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return name;
            }
        });
        return RestClient.create("http://localhost:" + port).post().uri(ADMIN + batchId + "/members/import")
                .headers(h -> h.setBearerAuth(admin.token())).contentType(MediaType.MULTIPART_FORM_DATA).body(form)
                .exchange((request, response) -> json.readTree(response.getBody()));
    }
}
