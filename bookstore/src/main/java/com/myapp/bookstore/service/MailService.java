package com.myapp.bookstore.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class MailService {

    @Autowired
    private JavaMailSender mailSender;

    public void sendVerificationEmail(String to, String token) {
        String verificationUrl = "http://localhost:9090/api/confirm?token=" + token;
        String message = "Для подтверждения регистрации в Smart Library перейдите по ссылке:\n" + verificationUrl;

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo(to);
        mailMessage.setSubject("Подтверждение регистрации");
        mailMessage.setText(message);
        mailSender.send(mailMessage);
    }

    // ─── Новый метод: письмо со ссылкой для сброса пароля ─────────────────────
    public void sendPasswordResetEmail(String to, String token) {
        // Vue-роут, куда попадёт пользователь — onMounted подхватит token из query
        String resetUrl = "http://localhost:5173/authorization?token=" + token;
        String message = "Для сброса пароля в Smart Library перейдите по ссылке:\n" + resetUrl +
                "\n\nЕсли вы не запрашивали сброс пароля — проигнорируйте это письмо.";

        SimpleMailMessage mailMessage = new SimpleMailMessage();
        mailMessage.setTo(to);
        mailMessage.setSubject("Сброс пароля — Smart Library");
        mailMessage.setText(message);
        mailSender.send(mailMessage);
    }
}