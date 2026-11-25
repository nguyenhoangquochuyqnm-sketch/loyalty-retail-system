package vn.edu.uit.loyalty.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import vn.edu.uit.loyalty.config.ApplicationProperties;

/**
 * Service for sending emails asynchronously.
 * <p>
 * We use the {@link Async} annotation to send emails asynchronously.
 */
@Service
public class MailService {

    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);

    @Autowired
    private ApplicationProperties applicationProperties;

    @Autowired
    private JavaMailSender javaMailSender;

    @Async
    public void sendEmail(String to, String subject, String content, boolean isMultipart, boolean isHtml) {
        sendEmailSync(to, subject, content, isMultipart, isHtml);
    }

    private void sendEmailSync(String to, String subject, String content, boolean isMultipart, boolean isHtml) {
        LOG.debug(
            "Send email[multipart '{}' and html '{}'] to '{}' with subject '{}' and content={}",
            isMultipart,
            isHtml,
            to,
            subject,
            content
        );

        // Prepare message using a Spring helper
        MimeMessage mimeMessage = javaMailSender.createMimeMessage();
        try {
            MimeMessageHelper message = new MimeMessageHelper(mimeMessage, isMultipart, StandardCharsets.UTF_8.name());
            message.setTo(to);
            message.setFrom(applicationProperties.getMail().getFrom());
            message.setSubject(subject);
            message.setText(content, isHtml);
            javaMailSender.send(mimeMessage);
            LOG.debug("Sent email to User '{}'", to);
        } catch (MailException | MessagingException e) {
            LOG.warn("Email could not be sent to user '{}'", to, e);
        }
    }

    @Async
    public void sendOtpEmail(String to, String name, String otpCode) {
        LOG.debug("Sending OTP email to '{}'", to);
        String subject = "Your Verification Code";
        String content = """
        <p>Dear %s,</p>
        <p>Your verification code is: <strong style="font-size: 20px; letter-spacing: 2px;">%s</strong></p>
        <p>This code will expire in 5 minutes.</p>
        <p>If you did not request this code, please ignore this email.</p>
        """.formatted(name != null ? name : "Customer", otpCode);
        sendEmail(to, subject, content, false, true);
    }

    @Async
    public void sendStaffCredentialsEmail(String to, String name, String roleName, String rawPassword) {
        LOG.debug("Sending staff credentials email to '{}'", to);
        String safeName = name != null ? HtmlUtils.htmlEscape(name) : "Staff";
        String safeRole = roleName != null ? HtmlUtils.htmlEscape(roleName) : "Staff";
        String safeEmail = HtmlUtils.htmlEscape(to);
        String safePassword = HtmlUtils.htmlEscape(rawPassword);
        String subject = "Your Staff Account Credentials";
        String content = """
        <p>Dear %s,</p>
        <p>Your %s account has been created.</p>
        <p>Email: <strong>%s</strong><br/>Temporary Password: <strong>%s</strong></p>
        <p>Please sign in and change your password as soon as possible.</p>
        """.formatted(safeName, safeRole, safeEmail, safePassword);
        sendEmail(to, subject, content, false, true);
    }
}
