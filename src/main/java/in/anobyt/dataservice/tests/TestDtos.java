package in.anobyt.dataservice.tests;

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
                              long myAttempts) {
    }

    /** A question as shown during the test: without answer and explanation. */
    public record QuestionView(String id, TestQuestion.Type type, String text, String imageUrl,
                               List<TestQuestion.Option> options, double marks, double negativeMarks, String subject, String topic) {
        static QuestionView of(TestQuestion q) {
            return new QuestionView(q.getId(), q.getType(), q.getText(), q.getImageUrl(), q.getOptions(), q.getMarks(),
                    q.getNegativeMarks(), q.getSubject(), q.getTopic());
        }
    }

    public record AttemptView(String id, String testId, String title, TestAttempt.Status status, Instant startedAt,
                              Instant expiresAt, List<QuestionView> questions, Map<String, TestAttempt.Answer> answers) {
    }

    /** Key = question id. Choice questions: {"options":["A"]}. Numeric questions: {"number":42}. */
    public record AnswersRequest(@NotNull @Size(max = 500) Map<String, TestAttempt.Answer> answers) {
    }

    public record SolutionView(String questionId, String text, List<TestQuestion.Option> options, TestResult.Outcome outcome,
                               double marks, TestAttempt.Answer yourAnswer, List<String> correctOptions, Double correctNumber,
                               String explanation) {
    }

    public record ResultView(TestResult result, long rank, long participants, List<SolutionView> solutions) {
    }
}
