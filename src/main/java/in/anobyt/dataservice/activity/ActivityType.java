package in.anobyt.dataservice.activity;

/** Learning activities count for study streaks; the others only appear in the timeline. */
public enum ActivityType {
    PROBLEM_ADDED(true),
    PROBLEM_ATTEMPTED(true),
    PROBLEM_SOLVED(true),
    MCQ_SOLVED(true),
    TEST_STARTED(true),
    TEST_SUBMITTED(true),
    RESOURCE_COMPLETED(true),
    STUDY_TASK_COMPLETED(true),
    PROJECT_ENROLLED(true),
    PROJECT_SUBMITTED(true),
    PROJECT_COMPLETED(true),
    DOUBT_SUBMITTED(true),
    INTERVIEW_BOOKED(false),
    SUPPORT_SESSION_BOOKED(false),
    WORKSHOP_REGISTERED(false),
    CAREER_REVIEW_REQUESTED(false),
    SUBSCRIPTION_ACTIVATED(false),
    REQUEST_SUBMITTED(false),
    BATCH_JOINED(false);

    private final boolean learning;

    ActivityType(boolean learning) {
        this.learning = learning;
    }

    public boolean isLearning() {
        return learning;
    }
}
