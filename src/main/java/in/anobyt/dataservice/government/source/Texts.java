package in.anobyt.dataservice.government.source;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Small helpers shared by the adapters. */
final class Texts {

    static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");
    private static final Pattern NUMERIC_DATE = Pattern.compile("\\b(\\d{1,2})[./-](\\d{1,2})[./-](20\\d{2})\\b");
    private static final Pattern NAMED_DATE =
            Pattern.compile("\\b(\\d{1,2})[ -]([A-Za-z]{3})[a-z]*,?[ -](20\\d{2})\\b");
    private static final List<String> MONTHS = List.of("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep",
            "oct", "nov", "dec");
    private static final List<Stage> STAGES = List.of(
            new Stage("Final result", "final result|selection panel|select(ed)? list|provisionally selected(?! for)"),
            new Stage("Document verification", "document verification"),
            new Stage("Interview", "interview"),
            new Stage("Physical test", "pet\\s*/\\s*pst|pst\\s*/\\s*pet|physical"),
            new Stage("Skill test", "skill test|typing"),
            new Stage("Mains", "\\bmains?\\b|paper[- ]ii\\b|tier[- ]ii\\b"),
            new Stage("Prelims", "prelim|paper[- ]i\\b|tier[- ]i\\b"),
            new Stage("Written / computer based exam", "computer based|\\bcbe\\b|\\bcbt\\b|written"));

    private record Stage(String name, Pattern pattern) {
        Stage(String name, String regex) {
            this(name, Pattern.compile(regex, Pattern.CASE_INSENSITIVE));
        }
    }

    private Texts() {
    }

    static String clean(String text) {
        return text == null ? "" : text.replace('\u00a0', ' ').replaceAll("\\s+", " ").strip();
    }

    static String limit(String text) {
        return text.length() <= 400 ? text : text.substring(0, 399).strip() + "…";
    }

    static Pattern words(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    /** Day-first dates such as 31-12-2026, 31.12.2026, 31/12/2026, 05-Dec-2026 and 08 Dec, 2026. Null if none. */
    static LocalDate date(String text) {
        Matcher numeric = NUMERIC_DATE.matcher(text);
        if (numeric.find()) {
            return date(numeric.group(3), Integer.parseInt(numeric.group(2)), numeric.group(1));
        }
        Matcher named = NAMED_DATE.matcher(text);
        if (named.find()) {
            return date(named.group(3), MONTHS.indexOf(named.group(2).toLowerCase()) + 1, named.group(1));
        }
        return null;
    }

    private static LocalDate date(String year, int month, String day) {
        try {
            return LocalDate.of(Integer.parseInt(year), month, Integer.parseInt(day));
        } catch (DateTimeException e) {
            return null;
        }
    }

    static Instant startOfDay(LocalDate date) {
        return date == null ? null : date.atStartOfDay(INDIA).toInstant();
    }

    static String stage(String title) {
        return STAGES.stream().filter(s -> s.pattern().matcher(title).find()).map(Stage::name).findFirst().orElse(null);
    }

    static String firstGroup(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? clean(matcher.group(1)) : null;
    }

    static Document html(String html, String baseUrl) {
        return org.jsoup.Jsoup.parse(html, baseUrl);
    }

    static String link(Element a) {
        return a == null ? null : in.anobyt.dataservice.government.OfficialUrls.clean(a.absUrl("href"));
    }
}
