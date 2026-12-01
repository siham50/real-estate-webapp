package com.realestate.backend.service;

import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.mockito.ArgumentCaptor;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationEmailTemplateTest {
    @Test void preservesNotificationTextAndEscapesHtml() throws Exception {
        JavaMailSender sender = mock(JavaMailSender.class);
        when(sender.createMimeMessage()).thenAnswer(call -> new JavaMailSenderImpl().createMimeMessage());
        @SuppressWarnings("unchecked")
        ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(provider.getObject()).thenReturn(sender);
        var service = new RegistrationEmailService(provider, "urbanet@example.test", "smtp.example.test");
        service.sendNotification("client@example.test", "Votre visite <script>test</script>");
        var captured = ArgumentCaptor.forClass(MimeMessage.class);
        verify(sender).send(captured.capture());
        var message = captured.getValue();
        assertEquals("client@example.test", message.getAllRecipients()[0].toString());
        var output = new ByteArrayOutputStream();
        message.writeTo(output);
        String content = output.toString(StandardCharsets.UTF_8);
        assertTrue(content.contains("Votre visite <script>test</script>"));
        assertTrue(content.contains("Votre visite &lt;script&gt;test&lt;/script&gt;"));
        assertTrue(content.contains("cid:urbanet"));
    }
}
