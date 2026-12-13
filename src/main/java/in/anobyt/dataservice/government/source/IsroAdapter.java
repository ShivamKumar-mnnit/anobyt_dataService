package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Indian Space Research Organisation: the notice table of the careers page. */
@Component
@RequiredArgsConstructor
public class IsroAdapter implements GovernmentSourceAdapter {

    private static final String PAGE = "https://www.isro.gov.in/Careers.html";
    private static final Pattern JOB = Texts.words("inviting .*applications?|recruitment to the posts?");
    private static final Pattern NOT_A_JOB = Texts.words(
            "corrigendum|admit card|extension|extended|revised to|answer key|response sheet|interview|skill test");
    private static final Pattern RESULT =
            Texts.words("results? of the interview|selection panel|short-?listed for|screened[- ]in");
    private static final Pattern ADVERTISEMENT_DATE = Texts.words("dated?\\s*:?\\s*([\\d./-]{8,10})");

    private final SourceClient client;

    @Override
    public String id() {
        return "isro";
    }

    @Override
    public String name() {
        return "ISRO";
    }

    @Override
    public String homepage() {
        return PAGE;
    }

    @Override
    public Records fetch() {
        List<GovernmentJob> jobs = new ArrayList<>();
        List<GovernmentResult> results = new ArrayList<>();
        for (Element a : Texts.html(client.get(PAGE), PAGE).select("td.news a[href]")) {
            String title = Texts.clean(a.text()).replaceFirst("(?i)\\s*read more$", "");
            String url = Texts.link(a);
            if (url == null || title.isEmpty()) {
                continue;
            }
            String dated = Texts.firstGroup(ADVERTISEMENT_DATE, title);
            LocalDate advertisement = dated == null ? null : Texts.date(dated);
            if (RESULT.matcher(title).find()) {
                // The date in the text is the date of the advertisement, so the result date stays unknown.
                GovernmentResult result = fill(new GovernmentResult(), url, title, advertisement);
                result.setExaminationStage(Texts.stage(title));
                result.setOfficialResultUrl(url);
                results.add(result);
            } else if (JOB.matcher(title).find() && !NOT_A_JOB.matcher(title).find()) {
                GovernmentJob job = fill(new GovernmentJob(), url, title, advertisement);
                job.setPublishedAt(Texts.startOfDay(advertisement));
                job.setOfficialNotificationUrl(url);
                job.setApplicationUrl(url);
                jobs.add(job);
            }
        }
        return new Records(jobs, results);
    }

    /** Several notices share one page, so the title is part of the key. */
    private static <T extends GovernmentRecord> T fill(T target, String url, String title, LocalDate advertisement) {
        target.setSourceKey(url + "|" + title);
        target.setTitle(Texts.limit(title));
        target.setOrganization("Indian Space Research Organisation (ISRO)");
        target.setExamCategory("Other");
        target.setSortDate(Texts.startOfDay(advertisement));
        return target;
    }
}
