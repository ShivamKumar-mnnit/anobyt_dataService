package in.anobyt.dataservice.government.source;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import in.anobyt.dataservice.government.OfficialUrls;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Staff Selection Commission: the JSON notice and result lists that its own website shows. */
@Component
@RequiredArgsConstructor
public class SscAdapter implements GovernmentSourceAdapter {

    private static final String HOME = "https://ssc.gov.in/";
    private static final String LIST = HOME + "api/general-website/portal/records?limit=10&key=createdAt&order=DESC"
            + "&isAttachment=true&language=english&attributes=id,headline,examId,contentType,redirectUrl,startDate,"
            + "endDate,language,createdAt&contentType=%s&page=%d";
    // Only a few of the notices announce an examination; the rest are answer keys, admit cards and the like.
    private static final int NOTICE_PAGES = 12;
    private static final int RESULT_PAGES = 4;
    private static final Pattern JOB = Texts.words("^notice of .*examination|recruitment of|^engagement of");
    private static final Pattern NOT_A_JOB =
            Texts.words("corrigendum|addendum|cancellation|departmental|answer key|result|admission certificate");
    private static final Pattern INTERNAL = Texts.words("annual departmental");
    private static final Pattern EXAMINATION = Texts.words("^(?:notice of )?(.*?examination,? ?(?:20\\d{2})?)");

    private final SourceClient client;
    private final ObjectMapper json;

    @Override
    public String id() {
        return "ssc";
    }

    @Override
    public String name() {
        return "Staff Selection Commission";
    }

    @Override
    public String homepage() {
        return HOME;
    }

    @Override
    public Records fetch() {
        List<GovernmentJob> jobs = new ArrayList<>();
        for (JsonNode row : rows("notice-boards", NOTICE_PAGES)) {
            String title = Texts.clean(row.path("headline").asText());
            if (JOB.matcher(title).find() && !NOT_A_JOB.matcher(title).find()) {
                GovernmentJob job = fill(new GovernmentJob(), row, title);
                job.setOfficialNotificationUrl(attachment(row));
                job.setApplicationUrl(HOME);
                jobs.add(job);
            }
        }
        List<GovernmentResult> results = new ArrayList<>();
        for (JsonNode row : rows("results", RESULT_PAGES)) {
            String title = Texts.clean(row.path("headline").asText());
            if (!title.isEmpty() && !INTERNAL.matcher(title).find()) {
                GovernmentResult result = fill(new GovernmentResult(), row, title);
                result.setExaminationStage(Texts.stage(title));
                result.setOfficialResultUrl(attachment(row));
                results.add(result);
            }
        }
        return new Records(jobs, results);
    }

    private static <T extends GovernmentRecord> T fill(T target, JsonNode row, String title) {
        target.setSourceKey(row.path("id").asText());
        target.setTitle(Texts.limit(title));
        target.setOrganization("Staff Selection Commission (SSC)");
        target.setExamCategory("SSC");
        target.setExaminationName(Texts.firstGroup(EXAMINATION, title));
        target.setPublishedAt(Instant.parse(row.path("createdAt").asText()));
        return target;
    }

    /** Pages can overlap, so rows are collected by id. */
    private Iterable<JsonNode> rows(String type, int pages) {
        Map<String, JsonNode> rows = new LinkedHashMap<>();
        for (int page = 1; page <= pages; page++) {
            JsonNode data;
            try {
                data = json.readTree(client.get(LIST.formatted(type, page))).path("data");
            } catch (JsonProcessingException e) {
                throw new SourceException("ssc.gov.in did not answer with JSON");
            }
            if (data.isEmpty()) {
                break;
            }
            data.forEach(row -> rows.put(row.path("id").asText(), row));
        }
        return rows.values();
    }

    /** The last attachment is the list itself; the first one is often only a covering note. */
    private static String attachment(JsonNode row) {
        JsonNode files = row.path("attachments");
        String path = files.path(files.size() - 1).path("path").asText("").replace('\\', '/');
        if (path.isEmpty()) {
            return null;
        }
        return OfficialUrls.clean(HOME + "api/attachment/" + Arrays.stream(path.split("/"))
                .map(p -> URLEncoder.encode(p, StandardCharsets.UTF_8).replace("+", "%20"))
                .collect(Collectors.joining("/")));
    }
}
