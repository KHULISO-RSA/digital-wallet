package com.maneba.auth.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

@Service
@AllArgsConstructor
public class VerifyEmailService {
    private final JavaMailSender mailSender;
    private final TemplateEngine templateEngine;


    public void verifyEmail(String destination, String subject, String url){
        try{
            Context context = new Context();
            context.setVariable("name", destination);
            context.setVariable("verificationUrl", url);

            String htmlContent = templateEngine.process("email", context);
            MimeMessage mimeMessage =  mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");

            helper.setTo(destination);
            helper.setSubject(subject);
            helper.setText(htmlContent, true);

            mailSender.send(mimeMessage);
        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }



    }

    public void requestPasswordMail(String destination, String subject, String url){
        try{
            Context context = new Context();
            context.setVariable("name", destination);
            context.setVariable("resetUrl", url);

            String htmlTemplate = templateEngine.process("password-reset", context);
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, "UTF-8");
            helper.setTo(destination);
            helper.setSubject(subject);
            helper.setText(htmlTemplate, true);

            mailSender.send(mimeMessage);

        } catch (MessagingException e) {
            throw new RuntimeException(e);
        }
    }
}
