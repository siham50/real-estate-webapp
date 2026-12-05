package com.realestate.backend.service;

import com.realestate.backend.dto.ReportDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.entity.Report;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.ReportStatus;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.repository.ReportRepository;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final PropertyRepository propertyRepository;
    private final ResidenceRepository residenceRepository;

    @Transactional
    public ReportDTO createUserReport(Long userId, String reason, String email) {
        User reporter = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("Compte introuvable."));
        User target = userRepository.findById(userId == null ? -1L : userId).filter(u -> u.isActive() && (u.getRole() == Role.CLIENT || u.getRole() == Role.PROFESSIONAL)).orElseThrow(() -> new IllegalArgumentException("Profil introuvable."));
        if (reporter.getId().equals(target.getId())) throw new IllegalArgumentException("Vous ne pouvez pas signaler votre propre profil.");
        if (reason == null || reason.isBlank() || reason.length() > 2000) throw new IllegalArgumentException("Indiquez un motif de 2 000 caractères maximum.");
        Report saved = reportRepository.save(Report.builder().reporter(reporter).reportedUser(target).reason(reason.trim()).status(ReportStatus.PENDING).build());
        notificationService.createNotification(target, "Votre profil a fait l’objet d’un signalement. L’équipe Urbanet va l’examiner.", "ACCOUNT");
        try { for (User admin : userRepository.findByRole(Role.ADMIN)) notificationService.createNotification(admin.getId(), "Nouveau signalement de profil", "REPORT"); } catch (RuntimeException ignored) { }
        return DtoMapper.toReportDTO(saved);
    }

    @Transactional
    public ReportDTO createListingReport(ReportDTO dto, String email) {
        if (dto == null || (dto.getPropertyId() == null) == (dto.getResidenceId() == null))
            throw new IllegalArgumentException("Une annonce est requise.");
        User reporter = userRepository.findByEmail(email).orElseThrow();
        User owner;
        String title;
        if (dto.getPropertyId() != null) {
            var property = propertyRepository.findById(dto.getPropertyId()).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
            owner = property.getOwner();
            title = property.getTitle();
        } else {
            var residence = residenceRepository.findById(dto.getResidenceId()).orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
            owner = residence.getOwner();
            title = residence.getName();
        }
        if (owner == null || owner.getId().equals(reporter.getId()))
            throw new IllegalArgumentException("Vous ne pouvez pas signaler votre propre annonce.");
        if (dto.getReason() == null || dto.getReason().isBlank())
            throw new IllegalArgumentException("Le motif du signalement est obligatoire.");
        Report report = Report.builder().reporter(reporter).reportedUser(owner).reason(dto.getReason().trim())
                .propertyId(dto.getPropertyId()).residenceId(dto.getResidenceId()).listingTitle(title)
                .status(ReportStatus.PENDING).build();
        Report saved = reportRepository.save(report);
        String listingType = dto.getResidenceId() != null ? "résidence" : "bien";
        notificationService.createNotification(owner, "Votre annonce de " + listingType + " « " + title + " » a fait l’objet d’un signalement. L’équipe Urbanet va l’examiner.", dto.getResidenceId() != null ? "RESIDENCE" : "PROPERTY");
        try {
            for (User admin : userRepository.findByRole(Role.ADMIN)) {
                notificationService.createNotification(admin.getId(), "Nouveau signalement : " + title, "REPORT");
            }
        } catch (RuntimeException ignored) {
            // Le signalement est déjà enregistré, même si la notification échoue.
        }
        return DtoMapper.toReportDTO(saved);
    }

    public ReportDTO createReport(ReportDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Les informations de signalement sont requises");
        }
        Long reporterId = dto.getResolvedReporterId();
        Long reportedUserId = dto.getResolvedReportedUserId();
        return processReport(reporterId, reportedUserId, dto.getReason());
    }

    public ReportDTO createReport(Report report) {
        if (report == null) {
            throw new IllegalArgumentException("Les informations de signalement sont requises");
        }
        Long reporterId = report.getResolvedReporterId();
        Long reportedUserId = report.getResolvedReportedUserId();
        return processReport(reporterId, reportedUserId, report.getReason());
    }

    private ReportDTO processReport(Long reporterId, Long reportedUserId, String reason) {
        if (reporterId == null || reportedUserId == null) {
            throw new IllegalArgumentException("Les identifiants de l'auteur (reporter) et de l'utilisateur signalé (reportedUser) sont requis");
        }

        // Règle métier : Pas d'auto-signalement (reporterId != reportedUserId)
        if (Objects.equals(reporterId, reportedUserId)) {
            throw new IllegalArgumentException("Un utilisateur ne peut pas se signaler lui-même");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("Le motif du signalement est obligatoire");
        }

        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new RuntimeException("Utilisateur déclarant introuvable avec l'id : " + reporterId));

        User reportedUser = userRepository.findById(reportedUserId)
                .orElseThrow(() -> new RuntimeException("Utilisateur signalé introuvable avec l'id : " + reportedUserId));

        Report report = Report.builder()
                .reporter(reporter)
                .reportedUser(reportedUser)
                .reason(reason.trim())
                .status(ReportStatus.PENDING)
                .build();

        Report savedReport = reportRepository.save(report);

        // Envoi d'une notification aux Administrateurs
        try {
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            if (admins != null) {
                for (User admin : admins) {
                    notificationService.createNotification(
                            admin.getId(),
                            "Nouveau signalement reçu concernant l'utilisateur " + reportedUser.getEmail() + " : " + reason.trim(),
                            "REPORT"
                    );
                }
            }
        } catch (Exception ignored) {
        }

        return DtoMapper.toReportDTO(savedReport);
    }

    public List<ReportDTO> getAllReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(DtoMapper::toReportDTO)
                .toList();
    }

    public ReportDTO updateReportStatus(Long id, ReportStatus status) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Signalement introuvable avec l'id : " + id));
        report.setStatus(status);
        Report savedReport = reportRepository.save(report);
        return DtoMapper.toReportDTO(savedReport);
    }
}
