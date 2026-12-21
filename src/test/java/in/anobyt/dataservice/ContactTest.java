package in.anobyt.dataservice;

import in.anobyt.dataservice.contact.ContactMessage;
import jakarta.mail.Address;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@TestPropertySource(properties = {"app.mail.team-enabled=true", "app.mail.team-to=team@anobyt.in"})
class ContactTest extends ApiTest {

    @MockitoBean
    JavaMailSender mailSender;

    @BeforeEach
    void mail() {
        when(mailSender.createMimeMessage()).thenAnswer(i -> new MimeMessage(Session.getInstance(new Properties())));
        mongo.dropCollection(ContactMessage.class);
        clearInvocations(mailSender);
    }

    private static Map<String, Object> workshop() {
        return body("kind", "school", "subject", "School workshop: Delhi Public School", "name", "Ravi Kumar", "email", "ravi@school.edu",
                "phone", "+91 98765 43210", "fields", body("School", "Delhi Public School", "Students", "120", "Empty", ""),
                "message", "We would like a coding workshop.");
    }

    private MimeMessage sent() throws Exception {
        ArgumentCaptor<MimeMessage> mail = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, atLeastOnce()).send(mail.capture());
        return mail.getValue();
    }

    @Test
    void anyoneCanSendAFormAndTheTeamGetsAMail() throws Exception {
        var answer = post(null, "/api/v1/contact", workshop()).expect(201).body();
        assertThat(answer.path("emailed").asBoolean()).isTrue();

        MimeMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("[Anobyt] School workshop: Delhi Public School - Ravi Kumar");
        assertThat(Arrays.stream(mail.getRecipients(Message.RecipientType.TO)).map(Address::toString)).containsExactly("team@anobyt.in");
        assertThat(mail.getReplyTo()[0].toString()).contains("ravi@school.edu");
        String text = mail.getContent().toString();
        assertThat(text).contains("Phone: +91 98765 43210", "School: Delhi Public School", "Students: 120", "We would like a coding workshop.")
                .doesNotContain("Empty:");

        ContactMessage stored = mongo.findById(answer.path("id").asText(), ContactMessage.class);
        assertThat(stored.isEmailed()).isTrue();
        assertThat(stored.getUserId()).isNull();
        assertThat(get(admin, "/api/v1/admin/contact-messages?kind=school").expect(200).body().at("/items/0/name").asText()).isEqualTo("Ravi Kumar");
        get(student(), "/api/v1/admin/contact-messages").expect(403);
    }

    @Test
    void signedInPeopleNeedNoEmailFieldAndAnonymousPeopleDo() throws Exception {
        Map<String, Object> noEmail = workshop();
        noEmail.remove("email");
        post(null, "/api/v1/contact", noEmail).error(400, "EMAIL_REQUIRED");
        User user = student();
        post(null, "/api/v1/contact/signed-in", noEmail).expect(401);
        post(user, "/api/v1/contact/signed-in", noEmail).expect(201);
        assertThat(sent().getReplyTo()[0].toString()).contains(user.email());
        assertThat(mongo.findOne(Query.query(Criteria.where("userId").is(user.id())), ContactMessage.class)).isNotNull();
    }

    @Test
    void botsAndFloodsAreStopped() {
        Map<String, Object> bot = workshop();
        bot.put("website", "http://spam.example");
        post(null, "/api/v1/contact", bot).expect(201);
        verify(mailSender, never()).send(any(MimeMessage.class));
        assertThat(mongo.count(new Query(), ContactMessage.class)).isZero();

        post(null, "/api/v1/contact", body("kind", "Bad Kind!", "subject", "x", "name", "y", "email", "a@b.co")).expect(400);
        for (int i = 0; i < 5; i++) {
            post(null, "/api/v1/contact", workshop()).expect(201);
        }
        post(null, "/api/v1/contact", workshop()).error(429, "TOO_MANY_MESSAGES");
    }

    @Test
    void accountRequestsAreMailedToo() throws Exception {
        User user = student();
        post(user, "/api/v1/requests", body("type", "OTHER", "title", "Need a new batch", "description", "For 40 students")).expect(201);
        MimeMessage mail = sent();
        assertThat(mail.getSubject()).isEqualTo("[Anobyt] Request: Need a new batch");
        assertThat(mail.getContent().toString()).contains("Type: OTHER", "E-mail: " + user.email(), "For 40 students");
        assertThat(List.of(mail.getReplyTo()).toString()).contains(user.email());
    }
}
