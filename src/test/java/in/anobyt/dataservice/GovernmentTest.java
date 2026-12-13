package in.anobyt.dataservice;

import com.fasterxml.jackson.databind.JsonNode;
import in.anobyt.dataservice.government.GovernmentImport;
import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecordChange;
import in.anobyt.dataservice.government.GovernmentResult;
import in.anobyt.dataservice.government.GovernmentSource;
import in.anobyt.dataservice.government.source.SourceAdaptersTest;
import in.anobyt.dataservice.government.source.SourceClient;
import in.anobyt.dataservice.government.source.SourceException;
import in.anobyt.dataservice.jobs.ScheduledJobs;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;

class GovernmentTest extends ApiTest {

    private static final String KEY = "test-import-key";
    private static final String IMPORT = "/api/v1/government/import";
    private static final String ADMIN = "/api/v1/admin/government";

    @MockitoBean
    SourceClient client;

    @DynamicPropertySource
    static void importKey(DynamicPropertyRegistry registry) {
        registry.add("app.government.import-key", () -> KEY);
    }

    @BeforeEach
    void emptyCollections() {
        for (Class<?> type : List.of(GovernmentJob.class, GovernmentResult.class, GovernmentSource.class,
                GovernmentImport.class, GovernmentRecordChange.class)) {
            mongo.remove(new Query(), type);
        }
        SourceAdaptersTest.stub(client);
    }

    private Response runImport() {
        return raw("POST", IMPORT, "", Map.of("X-Import-Key", KEY)).expect(200);
    }

    @Test
    void importFillsThePublicLists() {
        Response run = runImport();

        assertThat(run.text("/status")).isEqualTo("SUCCESS");
        assertThat(run.text("/trigger")).isEqualTo("IMPORT_KEY");
        assertThat(run.body().path("sources")).hasSize(5);
        assertThat(get(null, "/api/v1/government/jobs").expect(200).body().path("totalItems").asInt()).isEqualTo(5);
        assertThat(get(null, "/api/v1/government/results").expect(200).body().path("totalItems").asInt()).isEqualTo(5);
        JsonNode sbi = get(null, "/api/v1/government/jobs?organization=state%20bank").expect(200).body().at("/items/0");
        assertThat(sbi.path("kind").asText()).isEqualTo("jobs");
        assertThat(sbi.path("applicationLastDate").asText()).isEqualTo("2026-12-31");
        assertThat(sbi.path("officialLinkAvailable").asBoolean()).isTrue();
        assertThat(sbi.has("applicationUrl")).as("needs a signed-in user").isFalse();
    }

    @Test
    void recordsWithoutAnyDateComeLast() {
        runImport();
        mongo.updateFirst(Query.query(Criteria.where("sourceId").is("sbi")),
                new Update().unset("publishedAt"), GovernmentResult.class);
        SourceAdaptersTest.stubSbiWithoutDates(client);

        runImport();

        JsonNode items = get(null, "/api/v1/government/results").expect(200).body().path("items");
        assertThat(items.get(items.size() - 1).path("organization").asText()).startsWith("State Bank");
    }

    @Test
    void repeatedImportsUpdateInsteadOfDuplicating() {
        runImport();
        assertThat(runImport().body().path("added").asInt()).isZero();

        mongo.updateFirst(Query.query(Criteria.where("sourceId").is("sbi")),
                Update.update("applicationLastDate", LocalDate.of(2026, 12, 20)), GovernmentJob.class);
        assertThat(runImport().body().path("updated").asInt()).isEqualTo(1);

        assertThat(mongo.count(new Query(), GovernmentJob.class)).isEqualTo(5);
        GovernmentRecordChange change = mongo.findAll(GovernmentRecordChange.class).get(0);
        assertThat(change.changes()).containsOnlyKeys("applicationLastDate");
    }

    @Test
    void aFailingSourceKeepsItsRecordsAndDoesNotStopTheOthers() {
        runImport();
        doThrow(new SourceException("ssc.gov.in answered with HTTP 403")).when(client).get(contains("ssc.gov.in"));

        Response run = runImport();

        assertThat(run.text("/status")).isEqualTo("PARTIAL");
        assertThat(mongo.count(new Query(), GovernmentJob.class)).isEqualTo(5);
        JsonNode ssc = get(admin, ADMIN + "/sources").expect(200).body().get(0);
        for (JsonNode source : get(admin, ADMIN + "/sources").body()) {
            if (source.path("id").asText().equals("ssc")) {
                ssc = source;
            }
        }
        assertThat(ssc.path("lastError").asText()).contains("403");
        assertThat(ssc.hasNonNull("lastSuccessAt")).isTrue();
    }

    @Test
    void onlyTheKeyOrASuperAdminStartsAnImport() {
        raw("POST", IMPORT, "", Map.of()).error(401, "INVALID_IMPORT_KEY");
        raw("POST", IMPORT, "", Map.of("X-Import-Key", "wrong")).error(401, "INVALID_IMPORT_KEY");
        post(null, ADMIN + "/import", null).expect(401);
        post(student(), ADMIN + "/import", null).expect(403);
        post(admin, ADMIN + "/import", null).expect(403);
        put(admin, ADMIN + "/sources/ssc", body("enabled", false)).expect(403);

        assertThat(post(superAdmin, ADMIN + "/import", null).expect(200).text("/trigger")).isEqualTo("ADMIN");
        assertThat(get(admin, ADMIN + "/imports").expect(200).body().path("totalItems").asInt()).isEqualTo(1);
    }

    @Test
    void importsDoNotOverlap() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        doAnswer(call -> {
            started.countDown();
            finish.await(20, TimeUnit.SECONDS);
            throw new SourceException("slow");
        }).when(client).get(contains("ssc.gov.in"));
        CompletableFuture<Response> first = CompletableFuture.supplyAsync(this::runImport);
        assertThat(started.await(20, TimeUnit.SECONDS)).isTrue();

        raw("POST", IMPORT, "", Map.of("X-Import-Key", KEY)).error(409, "IMPORT_RUNNING");

        finish.countDown();
        first.get(20, TimeUnit.SECONDS).expect(200);
    }

    @Test
    void sourcesCanBeSwitched() {
        put(superAdmin, ADMIN + "/sources/ssc", body("enabled", false)).expect(200);
        put(superAdmin, ADMIN + "/sources/sarkariresult", body("enabled", true)).expect(200);

        runImport();

        assertThat(mongo.count(Query.query(Criteria.where("sourceId").is("ssc")), GovernmentJob.class)).isZero();
        assertThat(mongo.count(Query.query(Criteria.where("sourceId").is("sarkariresult")), GovernmentJob.class))
                .isEqualTo(1);
        put(superAdmin, ADMIN + "/sources/nope", body("enabled", true)).error(404, "NOT_FOUND");
    }

    @Test
    void latestUpdatesHoldTheLast72Hours() {
        Instant now = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        record("New job", now.minus(71, ChronoUnit.HOURS), null);
        record("Old job", now.minus(73, ChronoUnit.HOURS), null);
        record("Undated job", null, null);

        JsonNode latest = get(null, "/api/v1/government/latest-updates").expect(200).body();

        assertThat(latest).hasSize(1);
        assertThat(latest.at("/0/title").asText()).isEqualTo("New job");
        assertThat(get(null, "/api/v1/government/jobs/latest").expect(200).body()).hasSize(1);
        assertThat(get(null, "/api/v1/government/results/latest").expect(200).body()).isEmpty();
        assertThat(get(null, "/api/v1/government/jobs").body().path("totalItems").asInt()).isEqualTo(3);
    }

    private String record(String title, Instant publishedAt, LocalDate lastDate) {
        return post(admin, ADMIN + "/jobs", body("title", title, "publishedAt", publishedAt,
                "applicationLastDate", lastDate, "applicationUrl", "https://upsc.gov.in/apply"))
                .expect(201).text("/id");
    }

    @Test
    void officialLinksNeedASignedInUser() {
        String id = record("Job", Instant.now(), null);
        String path = "/api/v1/government/jobs/" + id;

        get(null, path).expect(200);
        get(null, path + "/apply").error(401, "UNAUTHORIZED");
        assertThat(get(student(), path + "/apply").expect(200).text("/url")).isEqualTo("https://upsc.gov.in/apply");
        get(null, "/api/v1/government/results/x/official-link").expect(401);

        post(admin, ADMIN + "/jobs", body("title", "Bad", "applicationUrl", "https://example.com/x"))
                .error(400, "UNTRUSTED_LINK");
    }

    @Test
    void applicationStatusFilterMatchesTheShownStatus() {
        LocalDate today = LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
        record("Open", Instant.now(), today);
        record("Closed", Instant.now(), today.minusDays(1));
        record("Unknown", Instant.now(), null);

        for (String status : List.of("OPEN", "CLOSED", "UNKNOWN")) {
            JsonNode items = get(null, "/api/v1/government/jobs?applicationStatus=" + status).expect(200).body().path("items");
            assertThat(items).hasSize(1);
            assertThat(items.at("/0/applicationStatus").asText()).isEqualTo(status);
            assertThat(items.at("/0/title").asText()).isEqualToIgnoringCase(status);
        }
        get(null, "/api/v1/government/jobs?applicationStatus=NOPE").expect(400);
    }

    @Test
    void adminChangesSurviveTheNextImport() {
        runImport();
        GovernmentJob job = mongo.findOne(Query.query(Criteria.where("sourceId").is("ssc")), GovernmentJob.class);
        put(admin, ADMIN + "/jobs/" + job.getId(), body("title", "Better title", "status", "ARCHIVED")).expect(200);

        runImport();

        assertThat(mongo.findById(job.getId(), GovernmentJob.class).getTitle()).isEqualTo("Better title");
        assertThat(mongo.count(new Query(), GovernmentJob.class)).isEqualTo(5);
        get(null, "/api/v1/government/jobs/" + job.getId()).error(404, "NOT_FOUND");
    }

    @Test
    void schedulerRunsAtMidnightIndianTime() throws Exception {
        Scheduled schedule = ScheduledJobs.class.getMethod("importGovernmentJobs").getAnnotation(Scheduled.class);

        assertThat(schedule.zone()).isEqualTo("${app.zone}");
        ZonedDateTime next = CronExpression.parse(schedule.cron())
                .next(ZonedDateTime.parse("2026-12-13T23:59:00+05:30[Asia/Kolkata]"));
        assertThat(next).isEqualTo(ZonedDateTime.parse("2026-12-14T00:00:00+05:30[Asia/Kolkata]"));
    }
}
