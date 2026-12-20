package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.tests.TestAttempt.Answer;
import in.anobyt.dataservice.tests.TestResult.Outcome;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Scoring rules. Multiple-choice questions need exactly the correct set of options. */
final class TestEvaluator {

    private TestEvaluator() {
    }

    /** {@code judged}: outcome of the coding questions, by question id. Those without an entry are still being judged. */
    static TestResult evaluate(List<TestQuestion> questions, Map<String, Answer> answers, Map<String, Outcome> judged) {
        TestResult result = new TestResult();
        List<TestResult.QuestionResult> details = new ArrayList<>();
        Map<List<String>, int[]> topics = new LinkedHashMap<>();
        double score = 0;
        double max = 0;
        int[] totals = new int[4];
        for (TestQuestion q : questions) {
            Outcome outcome = outcome(q, answers.get(q.getId()), judged.get(q.getId()));
            double marks = switch (outcome) {
                case CORRECT -> q.getMarks();
                case WRONG -> -q.getNegativeMarks();
                case UNATTEMPTED, PENDING -> 0;
            };
            score += marks;
            max += q.getMarks();
            totals[outcome.ordinal()]++;
            topics.computeIfAbsent(Arrays.asList(q.getSubject(), q.getTopic()), k -> new int[4])[outcome.ordinal()]++;
            details.add(new TestResult.QuestionResult(q.getId(), outcome, marks));
        }
        int attempted = totals[0] + totals[1];
        result.setScore(round(score));
        result.setMaxScore(round(max));
        result.setPercentage(max == 0 ? 0 : round(Math.max(0, score) * 100 / max));
        result.setCorrect(totals[0]);
        result.setWrong(totals[1]);
        result.setUnattempted(totals[2]);
        result.setPending(totals[3]);
        result.setJudging(totals[3] > 0);
        result.setAccuracy(attempted == 0 ? 0 : round(totals[0] * 100.0 / attempted));
        result.setQuestions(details);
        result.setTopics(topics.entrySet().stream().map(e -> new TestResult.TopicScore(e.getKey().get(0), e.getKey().get(1),
                Arrays.stream(e.getValue()).sum(), e.getValue()[0], e.getValue()[1])).toList());
        return result;
    }

    private static Outcome outcome(TestQuestion q, Answer given, Outcome judged) {
        Answer answer = given == null ? null : given.forType(q.getType());
        if (answer == null) {
            return Outcome.UNATTEMPTED;
        }
        if (q.getType() == TestQuestion.Type.CODING) {
            return judged == null ? Outcome.PENDING : judged;
        }
        boolean correct;
        if (q.getType() == TestQuestion.Type.NUMERIC) {
            correct = q.getCorrectNumber() != null
                    && Math.abs(answer.number() - q.getCorrectNumber()) <= q.getTolerance() + 1e-9;
        } else {
            correct = new HashSet<>(answer.options()).equals(new HashSet<>(q.getCorrectOptions()));
        }
        return correct ? Outcome.CORRECT : Outcome.WRONG;
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
