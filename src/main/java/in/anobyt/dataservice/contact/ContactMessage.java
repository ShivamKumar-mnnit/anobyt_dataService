package in.anobyt.dataservice.contact;

import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Something sent from a website form: a workshop booking, a session, a question. Kept even when the mail fails. */
@Getter
@Setter
@Document("contact_messages")
@CompoundIndex(def = "{'ip': 1, 'createdAt': -1}")
@CompoundIndex(def = "{'createdAt': -1}")
public class ContactMessage {

    @Id
    private String id;
    /** What the form was for, such as school, college, govt, booking, interview, question. */
    private String kind;
    private String subject;
    private String name;
    private String email;
    private String phone;
    /** The other form fields, label to value, in the order of the form. */
    private Map<String, String> fields = new LinkedHashMap<>();
    private String message;
    /** The signed-in account that sent it, if any. */
    private String userId;
    private String ip;
    private boolean emailed;
    private Instant createdAt;
}
