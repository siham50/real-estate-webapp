package com.realestate.backend.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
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

    public void sendCode(String email, String code) {
        if (!configured()) throw new IllegalStateException("L’envoi des codes par e-mail est indisponible.");
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("Votre code d’inscription Urbanet");
        message.setText("Saisissez le code " + code + " sur Urbanet pour confirmer votre inscription. "
                + "Il expire dans 10 minutes. Si vous n’avez pas demandé ce code, ignorez cet e-mail.");
        try {
            sender.getObject().send(message);
        } catch (MailException e) {
            throw new IllegalStateException("Le code n’a pas pu être envoyé. Réessayez dans quelques instants.", e);
        }
    }
}
