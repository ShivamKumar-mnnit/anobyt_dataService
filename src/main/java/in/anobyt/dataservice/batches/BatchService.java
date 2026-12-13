package in.anobyt.dataservice.batches;

import in.anobyt.dataservice.activity.ActivityService;
import in.anobyt.dataservice.activity.ActivityType;
import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.mentors.MentorService;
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

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BatchService {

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

    /** By an administrator; also works while the batch is closed for students who want to join by themselves. */
    public BatchView addStudent(String userId, String id) {
        StudentProfile student = mongo.findOne(Query.query(Criteria.where("userId").is(userId)), StudentProfile.class);
        if (student == null) {
            throw ApiException.notFound("STUDENT_NOT_FOUND", "Student not found");
        }
        return addMember(userId, student.getName(), student.getEmail(), id, List.of(Batch.Status.OPEN, Batch.Status.CLOSED));
    }

    private BatchView addMember(String userId, String name, String email, String id, List<Batch.Status> allowed) {
        Batch batch = require(id);
        if (isMember(userId, id)) {
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
        Batch joined = mongo.findAndModify(Query.query(Criteria.where("id").is(id).and("status").in(allowed)
                        .and("memberCount").lt(batch.getCapacity())), new Update().inc("memberCount", 1),
                FindAndModifyOptions.options().returnNew(true), Batch.class);
        if (joined == null) {
            throw ApiException.conflict("BATCH_NOT_OPEN", "This batch is full or closed");
        }
        BatchMember member = new BatchMember();
        member.setBatchId(id);
        member.setUserId(userId);
        member.setName(name);
        member.setEmail(email);
        try {
            mongo.insert(member);
        } catch (DuplicateKeyException joinedInParallel) {
            changeCount(id);
            throw ApiException.conflict("ALREADY_MEMBER", "Already in this batch");
        }
        activities.record(userId, ActivityType.BATCH_JOINED, "Joined batch " + batch.getName(), id);
        return view(joined, true);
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
