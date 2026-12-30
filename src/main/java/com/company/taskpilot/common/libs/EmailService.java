package com.company.taskpilot.common.libs;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Sends transactional emails via SMTP when configured, or logs in local dev when unconfigured. */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

  private final ObjectProvider<JavaMailSender> mailSenderProvider;

  @Value("${spring.mail.host:}")
  private String mailHost;

  @Value("${app.mail.from:no-reply@taskpilot.local}")
  private String fromAddress;

  public void sendEmail(String to, String subject, String body) {
    JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
    if (!StringUtils.hasText(mailHost) || mailSender == null) {
      log.info(
          "SMTP host not configured; skipping email send to={} subject='{}' body='{}'",
          to,
          subject,
          body);
      return;
    }

    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom(fromAddress);
    message.setTo(to);
    message.setSubject(subject);
    message.setText(body);
    mailSender.send(message);
  }
}
