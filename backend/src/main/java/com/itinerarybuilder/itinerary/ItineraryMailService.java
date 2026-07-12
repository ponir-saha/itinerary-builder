package com.itinerarybuilder.itinerary;

import jakarta.mail.internet.MimeMessage;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class ItineraryMailService {
    private final JavaMailSender mailSender;
    private final EmailLogRepository emailLogs;
    private final PdfService pdfService;
    private final String fromAddress;

    public ItineraryMailService(
            JavaMailSender mailSender,
            EmailLogRepository emailLogs,
            PdfService pdfService,
            @Value("${app.mail.from}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.emailLogs = emailLogs;
        this.pdfService = pdfService;
        this.fromAddress = fromAddress;
    }

    @Transactional
    public List<ItineraryDtos.EmailLogResponse> send(ItineraryVersion version, ItineraryDtos.EmailVersionRequest request) {
        String subject = request.subject() == null || request.subject().isBlank()
                ? version.getItinerary().getTitle() + " itinerary v" + version.getVersionNumber()
                : request.subject();
        String message = request.message() == null || request.message().isBlank()
                ? "Please find the attached itinerary."
                : request.message();
        byte[] pdf = pdfService.itineraryPdf(version);
        return request.recipients().stream()
                .map(recipient -> sendOne(version, recipient, subject, message, pdf))
                .map(ItineraryDtos.EmailLogResponse::from)
                .toList();
    }

    public List<ItineraryDtos.EmailLogResponse> logs(Long itineraryId) {
        return emailLogs.findByItineraryVersionItineraryIdOrderBySentAtDesc(itineraryId).stream()
                .map(ItineraryDtos.EmailLogResponse::from)
                .toList();
    }

    private EmailLog sendOne(ItineraryVersion version, String recipient, String subject, String message, byte[] pdf) {
        EmailLog log = new EmailLog();
        log.setItineraryVersion(version);
        log.setRecipient(recipient);
        log.setSubject(subject);
        try {
            MimeMessage mime = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true);
            helper.setFrom(fromAddress);
            helper.setTo(recipient);
            helper.setSubject(subject);
            helper.setText(message);
            helper.addAttachment("itinerary-v" + version.getVersionNumber() + ".pdf", new ByteArrayResource(pdf));
            mailSender.send(mime);
            log.setStatus(EmailStatus.SENT);
        } catch (Exception ex) {
            log.setStatus(EmailStatus.FAILED);
            log.setErrorMessage(ex.getMessage());
        }
        return emailLogs.save(log);
    }
}
