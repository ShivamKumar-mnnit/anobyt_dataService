# MCQs and mixed tests: curl guide

MCQs have their own collection (`mcqs`) and endpoints. They work like coding problems, but no code is run, so the compiler service is not involved. One test can contain MCQs and coding problems together.

The commands are for bash (Linux, macOS, Git Bash). They need `jq` only where an id is read from a response; you can also copy the ids by hand.

```bash
BASE=https://data.anobyt.in/api/v1     # local: http://localhost:8081/api/v1
ADMIN="Authorization: Bearer <access token of an ADMIN or SUPER_ADMIN>"
STUDENT="Authorization: Bearer <access token of a student>"
JSON="Content-Type: application/json"
```

## 1. Add an MCQ

A `SUPER_ADMIN` can leave out `batchId`; the question is then for everybody. An `ADMIN` has to send the `batchId` of one of their batches. The question is published at once.

```bash
curl -X POST "$BASE/admin/mcqs" -H "$ADMIN" -H "$JSON" -d '{
  "question": "Which data structure is LIFO?",
  "type": "SINGLE_CHOICE",
  "options": [
    {"key": "A", "text": "Queue"},
    {"key": "B", "text": "Stack"},
    {"key": "C", "text": "Tree"}
  ],
  "correctOptions": ["B"],
  "explanation": "The last element pushed is the first one popped.",
  "difficulty": "EASY",
  "topics": ["stack"]
}'
```

| Field | Rule |
|---|---|
| `question`, `difficulty` | Required. `EASY`, `MEDIUM` or `HARD` |
| `type` | `SINGLE_CHOICE` (default) or `MULTIPLE_CHOICE` |
| `options` | 2 to 10, each with its own `key` |
| `correctOptions` | Keys of the options. Exactly one for `SINGLE_CHOICE` |
| `explanation`, `topics`, `imageUrl`, `batchId` | Optional |

## 2. Manage MCQs

```bash
curl "$BASE/admin/mcqs?status=PUBLISHED&difficulty=EASY&q=LIFO&page=0&size=20" -H "$ADMIN"
curl "$BASE/admin/mcqs/$MCQ_ID" -H "$ADMIN"
curl -X PUT "$BASE/admin/mcqs/$MCQ_ID" -H "$ADMIN" -H "$JSON" -d '{ ...the same body as for adding... }'
curl -X DELETE "$BASE/admin/mcqs/$MCQ_ID" -H "$ADMIN"

# Approve, reject or archive. An optional batchId publishes for that batch only.
curl -X PUT "$BASE/admin/mcqs/$MCQ_ID/status" -H "$ADMIN" -H "$JSON" -d '{"status": "PUBLISHED"}'
```

## 3. Students

```bash
curl "$BASE/mcqs?difficulty=EASY&topic=stack&page=0&size=20" -H "$STUDENT"
curl "$BASE/mcqs/$MCQ_ID" -H "$STUDENT"
curl -X POST "$BASE/mcqs/$MCQ_ID/answer" -H "$STUDENT" -H "$JSON" -d '{"options": ["B"]}'
```

The answer is checked at once: `{"mcqId": "...", "correct": true, "solved": true, "attempts": 1, "correctOptions": ["B"], "explanation": "..."}`. After a wrong answer, `correctOptions` and `explanation` are left out and the student can try again.

Students can add MCQs too, with the same body as in step 1: `POST /mcqs`. Others see them after an administrator approved them. Their own: `GET /mcqs/my-mcqs`, `PUT /mcqs/{id}`, `DELETE /mcqs/{id}`.

## 4. Create a test with MCQs and coding problems

```bash
# "batchId": "..." makes the test visible to that batch only. "premium": false = no paid plan needed.
TEST_ID=$(curl -s -X POST "$BASE/admin/tests" -H "$ADMIN" -H "$JSON" -d '{
  "title": "Placement mock 1",
  "durationMinutes": 60,
  "premium": false,
  "status": "PUBLISHED"
}' | jq -r .id)

# All kinds of questions in one call
curl -X POST "$BASE/admin/tests/$TEST_ID/questions" -H "$ADMIN" -H "$JSON" -d '{
  "questions": [
    {"sortOrder": 1, "mcqId": "'$MCQ_ID'", "marks": 2, "negativeMarks": 0.5},
    {"sortOrder": 2, "problemId": "'$PROBLEM_ID'", "marks": 10},
    {"sortOrder": 3, "type": "SINGLE_CHOICE", "text": "2 + 2 = ?", "marks": 1,
     "options": [{"key": "A", "text": "3"}, {"key": "B", "text": "4"}], "correctOptions": ["B"]}
  ]
}'
```

- `mcqId`: an MCQ from the question bank. It is copied, so later changes to the MCQ do not change the test.
- `problemId`: a coding problem. Ten per test at most.
- Without either: a question written for this test only, as before.
- Questions of a batch can only be used in a test for the same batch.
- An `ARCHIVED` MCQ or problem can be used in a test although students cannot practise it. Use this for questions they should not see before the test.

## 5. Take the test

```bash
# Start (or resume). Coding questions have type CODING and the problem in "coding".
curl -X POST "$BASE/tests/$TEST_ID/attempts" -H "$STUDENT"

# Autosave; replaces all saved answers. The keys are the question ids from the attempt.
curl -X PUT "$BASE/tests/attempts/$ATTEMPT_ID/answers" -H "$STUDENT" -H "$JSON" -d '{
  "answers": {
    "'$MCQ_QUESTION_ID'": {"options": ["B"]},
    "'$CODING_QUESTION_ID'": {"language": "python", "code": "print(input())"}
  }
}'

# Submit: same body as autosave
curl -X POST "$BASE/tests/attempts/$ATTEMPT_ID/submit" -H "$STUDENT" -H "$JSON" -d '{
  "answers": {
    "'$MCQ_QUESTION_ID'": {"options": ["B"]},
    "'$CODING_QUESTION_ID'": {"language": "python", "code": "print(input())"}
  }
}'

# Result. While "judging" is true, repeat every few seconds.
curl "$BASE/tests/results/$ATTEMPT_ID" -H "$STUDENT"
```

`language` is `c`, `cpp`, `java`, `python` or `javascript`.

**Scoring.** MCQs count immediately. Code is judged in the background against the hidden test cases: until then `result.judging` is `true`, `result.pending` is the number of open coding questions, and score and rank are preliminary. A coding question gives full marks if every test case passes, otherwise none (minus `negativeMarks`, if set). `solutions[].judge` has the verdict and the number of passed test cases. If the compiler service is down, the code is judged again later, not marked wrong.

## Error codes

| Code | Meaning |
|---|---|
| `VALIDATION_FAILED` | A field is missing or too long, see `fieldErrors` |
| `INVALID_QUESTION` | The answer key does not fit the options, or the question has no text, `mcqId` or `problemId` |
| `INVALID_ANSWER` | The chosen option does not exist, or more than one for `SINGLE_CHOICE` |
| `QUESTION_NOT_USABLE` | MCQ or problem not found, not approved, or of another batch than the test |
| `QUESTIONS_OF_OTHER_BATCH` | The batch of a test cannot be changed while it has questions of the old batch |
| `TOO_MANY_CODING_QUESTIONS` | More than ten coding questions in the test |
| `BATCH_REQUIRED`, `UNKNOWN_BATCH` | An `ADMIN` has to choose one of their own batches |
| `MCQ_NOT_FOUND`, `MCQ_PUBLISHED`, `IN_USE` | Not visible to the caller; published MCQs are changed by administrators; the problem is part of a test |
