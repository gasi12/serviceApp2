package com.example.serviceApp;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;

import static org.antlr.v4.runtime.misc.Utils.readFile;


@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl {
    @Value("classpath:mail.html")
    private Resource res;
    private final JavaMailSender emailSender;

    public void sendEmail(String toEmail, String subject, String body)  {
        MimeMessage message = emailSender.createMimeMessage();
        try {
            message.setFrom("trelesrele123@gmail.com");
            message.setRecipients(MimeMessage.RecipientType.TO, toEmail);
            message.setSubject(subject);
            String htmlTemplate = ResourceReader.asString(res);
            message.setContent(htmlTemplate,"text/html; charset=utf-8");

        } catch (Exception e) {
            log.info(e.toString());
            throw new RuntimeException(e);
        }

     emailSender.send(message);

    }
}
 class ResourceReader {
    public static String asString(Resource resource) {
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            return FileCopyUtils.copyToString(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}