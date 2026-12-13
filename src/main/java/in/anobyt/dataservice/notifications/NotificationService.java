package in.anobyt.dataservice.notifications;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Stores the in-app notification and publishes it. Delivery channels (e-mail ...) listen to the event. */
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final MongoTemplate mongo;
    private final ApplicationEventPublisher events;

    public void send(String userId, NotificationType type, String title, String message, String referenceId) {
        sendOnce(null, userId, type, title, message, referenceId);
    }

    /** Does nothing when a notification with the same key was already sent. */
    public void sendOnce(String dedupeKey, String userId, NotificationType type, String title, String message,
                         String referenceId) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setReferenceId(referenceId);
        notification.setDedupeKey(dedupeKey);
        try {
            events.publishEvent(mongo.insert(notification));
        } catch (DuplicateKeyException alreadySent) {
            // Expected when a reminder job overlaps its previous run.
        }
    }

    public PageResponse<Notification> list(String userId, boolean unreadOnly, int page, int size) {
        Criteria criteria = Criteria.where("userId").is(userId);
        if (unreadOnly) {
            criteria.and("read").is(false);
        }
        return PageResponse.find(mongo, Query.query(criteria), Notification.class, page, size,
                Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    public long unreadCount(String userId) {
        return mongo.count(Query.query(Criteria.where("userId").is(userId).and("read").is(false)), Notification.class);
    }

    public void markRead(String userId, String id) {
        var result = mongo.updateFirst(Query.query(Criteria.where("id").is(id).and("userId").is(userId)),
                new Update().set("read", true).set("readAt", Instant.now()), Notification.class);
        if (result.getMatchedCount() == 0) {
            throw ApiException.notFound("NOTIFICATION_NOT_FOUND", "Notification not found");
        }
    }

    public void markAllRead(String userId) {
        mongo.updateMulti(Query.query(Criteria.where("userId").is(userId).and("read").is(false)),
                new Update().set("read", true).set("readAt", Instant.now()), Notification.class);
    }
}
