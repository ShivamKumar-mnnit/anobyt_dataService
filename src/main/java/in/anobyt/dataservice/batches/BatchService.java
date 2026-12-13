package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
import in.anobyt.dataservice.security.AuthUser;
import in.anobyt.dataservice.student.StudentProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BatchService {

    private static final List<Batch.Status> ACTIVE = List.of(Batch.Status.OPEN, Batch.Status.CLOSED);
    private static final int MAX_EMAILS = 1000;
    private static final Pattern EMAIL = Pattern.compile("[^\\s@,;<>]+@[a-z0-9-]+(\\.[a-z0-9-]+)+");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final MongoTemplate mongo;
    private final MentorService mentors;
    private final ActivityService activities;

    public record BatchView(String id, String name, String description, String categoryCode, String trackCode, String mentorName,
                            LocalDate startDate, LocalDate endDate, String schedule, int capacity, int memberCount,
                            Batch.Status status, boolean member, String meetingUrl) {
    }

    public PageResponse<BatchView> open(String userId, String category, int page, int size) {
        Criteria criteria = Criteria.where("status").is(Batch.Status.OPEN);
        if (category != null) {
            criteria.and("categoryCode").is(category);
        }
        return PageResponse.find(mongo, Query.query(criteria), Batch.class, page, size, Sort.by("startDate")).map(b -> view(b, isMember(userId, b.getId())));
    }

    public List<BatchView> mine(String userId) {
        return mongo.find(Query.query(Criteria.where("id").in(idsOf(userId))).with(Sort.by(Sort.Direction.DESC, "startDate")), Batch.class)
                .stream().map(b -> view(b, true)).toList();
    }

    public List<String> idsOf(String userId) {
        return mongo.findDistinct(Query.query(Criteria.where("userId").is(userId)), "batchId", BatchMember.class, String.class);
    }

    public BatchView get(String userId, String id) {
        return view(require(id), isMember(userId, id));
    }

    public BatchView join(String userId, String name, String email, String id) {
        return addMember(userId, name, email, id, List.of(Batch.Status.OPEN));
    }

    // ---- join link ------------------------------------------------------------------------------------

    /** A new code makes the earlier link useless. */
    public Batch newJoinCode(String id) {
        byte[] random = new byte[12];
        RANDOM.nextBytes(random);
        return updateJoinCode(id, new Update().set("joinCode", Base64.getUrlEncoder().withoutPadding().encodeToString(random)));
    }

    public void removeJoinCode(String id) {
        updateJoinCode(id, new Update().unset("joinCode"));
    }

    private Batch updateJoinCode(String id, Update update) {
        require(id);
        return mongo.findAndModify(Query.query(Criteria.where("id").is(id)), update.inc("version", 1),
                FindAndModifyOptions.options().returnNew(true), Batch.class);
    }

    public BatchView byCode(String userId, String code) {
        Batch batch = requireCode(code);
        return view(batch, isMember(userId, batch.getId()));
    }

    public BatchView joinByCode(AuthUser user, String code) {
        return addMember(user.id(), user.name(), user.email(), requireCode(code).getId(), ACTIVE);
    }

    private Batch requireCode(String code) {
        Batch batch = mongo.findOne(Query.query(Criteria.where("joinCode").is(code)), Batch.class);
        if (batch == null) {
            throw ApiException.notFound("JOIN_LINK_INVALID", "This link is no longer valid. Ask for a new one");
        }
        return batch;
    }

    // ---- added by administrators ----------------------------------------------------------------------

    /** Every address of the request is in exactly one of the lists. */
    public record AddResult(List<String> added, List<String> invited, List<String> alreadyInBatch, List<String> notOnPlatform,
                            List<String> invalid, List<String> noSeat) {
    }

    /** Also works while the batch is closed for students who want to join by themselves. */
    public BatchView addStudent(String userId, String id) {
        StudentProfile student = mongo.findOne(Query.query(Criteria.where("userId").is(userId)), StudentProfile.class);
        if (student == null) {
            throw ApiException.notFound("STUDENT_NOT_FOUND", "Student not found");
        }
        return addMember(userId, student.getName(), student.getEmail(), id, ACTIVE);
    }

    /** {@code inviteUnknown}: addresses without a student hold a seat and become members when their owner signs in. */
    public AddResult addEmails(String id, List<String> addresses, boolean inviteUnknown) {
        if (!ACTIVE.contains(require(id).getStatus())) {
            throw ApiException.conflict("BATCH_NOT_OPEN", "This batch is completed or cancelled");
        }
        Set<String> emails = addresses.stream().map(BatchService::normalize).filter(e -> !e.isEmpty()).collect(Collectors.toCollection(LinkedHashSet::new));
        if (emails.isEmpty()) {
            throw ApiException.badRequest("NO_EMAILS", "No email addresses found");
        }
        if (emails.size() > MAX_EMAILS) {
            throw ApiException.badRequest("TOO_MANY_EMAILS", "At most " + MAX_EMAILS + " email addresses at once");
        }
        AddResult result = new AddResult(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (String email : emails) {
            if (email.length() > 254 || !EMAIL.matcher(email).matches()) {
                result.invalid().add(email);
                continue;
            }
            StudentProfile student = mongo.findOne(Query.query(Criteria.where("email").is(email)), StudentProfile.class);
            if (student == null && !inviteUnknown) {
                result.notOnPlatform().add(email);
                continue;
            }
            try {
                if (student != null) {
                    addMember(student.getUserId(), student.getName(), email, id, ACTIVE);
                    result.added().add(email);
                } else {
                    invite(email, id);
                    result.invited().add(email);
                }
            } catch (ApiException e) {
                ("ALREADY_MEMBER".equals(e.getCode()) ? result.alreadyInBatch() : result.noSeat()).add(email);
            }
        }
        return result;
    }

    private void invite(String email, String batchId) {
        if (mongo.exists(inviteQuery(batchId, email), BatchInvite.class)) {
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
        takeSeat(batchId, ACTIVE);
        BatchInvite invite = new BatchInvite();
        invite.setBatchId(batchId);
        invite.setEmail(email);
        try {
            mongo.insert(invite);
        } catch (DuplicateKeyException invitedInParallel) {
            changeCount(batchId);
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
    }

    public List<BatchInvite> invites(String id) {
        return mongo.find(Query.query(Criteria.where("batchId").is(id)).with(Sort.by("email")), BatchInvite.class);
    }

    public void removeInvite(String id, String inviteId) {
        if (mongo.findAndRemove(Query.query(Criteria.where("id").is(inviteId).and("batchId").is(id)), BatchInvite.class) == null) {
            throw ApiException.notFound("INVITE_NOT_FOUND", "Invite not found");
        }
        changeCount(id);
    }

    /** The auth service only signs in owners of an address, so the email of the token is proof enough. */
    public void acceptInvites(AuthUser user) {
        if (user.email() != null) {
            mongo.find(Query.query(Criteria.where("email").is(normalize(user.email()))), BatchInvite.class)
                    .forEach(invite -> accept(invite, user.id(), user.name()));
        }
    }

    /** The seat was already taken by the invite. */
    private void accept(BatchInvite invite, String userId, String name) {
        try {
            insertMember(invite.getBatchId(), userId, name, invite.getEmail());
        } catch (DuplicateKeyException acceptedInParallel) {
            // the member exists, only the invite has to go
        }
        if (mongo.remove(invite).getDeletedCount() == 1) {
            activities.record(userId, ActivityType.BATCH_JOINED, "Joined batch " + require(invite.getBatchId()).getName(), invite.getBatchId());
        }
    }

    // ---- members --------------------------------------------------------------------------------------

    private BatchView addMember(String userId, String name, String email, String id, List<Batch.Status> allowed) {
        require(id);
        if (isMember(userId, id)) {
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
        BatchInvite invite = email == null ? null : mongo.findOne(inviteQuery(id, normalize(email)), BatchInvite.class);
        if (invite != null) {
            accept(invite, userId, name);
            return view(require(id), true);
        }
        Batch joined = takeSeat(id, allowed);
        try {
            insertMember(id, userId, name, email);
        } catch (DuplicateKeyException joinedInParallel) {
            changeCount(id);
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
        activities.record(userId, ActivityType.BATCH_JOINED, "Joined batch " + joined.getName(), id);
        return view(joined, true);
    }

    private Batch takeSeat(String id, List<Batch.Status> allowed) {
        Batch batch = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").in(allowed)
                        .and("memberCount").lt(require(id).getCapacity())), new Update().inc("memberCount", 1),
                FindAndModifyOptions.options().returnNew(true), Batch.class);
        if (batch == null) {
            throw ApiException.conflict("BATCH_NOT_OPEN", "This batch is full or closed");
        }
        return batch;
    }

    private void insertMember(String batchId, String userId, String name, String email) {
        BatchMember member = new BatchMember();
        member.setBatchId(batchId);
        member.setUserId(userId);
        member.setName(name);
        member.setEmail(email);
        mongo.insert(member);
    }

    private static Query inviteQuery(String batchId, String email) {
        return Query.query(Criteria.where("batchId").is(batchId).and("email").is(email));
    }

    private static String normalize(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    public void leave(String userId, String id) {
        if (mongo.findAndRemove(Query.query(Criteria.where("batchId").is(id).and("userId").is(userId)), BatchMember.class) == null) {
            throw ApiException.notFound("NOT_A_MEMBER", "Not in this batch");
        }
        changeCount(id);
    }

    /** One batch per request, also when the approval is repeated. */
    public Batch createFromRequest(Batch batch, String requestId, String userId, String name, String email) {
        batch.setRequestId(requestId);
        batch.setRequestedBy(userId);
        try {
            batch = mongo.insert(batch);
        } catch (DuplicateKeyException alreadyCreated) {
            batch = mongo.findOne(Query.query(Criteria.where("requestId").is(requestId)), Batch.class);
        }
        if (!isMember(userId, batch.getId())) {
            join(userId, name, email, batch.getId());
        }
        return batch;
    }

    private void changeCount(String id) {
        mongo.updateFirst(Query.query(Criteria.where("id").is(id).and("memberCount").gt(0)), new Update().inc("memberCount", -1), Batch.class);
    }

    public boolean isMember(String userId, String batchId) {
        return mongo.exists(Query.query(Criteria.where("batchId").is(batchId).and("userId").is(userId)), BatchMember.class);
    }

    private Batch require(String id) {
        Batch batch = mongo.findById(id, Batch.class);
        if (batch == null) {
            throw ApiException.notFound("BATCH_NOT_FOUND", "Batch not found");
        }
        return batch;
    }

    private BatchView view(Batch b, boolean member) {
        return new BatchView(b.getId(), b.getName(), b.getDescription(), b.getCategoryCode(), b.getTrackCode(), mentors.nameOf(b.getMentorId()),
                b.getStartDate(), b.getEndDate(), b.getSchedule(), b.getCapacity(), b.getMemberCount(), b.getStatus(), member,
                member ? b.getMeetingUrl() : null);
    }
}
