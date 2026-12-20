package in.anobyt.dataservice.analytics;

import in.anobyt.dataservice.common.BaseDocument;
import in.anobyt.dataservice.learning.ResourceProgress;
import in.anobyt.dataservice.problems.ProblemService;
import in.anobyt.dataservice.projects.ProjectAssignment;
import in.anobyt.dataservice.tests.TestResult;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Turns stored results into progress figures. Everything is calculated from the latest 200 test results. */
@Service
@RequiredArgsConstructor
public class PerformanceService {

    private static final double WEAK_BELOW = 50;
    private static final int MIN_QUESTIONS = 3;

    private final MongoTemplate mongo;
    private final ProblemService problems;

    public record Progress(long testsCompleted, double averagePercentage, double bestPercentage, long resourcesCompleted,
                           long projectsActive, long projectsCompleted, ProblemService.ProblemStats problems) {
    }

    public record TopicPerformance(String subject, String topic, int questions, int correct, int wrong, double successRate) {
    }

    public record TrendPoint(Instant date, String test, double percentage, double accuracy) {
    }

    /** weakTopics: at least 3 questions and less than half of them correct. */
    public record Performance(long testsCompleted, double averagePercentage, double averageAccuracy, double secondsPerQuestion,
                              List<TopicPerformance> subjects, List<TopicPerformance> topics, List<TopicPerformance> weakTopics,
                              List<TrendPoint> trend) {
    }

    public Progress progress(String userId) {
        List<TestResult> results = results(userId);
        Query mine = Query.query(Criteria.where("userId").is(userId));
        return new Progress(count(userId, TestResult.class),
                round(results.stream().mapToDouble(TestResult::getPercentage).average().orElse(0)),
                results.stream().mapToDouble(TestResult::getPercentage).max().orElse(0),
                mongo.count(mine, ResourceProgress.class),
                mongo.count(Query.query(Criteria.where("userId").is(userId).and("status").ne(ProjectAssignment.Status.COMPLETED)), ProjectAssignment.class),
                mongo.count(Query.query(Criteria.where("userId").is(userId).and("status").is(ProjectAssignment.Status.COMPLETED)), ProjectAssignment.class),
                problems.stats(userId));
    }

    public Performance performance(String userId) {
        return performance(results(userId), count(userId, TestResult.class));
    }

    static Performance performance(List<TestResult> results, long total) {
        Map<List<String>, int[]> bySubject = new LinkedHashMap<>();
        Map<List<String>, int[]> byTopic = new LinkedHashMap<>();
        long seconds = 0;
        long questions = 0;
        for (TestResult r : results) {
            seconds += r.getTimeTakenSeconds();
            questions += r.getCorrect() + r.getWrong() + r.getUnattempted();
            for (TestResult.TopicScore t : r.getTopics()) {
                add(bySubject, Arrays.asList(t.subject(), null), t);
                if (t.topic() != null) {
                    add(byTopic, Arrays.asList(t.subject(), t.topic()), t);
                }
            }
        }
        List<TopicPerformance> topics = toPerformance(byTopic);
        List<TrendPoint> trend = results.stream().limit(20).sorted(Comparator.comparing(BaseDocument::getCreatedAt))
                .map(r -> new TrendPoint(r.getCreatedAt(), r.getTestTitle(), r.getPercentage(), r.getAccuracy())).toList();
        return new Performance(total,
                round(results.stream().mapToDouble(TestResult::getPercentage).average().orElse(0)),
                round(results.stream().mapToDouble(TestResult::getAccuracy).average().orElse(0)),
                questions == 0 ? 0 : round((double) seconds / questions),
                toPerformance(bySubject), topics,
                topics.stream().filter(t -> t.questions() >= MIN_QUESTIONS && t.successRate() < WEAK_BELOW).toList(), trend);
    }

    private static void add(Map<List<String>, int[]> target, List<String> key, TestResult.TopicScore t) {
        int[] sum = target.computeIfAbsent(key, k -> new int[3]);
        sum[0] += t.total();
        sum[1] += t.correct();
        sum[2] += t.wrong();
    }

    /** Weakest first. */
    private static List<TopicPerformance> toPerformance(Map<List<String>, int[]> sums) {
        return sums.entrySet().stream().map(e -> new TopicPerformance(e.getKey().get(0), e.getKey().get(1), e.getValue()[0],
                        e.getValue()[1], e.getValue()[2], round(e.getValue()[1] * 100.0 / e.getValue()[0])))
                .sorted(Comparator.comparingDouble(TopicPerformance::successRate)).toList();
    }

    private List<TestResult> results(String userId) {
        Query query = Query.query(Criteria.where("userId").is(userId).and("judging").ne(true)).with(Sort.by(Sort.Direction.DESC, "createdAt")).limit(200);
        query.fields().exclude("questions");
        return mongo.find(query, TestResult.class);
    }

    private long count(String userId, Class<?> type) {
        return mongo.count(Query.query(Criteria.where("userId").is(userId)), type);
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
