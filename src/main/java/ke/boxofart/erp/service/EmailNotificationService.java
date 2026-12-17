package ke.boxofart.erp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final JavaMailSender mailSender;

    @Value("${boxofart.security.email.from-address:security@boxofart.ac.ke}")
    private String fromAddress;

    @Value("${boxofart.security.email.sender-name:BOX OF ART ERP Security}")
    private String senderName;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends an alert notification to the HOD when the departmental password is reset by a developer.
     */
    public boolean sendPasswordResetNotification(String recipientEmail, String hodName, String departmentName, String developerUsername) {
        String subject = "SECURITY ALERT: Password Reset for " + departmentName + " Department";
        String body = "Dear " + hodName + ",\n\n"
                + "Notice: The departmental password for the " + departmentName + " Department has been updated.\n\n"
                + "Action Details:\n"
                + " • Performed By: Authorized Developer (" + developerUsername + ")\n"
                + " • Department: " + departmentName + "\n"
                + " • Status: Active\n\n"
                + "The updated credentials have been provisioned through the secure developer administration portal.\n"
                + "Please coordinate with authorized department personnel to ensure secure continuity.\n\n"
                + "BOX OF ART ERP Enterprise Security\n"
                + "Republic of Kenya";

        return dispatchEmail(recipientEmail, subject, body, "Password Reset Alert");
    }

    public boolean sendDepartmentPasswordChangeNotification(String recipientEmail, String hodName, String departmentName) {
        String subject = "SECURITY ALERT: Password Changed for " + departmentName + " Department";
        String body = "Dear " + hodName + ",\n\n"
                + "The departmental password for the " + departmentName + " Department was changed from the ICT dashboard.\n\n"
                + "If you did not authorize this change, contact your system administrator immediately.\n\n"
                + "BOX OF ART ERP Enterprise Security\n"
                + "Republic of Kenya";

        return dispatchEmail(recipientEmail, subject, body, "Department Password Change Alert");
    }

    public boolean sendUserEmail(String recipientEmail, String subject, String body) {
        return dispatchEmail(recipientEmail, subject, body, "Website Reply");
    }

    private boolean dispatchEmail(String recipientEmail, String subject, String body, String contextLabel) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(senderName + " <" + fromAddress + ">");
            message.setTo(recipientEmail);
            message.setSubject(subject);
            message.setText(body);

            mailSender.send(message);
            log.info("[EMAIL SENT] Successfully dispatched {} to <{}>", contextLabel, recipientEmail);
            return true;
        } catch (Exception e) {
            // Development and offline fallback banner: prints clearly in the console so testing proceeds seamlessly
            log.warn("[EMAIL FALLBACK] Mail delivery to <{}> encountered: {}. Displaying notification banner in console.",
                    recipientEmail, e.getMessage());

            System.out.println("\n" + "=".repeat(75));
            System.out.println("  [BOX OF ART ERP EMAIL NOTIFICATION - CONSOLE FALLBACK]");
            System.out.println("  To:      " + recipientEmail);
            System.out.println("  Subject: " + subject);
            System.out.println("  Context: " + contextLabel);
            System.out.println("-".repeat(75));
            System.out.println(body);
            System.out.println("=".repeat(75) + "\n");

            return false;
        }
    }
}

