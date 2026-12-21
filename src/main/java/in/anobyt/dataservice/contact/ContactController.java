package in.anobyt.dataservice.contact;

import in.anobyt.dataservice.common.PageResponse;
import in.anobyt.dataservice.exception.ApiException;
import in.anobyt.dataservice.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The website's forms (workshop bookings, sessions, questions) send here. Every message is stored and e-mailed to the
 * team. Open without signing in, so it is limited per address; the hidden {@code website} field catches simple bots.
 * Signed-in people send to {@code /signed-in}: public endpoints ignore the token, and this links the message to them.
 */
@Tag(name = "Contact")
@RestController
@RequiredArgsConstructor
public class ContactController {

    static final int PER_HOUR_ANONYMOUS = 5;
    static final int PER_HOUR_SIGNED_IN = 15;
    private static final int MAX_FIELDS = 30;

    private final MongoTemplate mongo;
    private final TeamMail teamMail;

    public record ContactRequest(@NotBlank @Pattern(regexp = "[a-z0-9_-]{1,40}") String kind,
                                 @NotBlank @Size(max = 150) String subject,
                                 @NotBlank @Size(max = 100) String name,
                                 @Email @Size(max = 200) String email,
                                 @Size(max = 30) String phone,
                                 Map<@Size(max = 60) String, @Size(max = 2000) String> fields,
                                 @Size(max = 4000) String message,
                                 /* Hidden in the form; people leave it empty. */ @Size(max = 200) String website) {
    }

    public record Sent(String id, boolean emailed) {
    }

    @Operation(summary = "Send a form to the Anobyt team without signing in; it is saved and e-mailed")
    @PostMapping("/api/v1/contact")
    @ResponseStatus(HttpStatus.CREATED)
    public Sent send(@Valid @RequestBody ContactRequest r, HttpServletRequest http) {
        return send(null, r, http);
    }

    @Operation(summary = "Send a form to the Anobyt team as the signed-in user")
    @PostMapping("/api/v1/contact/signed-in")
    @ResponseStatus(HttpStatus.CREATED)
    public Sent sendSignedIn(AuthUser user, @Valid @RequestBody ContactRequest r, HttpServletRequest http) {
        return send(user, r, http);
    }

    private Sent send(AuthUser user, ContactRequest r, HttpServletRequest http) {
        if (r.website() != null && !r.website().isBlank()) {
            return new Sent("ok", true); // a bot filled the hidden field: nothing is stored or sent
        }
        if (r.fields() != null && r.fields().size() > MAX_FIELDS) {
            throw ApiException.badRequest("TOO_MANY_FIELDS", "Too many form fields");
        }
        String email = user != null && user.email() != null ? user.email() : blankToNull(r.email());
        if (email == null) {
            throw ApiException.badRequest("EMAIL_REQUIRED", "Please give your e-mail address so we can reply");
        }
        String ip = http.getRemoteAddr();
        Instant hourAgo = Instant.now().minus(Duration.ofHours(1));
        Criteria who = user != null ? Criteria.where("userId").is(user.id()) : Criteria.where("ip").is(ip);
        long recent = mongo.count(Query.query(who.and("createdAt").gt(hourAgo)), ContactMessage.class);
        if (recent >= (user != null ? PER_HOUR_SIGNED_IN : PER_HOUR_ANONYMOUS)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_MESSAGES", "You have sent several messages already. Please wait a while");
        }

        ContactMessage m = new ContactMessage();
        m.setKind(r.kind());
        m.setSubject(r.subject().strip());
        m.setName(r.name().strip());
        m.setEmail(email);
        m.setPhone(blankToNull(r.phone()));
        Map<String, String> fields = new LinkedHashMap<>();
        if (r.fields() != null) {
            r.fields().forEach((k, v) -> {
                if (k != null && !k.isBlank() && v != null && !v.isBlank()) {
                    fields.put(k.strip(), v.strip());
                }
            });
        }
        m.setFields(fields);
        m.setMessage(blankToNull(r.message()));
        m.setUserId(user != null ? user.id() : null);
        m.setIp(ip);
        m.setCreatedAt(Instant.now());
        m = mongo.insert(m);

        Map<String, String> lines = new LinkedHashMap<>();
        lines.put("Name", m.getName());
        lines.put("E-mail", m.getEmail());
        lines.put("Phone", m.getPhone());
        lines.put("Signed in", user != null ? "yes" : "no");
        lines.putAll(fields);
        boolean emailed = teamMail.send(m.getSubject() + " - " + m.getName(), lines, m.getMessage(), m.getEmail(), m.getName());
        if (emailed) {
            mongo.updateFirst(Query.query(Criteria.where("id").is(m.getId())), new org.springframework.data.mongodb.core.query.Update().set("emailed", true),
                    ContactMessage.class);
        }
        return new Sent(m.getId(), emailed);
    }

    @Operation(summary = "Everything sent from the website forms, newest first")
    @GetMapping("/api/v1/admin/contact-messages")
    public PageResponse<ContactMessage> list(@RequestParam(required = false) String kind, @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "20") int size) {
        Query query = new Query();
        if (kind != null && !kind.isBlank()) {
            query.addCriteria(Criteria.where("kind").is(kind));
        }
        return PageResponse.find(mongo, query, ContactMessage.class, page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }
}
