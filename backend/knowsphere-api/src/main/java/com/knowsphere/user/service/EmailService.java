package com.knowsphere.user.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String senderEmail;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendPasswordResetEmail(
            String recipientEmail,
            String resetToken) {

        String resetLink =
                frontendUrl + "/reset-password?token=" + resetToken;

        try {

            MimeMessage message =
                    mailSender.createMimeMessage();

            MimeMessageHelper helper =
                    new MimeMessageHelper(
                            message,
                            true,
                            "UTF-8"
                    );

            helper.setFrom(senderEmail);
            helper.setTo(recipientEmail);

            helper.setSubject(
                    "Reset your KnowSphere password"
            );

            String htmlContent = """
                    <div style="
                        font-family: Arial, sans-serif;
                        background: #f7f8fc;
                        padding: 40px 20px;
                    ">

                        <div style="
                            max-width: 560px;
                            margin: auto;
                            background: white;
                            border-radius: 16px;
                            padding: 35px;
                            border: 1px solid #e7e8ef;
                        ">

                            <h2 style="
                                color: #252b3c;
                                margin-bottom: 10px;
                            ">
                                Reset your KnowSphere password
                            </h2>

                            <p style="
                                color: #687083;
                                line-height: 1.7;
                            ">
                                We received a request to reset the password
                                for your KnowSphere account.
                            </p>

                            <p style="
                                color: #687083;
                                line-height: 1.7;
                            ">
                                Click the button below to create a new password.
                            </p>

                            <div style="
                                margin: 30px 0;
                            ">

                                <a href="%s"
                                   style="
                                   display: inline-block;
                                   padding: 13px 22px;
                                   background: #5e5ed3;
                                   color: white;
                                   text-decoration: none;
                                   border-radius: 9px;
                                   font-weight: bold;
                                   ">
                                    Reset Password
                                </a>

                            </div>

                            <p style="
                                color: #858b9b;
                                font-size: 13px;
                                line-height: 1.6;
                            ">
                                This link will expire in 15 minutes
                                and can only be used once.
                            </p>

                            <p style="
                                color: #858b9b;
                                font-size: 12px;
                                line-height: 1.6;
                            ">
                                If you did not request a password reset,
                                you can safely ignore this email.
                            </p>

                            <hr style="
                                border: 0;
                                border-top: 1px solid #eceef3;
                                margin: 25px 0;
                            ">

                            <p style="
                                color: #a0a5b3;
                                font-size: 11px;
                            ">
                                KnowSphere AI
                            </p>

                        </div>

                    </div>
                    """.formatted(resetLink);

            helper.setText(htmlContent, true);

            mailSender.send(message);

        } catch (MessagingException exception) {

            throw new RuntimeException(
                    "Unable to send password reset email",
                    exception
            );
        }
    }
}