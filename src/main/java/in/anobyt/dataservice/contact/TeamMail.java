package in.anobyt.dataservice.contact;

import in.anobyt.dataservice.config.AppProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * E-mails the Anobyt team (app.mail.team-to) about everything people send from the website: workshop bookings,
 * sessions, questions and account requests. Separate from the student notifications (app.mail.enabled), so the team
 * can get mail while students don't. Reply-To is the sender, so answering the mail answers them. Never throws.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TeamMail {

    private final ObjectProvider<JavaMailSender> mailSender;
    private final AppProperties props;

    /** {@code fields}: label to value, in order; empty values are left out. Returns whether the mail was sent. */
    public boolean send(String subject, Map<String, String> fields, String message, String replyTo, String replyName) {
        AppProperties.Mail mail = props.mail();
        JavaMailSender sender = mailSender.getIfAvailable();
        if (!mail.teamEnabled() || sender == null || mail.teamTo() == null || mail.teamTo().isBlank()) {
            return false;
        }
        try {
            var mime = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, "UTF-8");
            helper.setFrom(mail.from(), mail.fromName());
            helper.setTo(mail.teamTo().split("\\s*,\\s*"));
            if (replyTo != null && !replyTo.isBlank()) {
                helper.setReplyTo(replyTo, replyName == null ? replyTo : replyName);
            }
            helper.setSubject("[Anobyt] " + subject);
            helper.setText(body(fields, message));
            mime.setHeader("Auto-Submitted", "auto-generated");
            sender.send(mime);
            return true;
        } catch (Exception e) {
            log.error("Could not e-mail the team about: {}", subject, e);
            return false;
        }
    }

    static String body(Map<String, String> fields, String message) {
        StringBuilder text = new StringBuilder();
        fields.forEach((label, value) -> {
            if (value != null && !value.isBlank()) {
                text.append(label).append(": ").append(value.strip()).append('\n');
            }
        });
        if (message != null && !message.isBlank()) {
            text.append('\n').append(message.strip()).append('\n');
        }
        text.append("\nSent from anobyt.in. Reply to this mail to answer them.");
        return text.toString();
    }
}
