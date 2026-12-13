package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Bihar Public Service Commission: the "what's new" page. */
@Component
@RequiredArgsConstructor
public class BpscAdapter implements GovernmentSourceAdapter {

    private static final String PAGE = "https://bpsc.bihar.gov.in/whats-new/";
    private static final Pattern RESULT = Texts.words("^(final |written |mains? |preliminary )*results?\\b");
    private static final Pattern JOB =
            Texts.words("^advertisement|applications? (are |is )?invited|inviting .*applications?|^recruitment");
    /** Upload date in the file name: ..._BPSC-20261123-il0j5w.pdf */
    private static final Pattern UPLOADED = Pattern.compile("BPSC-(20\\d{6})\\b");

    private final SourceClient client;

    @Override
    public String id() {
        return "bpsc";
    }

    @Override
    public String name() {
        return "Bihar Public Service Commission";
    }

    @Override
    public String homepage() {
        return PAGE;
    }

    @Override
    public Records fetch() {
        List<GovernmentJob> jobs = new ArrayList<>();
        List<GovernmentResult> results = new ArrayList<>();
        for (Element a : Texts.html(client.get(PAGE), PAGE).select("li > a[href*=/uploads/]")) {
            String title = Texts.clean(a.text());
            String url = Texts.link(a);
            if (url == null) {
                continue;
            }
            if (RESULT.matcher(title).find()) {
                GovernmentResult result = fill(new GovernmentResult(), url, title);
                result.setExaminationStage(Texts.stage(title));
                result.setOfficialResultUrl(url);
                results.add(result);
            } else if (JOB.matcher(title).find()) {
                GovernmentJob job = fill(new GovernmentJob(), url, title);
                job.setOfficialNotificationUrl(url);
                job.setApplicationUrl("https://bpsc.bihar.gov.in/");
                jobs.add(job);
            }
        }
        return new Records(jobs, results);
    }

    private static <T extends GovernmentRecord> T fill(T target, String url, String title) {
        target.setSourceKey(url);
        target.setTitle(Texts.limit(title));
        target.setOrganization("Bihar Public Service Commission (BPSC)");
        target.setExamCategory("State");
        target.setState("Bihar");
        target.setPublishedAt(uploaded(url));
        return target;
    }

    private static Instant uploaded(String url) {
        String day = Texts.firstGroup(UPLOADED, url);
        try {
            return day == null ? null : Texts.startOfDay(LocalDate.parse(day, DateTimeFormatter.BASIC_ISO_DATE));
        } catch (DateTimeException e) {
            return null;
        }
    }
}
