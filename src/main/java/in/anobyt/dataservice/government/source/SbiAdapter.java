package in.anobyt.dataservice.government.source;

import in.anobyt.dataservice.government.GovernmentJob;
import in.anobyt.dataservice.government.GovernmentRecord;
import in.anobyt.dataservice.government.GovernmentResult;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** State Bank of India: the current openings page, one block per advertisement. */
@Component
@RequiredArgsConstructor
public class SbiAdapter implements GovernmentSourceAdapter {

    private static final String PAGE = "https://sbi.bank.in/web/careers/current-openings";
    private static final Pattern START = Texts.words("from\\s+(\\d{1,2}[./-]\\d{1,2}[./-]20\\d{2})");
    private static final Pattern LAST = Texts.words("last date[^\\d]*(\\d{1,2}[./-]\\d{1,2}[./-]20\\d{2})");
    private static final Pattern RESULT = Texts.words("provisionally selected|final result|select list|marks secured");
    /** Upload time that the document store of the bank adds to its links. */
    private static final Pattern UPLOADED = Pattern.compile("[?&]t=(\\d{13})\\b");

    private final SourceClient client;

    @Override
    public String id() {
        return "sbi";
    }

    @Override
    public String name() {
        return "State Bank of India";
    }

    @Override
    public String homepage() {
        return PAGE;
    }

    @Override
    public Records fetch() {
        List<GovernmentJob> jobs = new ArrayList<>();
        List<GovernmentResult> results = new ArrayList<>();
        for (Element head : Texts.html(client.get(PAGE), PAGE).select("[data-articleid]")) {
            String advertisement = Texts.clean(head.attr("data-articleid"));
            Element body = head.nextElementSibling();
            Element heading = head.selectFirst("p");
            if (advertisement.isEmpty() || body == null || heading == null) {
                continue;
            }
            String blockText = Texts.clean(head.text());
            String title = Texts.clean(heading.ownText());
            if (title.isEmpty()) {
                title = Texts.clean(heading.text());
            }

            GovernmentJob job = fill(new GovernmentJob(), advertisement, title + " (" + advertisement + ")");
            job.setExaminationName(title);
            job.setApplicationStartDate(date(START, blockText));
            job.setApplicationLastDate(date(LAST, blockText));
            job.setJobType(Texts.words("contract|fixed term").matcher(title).find() ? "Contract" : null);
            // The Hindi and English versions are separate links, uploaded on different days.
            Elements notices = body.select("li:contains(advertisement) a[href]");
            Element english = notices.select(":contains(english)").first();
            job.setOfficialNotificationUrl(Texts.link(english == null ? notices.first() : english));
            job.setPublishedAt(notices.stream().map(a -> uploaded(Texts.link(a))).filter(Objects::nonNull)
                    .min(Comparator.naturalOrder()).orElse(null));
            job.setSortDate(Texts.startOfDay(job.getApplicationStartDate()));
            job.setApplicationUrl(Texts.link(body.select("a[href]:contains(apply)").first()));
            jobs.add(job);

            for (Element a : body.select("a[href]")) {
                String text = Texts.clean(a.text());
                String url = Texts.link(a);
                if (url == null || !RESULT.matcher(text).find()) {
                    continue;
                }
                GovernmentResult result = fill(new GovernmentResult(),
                        advertisement + "|" + url.replaceFirst("\\?.*", ""), title + ": " + text);
                result.setExaminationName(title);
                result.setExaminationStage(Texts.stage(text));
                result.setOfficialResultUrl(url);
                result.setPublishedAt(uploaded(url));
                result.setSortDate(job.getPublishedAt() == null ? job.getSortDate() : job.getPublishedAt());
                results.add(result);
            }
        }
        return new Records(jobs, results);
    }

    private static <T extends GovernmentRecord> T fill(T target, String key, String title) {
        target.setSourceKey(key);
        target.setTitle(Texts.limit(title));
        target.setOrganization("State Bank of India (SBI)");
        target.setExamCategory("Banking");
        return target;
    }

    private static LocalDate date(Pattern pattern, String text) {
        String found = Texts.firstGroup(pattern, text);
        return found == null ? null : Texts.date(found);
    }

    private static Instant uploaded(String url) {
        String millis = url == null ? null : Texts.firstGroup(UPLOADED, url);
        return millis == null ? null : Instant.ofEpochMilli(Long.parseLong(millis));
    }
}
