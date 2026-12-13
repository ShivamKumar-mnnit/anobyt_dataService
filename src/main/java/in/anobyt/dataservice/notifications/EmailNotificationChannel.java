package in.anobyt.dataservice.notifications;

import in.anobyt.dataservice.config.AppProperties;
import in.anobyt.dataservice.student.StudentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/** Delivers stored notifications by e-mail. Runs asynchronously; a mail failure never affects business logic. */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.mail.enabled", havingValue = "true")
@RequiredArgsConstructor
public class EmailNotificationChannel {

    private final JavaMailSender mailSender;
    private final StudentService studentService;
    private final AppProperties props;

    @Async
    @EventListener
    public void deliver(Notification notification) {
        studentService.find(notification.getUserId())
                .filter(student -> student.getEmail() != null)
                .ifPresent(student -> {
                    try {
                        var message = mailSender.createMimeMessage();
                        MimeMessageHelper helper = new MimeMessageHelper(message, "UTF-8");
                        helper.setFrom(props.mail().from(), props.mail().fromName());
                        helper.setTo(student.getEmail());
                        helper.setSubject(notification.getTitle());
                        helper.setText("Hi " + (student.getName() == null ? "there" : student.getName()) + ",\n\n"
                                + notification.getMessage()
                                + "\n\nTeam Anobyt\nThis is an automated message, please do not reply.");
                        message.setHeader("Auto-Submitted", "auto-generated");
                        mailSender.send(message);
                    } catch (Exception e) {
                        log.error("Could not e-mail notification {}", notification.getId(), e);
                    }
                });
    }
}
