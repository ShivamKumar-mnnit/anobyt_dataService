package in.anobyt.dataservice.government.source;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import lombok.RequiredArgsConstructor;
import org.jsoup.parser.Parser;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * sarkariresult.com, through the public JSON list of its posts (title, link and date). Off by default: its firewall
 * refuses requests from the production server. Switch it on with PUT /api/v1/admin/government/sources/sarkariresult
 * once the owner has allowed the server.
 */
@Component
@RequiredArgsConstructor
public class SarkariResultAdapter implements GovernmentSourceAdapter {

    private static final String HOME = "https://www.sarkariresult.com/";
    private static final String POSTS = HOME + "wp-json/wp/v2/posts?per_page=100&_fields=id,date_gmt,link,title";
    private static final Pattern JOB = Texts.words("online form|\\bonline for\\b|offline form|recruitment");
    private static final Pattern RESULT = Texts.words("\\bresult|score ?card|\\bmarks\\b|merit list|cut ?off");
    private static final Pattern VACANCIES = Texts.words("for (\\d{1,6}) posts?");

    private final SourceClient client;
    private final ObjectMapper json;

    @Override
    public String id() {
        return "sarkariresult";
    }

    @Override
    public String name() {
        return "sarkariresult.com";
    }

    @Override
    public String homepage() {
        return HOME;
    }

    @Override
    public boolean enabledByDefault() {
        return false;
    }

    @Override
    public Records fetch() {
        JsonNode posts;
        try {
            posts = json.readTree(client.get(POSTS));
        } catch (JsonProcessingException e) {
            throw new SourceException("www.sarkariresult.com did not answer with JSON");
        }
        List<GovernmentJob> jobs = new ArrayList<>();
        List<GovernmentResult> results = new ArrayList<>();
        for (JsonNode post : posts) {
            String title = Texts.clean(Parser.unescapeEntities(post.at("/title/rendered").asText(), false));
            if (RESULT.matcher(title).find()) {
                GovernmentResult result = fill(new GovernmentResult(), post, title);
                result.setExaminationStage(Texts.stage(title));
                results.add(result);
            } else if (JOB.matcher(title).find()) {
                GovernmentJob job = fill(new GovernmentJob(), post, title);
                String vacancies = Texts.firstGroup(VACANCIES, title);
                job.setNumberOfVacancies(vacancies == null ? null : Integer.valueOf(vacancies));
                jobs.add(job);
            }
        }
        return new Records(jobs, results);
    }

    private static <T extends GovernmentRecord> T fill(T target, JsonNode post, String title) {
        target.setSourceKey(post.path("id").asText());
        target.setTitle(Texts.limit(title));
        target.setSourceUrl(post.path("link").asText());
        target.setPublishedAt(LocalDateTime.parse(post.path("date_gmt").asText()).toInstant(ZoneOffset.UTC));
        return target;
    }
}
