package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Institute of Banking Personnel Selection: open registrations and the recent updates of the home page. */
@Component
@RequiredArgsConstructor
public class IbpsAdapter implements GovernmentSourceAdapter {

    private static final String HOME = "https://www.ibps.in/";
    private static final Pattern REGISTRATION = Texts.words("^(.*?)\\s*registration from\\s+(\\S+)");
    /** Promotions are for employees only, and SBI is read from its own website. */
    private static final Pattern SKIPPED = Texts.words("promotion|^sbi\\b");
    private static final Pattern RECRUITER = Texts.words("^(.*?)\\s+(?:lateral )?recruitment\\b");
    private static final Pattern RESULT = Texts.words("\\bresult|score ?card|provisional allotment");

    private final SourceClient client;

    @Override
    public String id() {
        return "ibps";
    }

    @Override
    public String name() {
        return "IBPS";
    }

    @Override
    public String homepage() {
        return HOME;
    }

    @Override
    public Records fetch() {
        Document page = Texts.html(client.get(HOME), HOME);
        List<GovernmentJob> jobs = new ArrayList<>();
        for (Element a : page.select("a[href*=ibpsreg.ibps.in]")) {
            Matcher text = REGISTRATION.matcher(Texts.clean(a.text()));
            String url = Texts.link(a);
            if (url == null || !text.find() || SKIPPED.matcher(text.group(1)).find()) {
                continue;
            }
            LocalDate start = Texts.date(text.group(2));
            GovernmentJob job = fill(new GovernmentJob(), url, text.group(1));
            String recruiter = Texts.firstGroup(RECRUITER, text.group(1));
            job.setOrganization(recruiter == null ? "IBPS" : recruiter);
            job.setApplicationStartDate(start);
            job.setSortDate(Texts.startOfDay(start));
            job.setApplicationUrl(url);
            if (jobs.stream().noneMatch(j -> j.getSourceKey().equals(url))) {
                jobs.add(job);
            }
        }

        List<GovernmentResult> results = new ArrayList<>();
        for (Element card : page.select(".custom-card")) {
            Element text = card.selectFirst(".sub-heading");
            String url = Texts.link(card.selectFirst("a[href]"));
            if (text == null || url == null || !RESULT.matcher(text.text()).find()) {
                continue;
            }
            String title = Texts.clean(text.text());
            GovernmentResult result = fill(new GovernmentResult(), url, title);
            result.setOrganization("IBPS");
            result.setExaminationName(Texts.clean(card.select(".heading-details").text()));
            result.setExaminationStage(Texts.stage(title));
            result.setOfficialResultUrl(url);
            result.setPublishedAt(Texts.startOfDay(Texts.date(card.select(".crpdate").text())));
            results.add(result);
        }
        return new Records(jobs, results);
    }

    private static <T extends GovernmentRecord> T fill(T target, String key, String title) {
        target.setSourceKey(key);
        target.setTitle(Texts.limit(title));
        target.setExamCategory("Banking");
        return target;
    }
}
