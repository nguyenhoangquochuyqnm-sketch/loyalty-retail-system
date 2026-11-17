package vn.edu.uit.loyalty.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import tech.jhipster.config.JHipsterProperties;
import vn.edu.uit.loyalty.domain.UserAccount;

/**
 * Service for sending emails asynchronously.
 * <p>
 * We use the {@link Async} annotation to send emails asynchronously.
 */
@Service
public class MailService {

    private static final Logger LOG = LoggerFactory.getLogger(MailService.class);

    private static final String USER = "user";

    private static final String BASE_URL = "baseUrl";

    @Autowired
    private JHipsterProperties jHipsterProperties;

    @Autowired
    private JavaMailSender javaMailSender;

    @Autowired
    private MessageSource messageSource;

    @Autowired
    private SpringTemplateEngine templateEngine;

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
            message.setFrom(jHipsterProperties.getMail().getFrom());
            message.setSubject(subject);
            message.setText(content, isHtml);
            javaMailSender.send(mimeMessage);
            LOG.debug("Sent email to User '{}'", to);
        } catch (MailException | MessagingException e) {
            LOG.warn("Email could not be sent to user '{}'", to, e);
        }
    }

    @Async
    public void sendEmailFromTemplate(UserAccount user, String templateName, String titleKey) {
        sendEmailFromTemplateSync(user, templateName, titleKey);
    }

    private void sendEmailFromTemplateSync(UserAccount user, String templateName, String titleKey) {
        if (user.getEmail() == null) {
            LOG.debug("Email doesn't exist for user '{}'", user.getEmail());
            return;
        }
        Locale locale = Locale.ENGLISH;
        Context context = new Context(locale);
        context.setVariable(USER, user);
        context.setVariable(BASE_URL, jHipsterProperties.getMail().getBaseUrl());
        String content = templateEngine.process(templateName, context);
        String subject = messageSource.getMessage(titleKey, null, locale);
        sendEmailSync(user.getEmail(), subject, content, false, true);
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

    // @Async
    // public void sendActivationEmail(UserAccount user) {
    // LOG.debug("Sending activation email to '{}'", user.getEmail());
    // sendEmailFromTemplateSync(user, "mail/activationEmail",
    // "email.activation.title");
    // }

    // @Async
    // public void sendCreationEmail(UserAccount user) {
    // LOG.debug("Sending creation email to '{}'", user.getEmail());
    // sendEmailFromTemplateSync(user, "mail/creationEmail",
    // "email.activation.title");
    // }

    // @Async
    // public void sendPasswordResetMail(UserAccount user) {
    // LOG.debug("Sending password reset email to '{}'", user.getEmail());
    // sendEmailFromTemplateSync(user, "mail/passwordResetEmail",
    // "email.reset.title");
    // }
}
