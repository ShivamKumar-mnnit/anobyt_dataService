package in.anobyt.dataservice.tests;

import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.problems.ProblemSubmission;
import jakarta.validation.Valid;
import in.anobyt.dataservice.problems.Problem;
import in.anobyt.dataservice.problems.ProblemSubmission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class TestDtos {

    private TestDtos() {
    }

    public record TestSummary(String id, String title, String description, String instructions, List<String> categoryCodes,
                              String exam, String subject, MockTest.Type type, int durationMinutes, boolean premium,
                              Integer maxAttempts, Instant availableFrom, Instant availableUntil, long questionCount,
                              long myAttempts, long codingQuestionCount, String batchId) {
    }

    /** A question as shown during the test: without answer and explanation. */
    public record QuestionView(String id, TestQuestion.Type type, String text, String imageUrl,
                               List<TestQuestion.Option> options, double marks, double negativeMarks, String subject, String topic,
                               CodingView coding) {
        static QuestionView of(TestQuestion q, Problem problem) {
            return new QuestionView(q.getId(), q.getType(), q.getText(), q.getImageUrl(), q.getOptions(), q.getMarks(),
                    q.getNegativeMarks(), q.getSubject(), q.getTopic(), problem == null ? null : CodingView.of(problem));
        }
    }

    /** The problem of a CODING question. Hidden test cases, editorial and LeetCode link are never part of it. */
    public record CodingView(String problemId, String title, String statement, Problem.Difficulty difficulty, String inputFormat,
                             String outputFormat, String constraints, List<Problem.Example> examples, Map<String, String> starterCode) {
        static CodingView of(Problem p) {
            return new CodingView(p.getId(), p.getTitle(), p.getStatement(), p.getDifficulty(), p.getInputFormat(), p.getOutputFormat(),
                    p.getConstraints(), p.getExamples(), p.getStarterCode());
        }
    }

    /** How the code of a CODING question was judged. */
    public record JudgeView(ProblemSubmission.Status status, ProblemSubmission.Verdict verdict, int passedTests, int totalTests,
                            Long maxTimeMs, String message) {
        static JudgeView of(ProblemSubmission s) {
            return new JudgeView(s.getStatus(), s.getVerdict(), s.getPassedTests(), s.getTotalTests(), s.getMaxTimeMs(), s.getMessage());
        }
    }

    public record AttemptView(String id, String testId, String title, TestAttempt.Status status, Instant startedAt,
                              Instant expiresAt, List<QuestionView> questions, Map<String, TestAttempt.Answer> answers) {
    }

    /**
     * Key = question id. Choice questions: {"options":["A"]}. Numeric questions: {"number":42}.
     * Coding questions: {"language":"python","code":"print(1)"}.
     */
    public record AnswersRequest(@NotNull @Size(max = 500) Map<String, TestAttempt.@Valid Answer> answers) {
    }

    public record SolutionView(String questionId, String text, List<TestQuestion.Option> options, TestResult.Outcome outcome,
                               double marks, TestAttempt.Answer yourAnswer, List<String> correctOptions, Double correctNumber,
                               String explanation, TestQuestion.Type type, String problemId, JudgeView judge) {
    }

    public record ResultView(TestResult result, long rank, long participants, List<SolutionView> solutions) {
    }
}
