package com.realestate.backend.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.core.io.ClassPathResource;
import jakarta.mail.MessagingException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class RegistrationEmailService {
    private final ObjectProvider<JavaMailSender> sender;
    private final String from;
    private final String host;

    public RegistrationEmailService(ObjectProvider<JavaMailSender> sender,
                                    @Value("${urbanet.mail.from}") String from,
                                    @Value("${spring.mail.host:}") String host) {
        this.sender = sender;
        this.from = from;
        this.host = host;
    }

    public boolean configured() {
        return !from.isBlank() && !host.isBlank() && sender.getIfAvailable() != null;
    }

    public void sendCode(String email, String code, String purpose) {
        String action = switch (purpose) {
            case "LOGIN" -> "votre connexion";
            case "LOCAL_PASSWORD", "PASSWORD", "PASSWORD_RESET" -> "la modification de votre mot de passe";
            case "EMAIL_CHANGE" -> "la modification de votre adresse e-mail";
            case "EMAIL_OWNER" -> "la confirmation de votre identité pour modifier votre adresse e-mail";
            default -> "votre inscription";
        };
        send(email, "Code pour " + action, "Saisissez ce code pour confirmer " + action + ".",
                code, "Ce code expire dans 10 minutes. Si vous ne l’avez pas demandé, ignorez cet e-mail.");
    }

    public void passwordChanged(String email) {
        send(email, "Votre mot de passe a été enregistré", "Le mot de passe de votre compte Urbanet a été enregistré.",
                "", "Vos anciennes sessions ont été fermées. Si vous ne reconnaissez pas cette action, contactez l’administration Urbanet.");
    }

    public void emailChanged(String email) {
        send(email, "Votre adresse e-mail a été modifiée",
                "L’adresse e-mail de votre compte Urbanet vient d’être modifiée.",
                "", "Vos anciennes sessions ont été fermées. Si vous ne reconnaissez pas cette action, contactez l’administration Urbanet.");
    }

    private void send(String email, String title, String description, String code, String note) {
        if (!configured()) throw new IllegalStateException("L’envoi des e-mails est indisponible.");
        try {
            var client = sender.getObject();
            var message = client.createMimeMessage();
            var helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(from);
            helper.setTo(email);
            helper.setSubject("Urbanet · " + title);
            String html = """
                    <div style="font-family:Arial,sans-serif;max-width:500px;margin:auto;color:#102342;padding:28px">
                      <img src="cid:urbanet" width="38" alt="" style="vertical-align:middle">
                      <strong style="font-size:26px;vertical-align:middle">Urbanet</strong>
                      <h2>%s</h2><p>%s</p>%s<p>%s</p>
                    </div>
                    """.formatted(title, description, code.isEmpty() ? "" : "<strong style='font-size:30px;letter-spacing:5px'>" + code + "</strong>", note);
            helper.setText("Urbanet\n" + description + "\n" + code + "\n" + note, html);
            helper.addInline("urbanet", new ClassPathResource("urbanet-mail-logo.png"), "image/png");
            client.send(message);
        } catch (MailException | MessagingException e) {
            throw new IllegalStateException("Impossible d’envoyer l’e-mail Urbanet.", e);
        }
    }
}
