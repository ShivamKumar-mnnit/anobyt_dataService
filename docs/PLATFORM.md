# Anobyt Data Service: what it covers

- [Architecture](#architecture)
- [Who may do what](#who-may-do-what)
- [Modules](#modules)
- [Activity and "your requests"](#activity-and-your-requests)
- [Plans, payments and entitlements](#plans-payments-and-entitlements)
- [Learning features: the rules](#learning-features-the-rules)
- [Frontend guide](#frontend-guide)
- [Error codes](#error-codes)
- [Data model](#data-model)
- [Background jobs](#background-jobs)
- [Not included](#not-included)

## Architecture

```
 anobyt.in (frontend)
   |            |                   |
   | login      | everything else   | "Run" button, terminal
   v            v                   v
 auth.anobyt.in   data.anobyt.in   api.anobyt.in
 (users, roles,   (this service)-->(compiler: judges submissions)
  tokens)  <---------|   |
           keys,         |--> Razorpay
           role change   |--> MongoDB, e-mail
```

- **Login** is not part of this service. It checks the signature, issuer, audience, type and expiry of the auth service's access tokens with that service's public keys.
- **One Spring Boot application**, one package per feature under `in.anobyt.dataservice`. Features use each other's services, never each other's payment or plan logic.
- **Entitlements are checked in one place** (`entitlement`). No feature looks at plan names.
- **Parallel requests are safe.** Status changes and counters are single conditional database updates, so a double click cannot book twice, use two units or activate two plans.

## Who may do what

| Role | Where it comes from | Access |
|---|---|---|
| Visitor | no token | Website content, plans, categories, mentors |
| Student | `USER` in the token | Own data only. Another student's ids give 404 |
| Mentor | Any account whose e-mail an admin added under *mentors* | `/api/v1/mentor/**`: assigned and open work |
| Administrator | `ADMIN` in the token | `/api/v1/admin/**` |
| Super admin | `SUPER_ADMIN` in the token | Same, and decides about requests |

User id, e-mail and roles always come from the token, never from the request body.

## Modules

| Module | Students | Administrators and mentors |
|---|---|---|
| Website content | Home, about, services, FAQ, testimonials, blogs, contact, footer, navigation, banners, announcements | Edit, draft, publish, schedule |
| Government jobs | Jobs, results and the updates of the last 72 hours, without login; official links after login | Run the import, switch sources, add or correct records |
| Student types | College, class 11-12, JEE, government exams, and learning tracks | Add new types and tracks without code changes |
| Profile | Onboarding, education, goals, links | Search, view, edit |
| Dashboard | Everything for the start page in one call | Overview, revenue |
| Plans | Plans, comparison table per student type | Prices, discounts, limits per plan and student type, coupons |
| Subscriptions | Buy, renew, upgrade, cancel, history | Grant, suspend, resume, cancel |
| Payments | Pay, verify, history, receipt | Orders, transactions, refunds |
| Entitlements | What is allowed, what is used | - |
| Learning | Programs, courses, resources, progress, study plans | Manage; mentors assign study plans |
| Mock tests | Attempts with time limit, results, rank, solutions, weak topics | Tests and questions |
| Coding problems | Solve here or on LeetCode, editorial, bookmark, private note, done tick, add own problems, statistics | Review and publish |
| MCQs | Answer with immediate result, add own questions | Review and publish |
| Projects | Enroll, milestones, submit, feedback | Manage; mentors review |
| Interviews, one-to-one support | Book, cancel, feedback, notes | Slots; mentors give feedback |
| Workshops | Register, recordings | Manage, attendance |
| Doubts | Ask with attachments, reply, rate | Mentors answer, admins assign |
| Career studio | Resume, LinkedIn and GitHub review | Mentors review |
| Activity | Timeline, streak, heat map | Activity of every student |
| Requests and batches | Send requests, join batches | Admins see them, the super admin decides |
| Notifications | In-app list, optional e-mail | - |
| Audit log | - | Every administrator change: who, what, when |

## Activity and "your requests"

**Activity** is recorded by the server whenever one of these things happens. The frontend sends nothing.

| Counts for the study streak | Only shown in the timeline |
|---|---|
| Problem added, attempted, solved | Subscription activated |
| Test started, submitted | Interview, support session booked |
| Resource completed, study task completed | Workshop registered |
| Project enrolled, submitted, completed | Career review requested |
| Doubt submitted | Request submitted, batch joined |

- `GET /api/v1/activities/me`, `/streak`, `/calendar` for the student
- `GET /api/v1/admin/activities?userId=` for administrators
- The last entries are also part of the dashboard

**Requests** go to the super admin:

| Type | When approved |
|---|---|
| `BATCH_CREATION` | The batch is created and the student becomes its first member |
| `ADMIN_ACCESS` | The auth service gives the user the role `ADMIN`. Needs an active paid plan |
| `MENTOR_CHANGE`, `REFUND`, `PROFILE_CHANGE`, `OTHER` | Nothing happens automatically; an administrator carries it out |

Status: `PENDING`, then `APPROVED`, `REJECTED` or `WITHDRAWN`. The student gets a notification with the answer. A student can have 10 open requests. The number of open requests is in `GET /api/v1/admin/analytics/overview`.

See [AUTH_SERVICE_CHANGES.md](AUTH_SERVICE_CHANGES.md) for the part in the auth service.

## Plans, payments and entitlements

**Plans.** Starter (1 month), Growth (6 months) and Elite (12 months) and their comparison table are created on the first start from the product plan. Prices are 0, which means "not for sale yet", until an administrator sets them. Existing collections are never changed on later starts.

**Buying.**

1. `POST /subscriptions` creates a `PENDING` subscription. The server calculates the price.
2. The browser opens the payment window.
3. `POST /payments/verify` checks the signature and asks the provider for the status and amount. The webhook does the same if the browser was closed.
4. The plan is activated exactly once, no matter how often or in which order these arrive.

If the server stops between payment and activation, a job completes the activation.

**Rules.**

- A subscription keeps the price, name and features it was bought with.
- **Renewal** starts when the current period ends.
- **Upgrade** starts at once. The unused part of the current plan is deducted.
- **Cancel** means no further period; access stays until the end. There are no automatic charges.
- **Refund** is always for the full amount and ends access.
- A suspended subscription gives no access, but its time continues.
- Coupons count when the order is paid. If several people check out at the same moment, a limited coupon can be used slightly more often than its limit.

**Entitlements.** Each plan feature is on or off and can have a limit per week, per month or for the whole subscription. Weeks and months count from the start of the subscription. Cancelling in time gives the use back. A row with a `categoryCode` overrides the plan for that student type, for example no resume review for JEE.

**Razorpay.** Set the three keys and `PAYMENT_PROVIDER=razorpay`. Webhook: `https://data.anobyt.in/api/v1/payments/webhooks/razorpay` with the events `payment.captured`, `payment.failed` and `refund.processed`. Another provider needs one class that implements `PaymentProvider`. Card data never reaches this service.

## Learning features: the rules

- **Mock tests:** one running attempt per test; starting again resumes it. The server evaluates and keeps the time. Correct answers are only sent with the result.
- **MCQs and mixed tests:** MCQs follow the same rules as coding problems (batches, review by administrators) but need no compiler. A test can mix MCQs, numeric questions and coding problems; its result is preliminary (`judging`) until the code has been judged. A test with `batchId` is for members of that batch only. Details and curl commands: [MCQ_API.md](MCQ_API.md).
- **Coding problems:** submissions are queued and judged one after another in the compiler service; judging stops at the first failed test case. The compiler allows about 20 runs a minute per key, so under load results take longer. A student can have one submission running.
- **Problems added by students** are visible to others after an administrator published them. One to ten test cases; they stay hidden, `examples` are shown.
- **Who sees a problem:** always signed-in users only. Problems without `batchId` (added by a super admin, or by students and published) are for everybody; problems with `batchId` only for members of that batch, others get 404. An `ADMIN` can add problems for a batch only.
- **What an `ADMIN` sees:** only the batches with their email in `adminEmail` (set to the admin who creates the batch) and the students in them: profiles, activity, requests, subscriptions, payments, sessions, files, problems and the numbers of the overview. Everything else answers 404. `SUPER_ADMIN` sees everything and hands a batch over by changing `adminEmail`. A batch without `adminEmail` is visible to super admins only. The rule is in `batches/AdminScope`; every new admin endpoint with student data has to use it.
- **Students and administrators:** `GET /admin/students?role=USER` or `role=ADMIN`; super admins have `role=SUPER_ADMIN`. The role in the profile is a copy from the token, updated when the person uses the site; it never decides about access.
- **Announcements:** an `ADMIN` has to choose one of their batches (`batchId`); a `SUPER_ADMIN` can also announce to everybody. `studentIds` (user ids) limits it to chosen students: for an `ADMIN` only members of that batch. Empty `studentIds` = the whole batch or everybody. Students read theirs at `GET /announcements`; the public `GET /content/announcements` has only those for everybody.
- **Review of problems:** an `ADMIN` reviews problems added by students of their batches and publishes them for the batch only. A `SUPER_ADMIN` publishes for everybody, or for one batch with `batchId` in the status call.
- **Batch members:** students join `OPEN` batches by themselves. For a private batch set `status: CLOSED` and use one of these under `/admin/batches/{id}`:
  - `POST /join-link`: everybody with the link can join after login. Repeating it replaces the link.
  - `POST /members/emails`: adds people who already have a student profile; the others are listed in the answer.
  - `POST /members/import`: .xlsx or .csv. People without a profile get an invite that holds a seat and turns into a membership when they sign in with that email (the auth service verifies addresses).
  - `POST /members` with a `userId`.
- **LeetCode link, editorial, bookmark, note, done:** `leetcodeUrl` and `editorial` (text) are optional. Bookmark, note and done belong to one user and are never shown to others.
- **Sessions:** one student per slot. Free cancellation until 6 hours before. The slot must be within the subscription period.
- **Workshops:** `FREE`, `STANDARD` or `ADVANCED`. Seats cannot be overbooked.
- **Doubts and reviews** without a mentor belong to the first mentor who answers.
- **Files:** PDF, PNG, JPEG and WebP up to 5 MB, 200 per student. The content is checked, not the file name. Owners, mentors and administrators can open them.

## Frontend guide

Use the Postman collection as the reference: it has an example response for almost every request.

**Calls.** `Authorization: Bearer <access token>`. Access tokens live 15 minutes; on 401 refresh at `POST https://auth.anobyt.in/api/v1/auth/token/refresh` and repeat the call once. Dates are UTC. Fields without a value are left out. Paged lists are `{items, page, size, totalItems, totalPages}`, `size` at most 100.

| Page | Calls |
|---|---|
| Home, FAQ, ... | `GET /content/{section}`, `/content/blogs`, `/content/announcements` |
| Pricing | `GET /plans`, `/plans/compare?category=`; "Coming soon" if `purchasable` is false |
| Onboarding | `GET /categories`, `/learning-tracks?category=`, then `PUT /students/me`. Show it while the dashboard says `profileComplete: false` |
| Checkout | `POST /subscriptions/quote`, `POST /subscriptions`, payment window, `POST /payments/verify` |
| Dashboard | `GET /students/me/dashboard` |
| Your activity | `GET /activities/me`, `/streak`, `/calendar` |
| Your subscription | `GET /subscriptions/me`, `/subscriptions/history`, `/payments/history`, `/entitlements/me` |
| Your requests | `GET /requests/my-requests`, `POST /requests`, `POST /requests/{id}/withdraw` |
| Problems | `GET /problems`, `POST /problems/{id}/submit`, then poll `GET /problems/submissions/{id}` until `DONE` |
| MCQs | `GET /mcqs`, `POST /mcqs/{id}/answer` |
| Tests | `POST /tests/{id}/attempts`, autosave with `PUT .../answers`, `POST .../submit`, `GET /tests/results/{id}` until `judging` is false |
| Mentor area | `GET /mentor/me` (403 = not a mentor), then `/mentor/**` |
| Admin area | Role `ADMIN` or `SUPER_ADMIN` in the token, `/admin/**`. Approve buttons only for `SUPER_ADMIN` |

(All paths start with `/api/v1`.)

**Razorpay Checkout:** `key` = `payment.publicKey`, `order_id` = `payment.providerOrderId`, `amount` = `payment.amountInMinorUnits`. Then send `{orderId: payment.orderId, paymentId: razorpay_payment_id, signature: razorpay_signature}` to `/payments/verify`. If `payment` is missing, nothing has to be paid and the plan is already active.

**Compiler.** Do not put a compiler API key into public frontend code: anyone can read and use it.

## Government jobs and results

| Endpoint | Who |
|---|---|
| `GET /api/v1/government/jobs`, `/results` | Everyone. Filters: `q`, `organization`, `examCategory`, `state`, `publishedFrom`, `publishedTo`; jobs also `qualification`, `jobType`, `applicationStatus` (`OPEN`, `UPCOMING`, `CLOSED`, `UNKNOWN`) |
| `GET /api/v1/government/latest-updates`, `/jobs/latest`, `/results/latest` | Everyone. Published in the last 72 hours |
| `GET /api/v1/government/jobs/{id}`, `/results/{id}` | Everyone |
| `GET /api/v1/government/jobs/{id}/apply`, `/results/{id}/official-link` | Signed-in users. Answers `{"url": "..."}`; 401 means "show the login" |
| `POST /api/v1/government/import` | Header `X-Import-Key` |
| `POST /api/v1/admin/government/import`, `PUT /api/v1/admin/government/sources/{id}` | Super admin |
| `GET /api/v1/admin/government/imports`, `/sources`; CRUD on `/jobs`, `/results` | Administrators |

The import runs every night at 12:00 AM Indian time and answers with what it found per source. It updates existing records instead of adding them twice, keeps a history of changes, and deletes nothing when a source fails. Records that an administrator changed are left alone. Set `status` to `ARCHIVED` to hide one; a deleted record comes back with the next import.

| Source | Data |
|---|---|
| `ssc` | Staff Selection Commission: examination notices, results |
| `sbi` | State Bank of India: openings with dates, selection lists |
| `ibps` | IBPS: open registrations of banks, results |
| `bpsc` | Bihar Public Service Commission: advertisements, results |
| `isro` | ISRO: advertisements, selection lists |
| `sarkariresult` | **Off.** Its firewall answers 403 to the production server. The platform specification rules out working around such blocks. Once the owner of the website has allowed the server: `PUT /api/v1/admin/government/sources/sarkariresult` with `{"enabled": true}` |

`publishedAt` is the date given by the source and is missing when there is none; such records never appear as "latest". To add a source, implement `GovernmentSourceAdapter`.

## Error codes

```json
{"timestamp": "...", "status": 403, "error": "USAGE_LIMIT_REACHED", "message": "...", "path": "/api/v1/..."}
```

Decide by `error`; show `message`. `VALIDATION_FAILED` also has `fieldErrors`: `{"links.github": "..."}`.

| Situation | Codes |
|---|---|
| Show the pricing page | `NO_ACTIVE_SUBSCRIPTION`, `FEATURE_NOT_INCLUDED`, `PAID_PLAN_REQUIRED` |
| Limit used up | `USAGE_LIMIT_REACHED`, `ATTEMPT_LIMIT_REACHED` |
| Somebody was faster | `SLOT_NOT_AVAILABLE`, `WORKSHOP_FULL`, `BATCH_NOT_OPEN` |
| Batches | `ALREADY_MEMBER`, `JOIN_LINK_INVALID`, `STUDENT_NOT_FOUND`, `NO_EMAILS`, `TOO_MANY_EMAILS`, `INVITE_NOT_FOUND` |
| Checkout | `PLAN_NOT_PURCHASABLE`, `ALREADY_SUBSCRIBED`, `NOT_AN_UPGRADE`, `NOTHING_TO_RENEW`, `SUBSCRIPTION_SUSPENDED`, `COUPON_INVALID`, `COUPON_NOT_APPLICABLE`, `COUPON_EXHAUSTED`, `COUPON_ALREADY_USED`, `COUPON_MIN_AMOUNT` |
| Government jobs | `LINK_NOT_AVAILABLE`, `UNTRUSTED_LINK`, `IMPORT_RUNNING`, `INVALID_IMPORT_KEY` |
| Payment | `INVALID_PAYMENT_SIGNATURE`, `PAYMENT_MISMATCH`, `CHECKOUT_EXPIRED`, `PAYMENTS_UNAVAILABLE`, `PAYMENT_PROVIDER_ERROR` |
| Bookings | `CATEGORY_MISMATCH`, `AFTER_SUBSCRIPTION_END`, `TOO_LATE_TO_CANCEL` |
| Problems | `SUBMISSION_RUNNING`, `BATCH_REQUIRED`, `UNKNOWN_BATCH`, `SUPER_ADMIN_REQUIRED`, `PROBLEM_PUBLISHED`, `JUDGE_UNAVAILABLE` |
| MCQs and tests | `INVALID_QUESTION`, `INVALID_ANSWER`, `MCQ_PUBLISHED`, `QUESTION_NOT_USABLE`, `QUESTIONS_OF_OTHER_BATCH`, `TOO_MANY_CODING_QUESTIONS`, `JUDGE_UNAVAILABLE` |
| Requests | `ALREADY_REQUESTED`, `ALREADY_ADMIN`, `TOO_MANY_PENDING`, `ALREADY_DECIDED`, `BATCH_DETAILS_REQUIRED`, `AUTH_SERVICE_ERROR` |
| General | `UNAUTHORIZED` (401), `FORBIDDEN` (403), `..._NOT_FOUND` (404), `ALREADY_EXISTS`, `CONCURRENT_MODIFICATION` (409), `VALIDATION_FAILED`, `MALFORMED_REQUEST` (400), 429 = too many requests |

Every response has an `X-Request-Id` header. The same id is in the server log.

## Data model

Database `anobyt_data_service`. Indexes are created at startup.

| Area | Collections |
|---|---|
| Website | `website_contents`, `announcements` |
| Students | `student_profiles` (one per user id), `student_categories`, `learning_tracks`, `activities`, `notifications`, `user_requests` |
| Plans | `plans`, `features`, `plan_features`, `coupons` |
| Subscriptions | `subscriptions`, `entitlements`, `entitlement_usage` |
| Payments | `payment_orders`, `payment_transactions`, `payment_webhook_events` |
| Learning | `programs`, `courses`, `learning_resources`, `learning_progress`, `study_plans`, `batches`, `batch_members`, `batch_invites` |
| Tests and problems | `mock_tests`, `test_questions`, `test_attempts`, `test_results`, `problems`, `problem_submissions`, `problem_marks`, `mcqs`, `mcq_answers` |
| Projects | `projects`, `project_assignments`, `project_submissions`, `project_reviews` |
| Mentoring | `mentors`, `interviews`, `interview_feedback`, `support_sessions`, `workshops`, `workshop_registrations`, `doubts`, `career_reviews` |
| Government jobs | `government_jobs`, `government_results`, `government_sources`, `government_sync_logs`, `government_record_history` |
| Files and log | `fs.files`, `fs.chunks`, `audit_logs` |

Unique indexes protect what must exist only once, for example one running attempt per student and test, one usage counter per entitlement and period, and one transaction per payment.

## Background jobs

| Job | Interval |
|---|---|
| Judge submitted solutions | 1 second |
| Complete test results whose code has been judged | 5 seconds |
| Submit tests whose time is over | 1 minute |
| Complete paid but not activated orders | 2 minutes |
| End expired subscriptions | 5 minutes |
| Put interrupted submissions back into the queue | 5 minutes |
| Session and workshop reminders | 15 minutes |
| Expiry reminders (7 days and 1 day before) | 1 hour |
| Close abandoned checkouts | 1 hour |
| Import government jobs and results | Every day at 12:00 AM Indian time |

Access never depends on a job: an expired subscription gives no access, even before the job has run.

## Not included

- **Automatic recurring payments.** Every period is bought by the student.
- **Partial refunds**, GST invoices. The receipt is a payment confirmation, not a tax invoice.
- **Generating certificates.** The feature exists in the plan comparison only.
- **Video calls.** Sessions contain a link that an administrator enters.
- **SMS and push notifications.**
- **Running code and the terminal.** Those stay in `api.anobyt.in`.
