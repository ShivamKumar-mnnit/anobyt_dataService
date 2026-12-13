package in.anobyt.dataservice.government.source;

import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentResult;
import in.anobyt.dataservice.government.OfficialUrls;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Reads small pages with the structure of the real websites. */
public class SourceAdaptersTest {

    private final SourceClient client = client();
    private final ObjectMapper json = new ObjectMapper();

    private static SourceClient client() {
        SourceClient client = mock(SourceClient.class);
        stub(client);
        return client;
    }

    public static void stub(SourceClient client) {
        when(client.get(anyString())).thenAnswer(call -> {
            String url = call.getArgument(0);
            if (url.contains("ssc.gov.in")) {
                return url.endsWith("page=1")
                        ? page(url.contains("=results") ? "ssc-results.json" : "ssc-notice-boards.json")
                        : "{\"data\":[]}";
            }
            return page(url.contains("sbi.") ? "sbi.html" : url.contains("ibps.") ? "ibps.html"
                    : url.contains("bpsc.") ? "bpsc.html" : url.contains("isro.") ? "isro.html" : "sarkariresult.json");
        });
    }

    public static void stubSbiWithoutDates(SourceClient client) {
        when(client.get(contains("sbi."))).thenAnswer(call ->
                page("sbi.html").replaceAll("\\?t=\\d+", "").replaceAll("\\d{1,2}[.-]12[.-]2026", ""));
    }

    private static String page(String name) throws IOException {
        return Files.readString(Path.of("src/test/resources/government", name));
    }

    @Test
    void sscKeepsExaminationNoticesOnly() {
        var records = new SscAdapter(client, json).fetch();

        assertThat(records.jobs()).singleElement().satisfies(job -> {
            assertThat(job.getExaminationName()).isEqualTo("Combined Higher Secondary (10+2) Level Examination, 2026");
            assertThat(job.getPublishedAt()).isEqualTo("2026-09-07T15:59:02.300Z");
            assertThat(job.getOfficialNotificationUrl()).isEqualTo(
                    "https://ssc.gov.in/api/attachment/uploads/masterData/NoticeBoards/Notice%20of%20adv.pdf");
        });
        assertThat(records.results()).singleElement().satisfies(result -> {
            assertThat(result.getExaminationStage()).isEqualTo("Final result");
            assertThat(result.getOfficialResultUrl()).endsWith("/Results/ROLL.pdf");
        });
    }

    @Test
    void sbiReadsDatesAndLinksOfEachAdvertisement() {
        var records = new SbiAdapter(client).fetch();

        GovernmentJob job = records.jobs().get(0);
        assertThat(records.jobs()).hasSize(1);
        assertThat(job.getTitle()).isEqualTo("ENGAGEMENT OF SPECIALIST CADRE OFFICER (CRPD/SCO/2026-27/33)");
        assertThat(job.getApplicationStartDate()).isEqualTo(LocalDate.of(2026, 12, 10));
        assertThat(job.getApplicationLastDate()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(job.getPublishedAt()).isEqualTo(Instant.ofEpochMilli(1796896090090L));
        assertThat(job.getOfficialNotificationUrl()).contains("/EN.pdf/");
        assertThat(job.getApplicationUrl()).isEqualTo("https://recruitment.sbi.bank.in/crpd-sco-2026-27-33/apply");
        assertThat(records.results()).extracting(GovernmentResult::getExaminationStage).containsExactly("Final result");
    }

    @Test
    void ibpsSkipsPromotionsAndOtherSources() {
        var records = new IbpsAdapter(client).fetch();

        assertThat(records.jobs()).singleElement().satisfies(job -> {
            assertThat(job.getTitle()).isEqualTo("RBI Recruitment for the Post of Officers");
            assertThat(job.getOrganization()).isEqualTo("RBI");
            assertThat(job.getApplicationStartDate()).isEqualTo(LocalDate.of(2026, 12, 4));
            assertThat(job.getPublishedAt()).as("not given by the source").isNull();
        });
        assertThat(records.results()).singleElement().satisfies(result -> {
            assertThat(result.getPublishedAt()).isEqualTo("2026-12-07T18:30:00Z");
            assertThat(result.getOfficialResultUrl()).startsWith("https://");
        });
    }

    @Test
    void bpscAndIsroSplitJobsFromResults() {
        var bpsc = new BpscAdapter(client).fetch();
        assertThat(bpsc.jobs()).extracting(GovernmentJob::getPublishedAt)
                .containsExactly(Instant.parse("2026-11-30T18:30:00Z"));
        assertThat(bpsc.results()).extracting(GovernmentResult::getPublishedAt)
                .containsExactly(Instant.parse("2026-11-22T18:30:00Z"));

        var isro = new IsroAdapter(client).fetch();
        assertThat(isro.jobs()).singleElement().satisfies(job ->
                assertThat(job.getTitle()).endsWith("Recruitment to the post of Scientist 'SC'"));
        assertThat(isro.results()).singleElement().satisfies(result ->
                assertThat(result.getPublishedAt()).as("only the advertisement is dated").isNull());
    }

    @Test
    void sarkariResultSkipsAdmitCardsAndIsOffByDefault() {
        var adapter = new SarkariResultAdapter(client, json);
        var records = adapter.fetch();

        assertThat(adapter.enabledByDefault()).isFalse();
        assertThat(records.jobs()).extracting(GovernmentJob::getNumberOfVacancies).containsExactly(80);
        assertThat(records.results()).extracting(GovernmentResult::getExaminationStage).containsExactly("Mains");
    }

    @Test
    void onlyOfficialHttpsLinksAreTrusted() {
        assertThat(OfficialUrls.clean("http://ibpsreg.ibps.in/a b")).isEqualTo("https://ibpsreg.ibps.in/a%20b");
        assertThat(OfficialUrls.clean("https://ssc.gov.in.evil.com/")).isNull();
        assertThat(OfficialUrls.clean("https://evilgov.in/")).isNull();
        assertThat(OfficialUrls.clean("https://ssc.gov.in@evil.com/")).isNull();
        assertThat(OfficialUrls.clean("javascript:alert(1)")).isNull();
    }
}
