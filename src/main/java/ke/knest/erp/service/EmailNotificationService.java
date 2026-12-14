package ke.knest.erp.service;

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

    @Value("${knest.email.from-address:security@knest.ac.ke}")
    private String fromAddress;

    @Value("${knest.email.sender-name:BOX OF ART ERP Security}")
    private String senderName;

    public EmailNotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    /**
     * Sends the 6-digit OTP code to the Head of Department's registered email address.
     */
    public boolean sendOtpEmail(String recipientEmail, String hodName, String departmentName, String otpCode, int expirationMinutes) {
        String subject = "BOX OF ART ERP: Verification Code for " + departmentName + " Department";
        String body = "Dear " + hodName + ",\n\n"
                + "A departmental login has been requested for the " + departmentName + " Department.\n\n"
                + "Your 6-Digit Weekly Verification OTP is:\n\n"
                + "    >>>  " + otpCode + "  <<<\n\n"
                + "Security details:\n"
                + " • This code expires in " + expirationMinutes + " minutes.\n"
                + " • It can only be used once.\n"
                + " • Only share this OTP with authorized staff in your department.\n"
                + " • If you did not initiate or authorize this login, contact IT Security immediately.\n\n"
                + "BOX OF ART ERP Enterprise Security\n"
                + "Republic of Kenya";

        return dispatchEmail(recipientEmail, subject, body, "OTP [Code: " + otpCode + "]");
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

