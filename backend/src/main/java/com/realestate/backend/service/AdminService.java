package com.realestate.backend.service;

import com.realestate.backend.dto.AdminStatsDTO;
import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.ResidenceDTO;
import com.realestate.backend.dto.UserDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.ReportStatus;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;
import com.realestate.backend.entity.ModerationAction;
import com.realestate.backend.dto.ModerationActionDTO;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final ResidenceRepository residenceRepository;
    private final BookingRepository bookingRepository;
    private final ReportRepository reportRepository;
    private final AgencyProfileRepository agencyProfileRepository;
    private final NotificationService notificationService;
    private final ModerationActionRepository moderationActionRepository;

    private void recordAction(String email, String action, String type, Long id, String name, String reason) {
        moderationActionRepository.save(ModerationAction.builder().adminEmail(email).action(action).targetType(type)
                .targetId(id).targetName(name).reason(reason == null ? "" : reason.trim()).createdAt(LocalDateTime.now()).build());
    }

    public List<ModerationActionDTO> getModerationActions() {
        return moderationActionRepository.findAllByOrderByIdDesc().stream()
                .map(a -> new ModerationActionDTO(a.getId(), a.getAction(), a.getTargetType(), a.getTargetId(), a.getTargetName(), a.getReason(), a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public void moderateListing(String type, Long id, String action, String reason, String email) {
        if (!type.equals("property") && !type.equals("residence")) throw new IllegalArgumentException("Type d'annonce invalide.");
        if (!action.equals("hide") && !action.equals("delete")) throw new IllegalArgumentException("Action invalide.");
        if (reason == null || reason.isBlank()) throw new IllegalArgumentException("Le motif est obligatoire.");
        if (type.equals("property")) {
            Property property = propertyRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
            recordAction(email, action.toUpperCase(), "PROPERTY", id, property.getTitle(), reason);
            if (action.equals("hide")) { property.setAvailable(false); propertyRepository.save(property); }
            else propertyRepository.delete(property);
        } else {
            Residence residence = residenceRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
            recordAction(email, action.toUpperCase(), "RESIDENCE", id, residence.getName(), reason);
            if (action.equals("hide")) { residence.setAvailable(false); residenceRepository.save(residence); }
            else hardDeleteResidence(id);
        }
    }

    @Transactional
    public UserDTO changeUserStatus(Long id, boolean active, String reason, String email) {
        if (!active && (reason == null || reason.isBlank())) throw new IllegalArgumentException("Le motif est obligatoire.");
        recordAction(email, active ? "UNBAN" : "BAN", "USER", id, null, reason);
        return updateUserStatus(id, active);
    }

    @Transactional
    public ResidenceDTO toggleResidenceAvailability(Long id, String email) {
        Residence residence = residenceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
        if (residence.isDeleted()) throw new IllegalStateException("Cette résidence est supprimée.");
        if (residence.isAvailable()) throw new IllegalStateException("Un motif est requis pour masquer cette annonce.");
        recordAction(email, "SHOW", "RESIDENCE", id, residence.getName(), null);
        residence.setAvailable(!residence.isAvailable());
        return DtoMapper.toResidenceDTO(residenceRepository.save(residence));
    }

    @Transactional
    public PropertyDTO showProperty(Long id, String email) {
        Property item = propertyRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
        if (item.isDeleted()) throw new IllegalStateException("Ce bien est supprimé.");
        recordAction(email, "SHOW", "PROPERTY", id, item.getTitle(), null);
        item.setAvailable(true);
        return DtoMapper.toPropertyDTO(propertyRepository.save(item));
    }

    @Transactional
    public void hardDeleteResidence(Long id) {
        Residence residence = residenceRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
        var properties = propertyRepository.findByResidenceId(id);
        for (Property property : properties) property.setResidence(null);
        propertyRepository.saveAllAndFlush(properties);
        residence.getProperties().clear();
        residenceRepository.delete(residence);
        residenceRepository.flush();
    }

    public AdminStatsDTO getAdminStats() {
        long totalUsers = userRepository.count();
        long totalProperties = propertyRepository.count();
        long totalBookings = bookingRepository.count();
        long pendingReports = reportRepository.countByStatus(ReportStatus.PENDING);

        return DtoMapper.toAdminStatsDTO(totalUsers, totalProperties, totalBookings, pendingReports);
    }

    public UserDTO updateUserStatus(Long id, boolean isActive) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable avec l'id : " + id));

        if (isActive && Boolean.TRUE.equals(user.getPermanentlyDeleted()))
            throw new IllegalArgumentException("Ce compte supprimé ne peut pas être réactivé.");

        user.setActive(isActive);
        user.setVoluntarilyDeactivated(false);
        User updated = userRepository.save(user);
        return mapUserWithAgencyProfile(updated);
    }

    @Transactional
    public UserDTO verifyUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable avec l'id : " + userId));
        if (Boolean.TRUE.equals(user.getPermanentlyDeleted())) throw new IllegalArgumentException("Ce compte supprimé ne peut pas être modifié.");

        user.setIsIdentityVerified(true);
        User savedUser = userRepository.save(user);

        // Si l'utilisateur a un profil agence, approuver également ses documents
        agencyProfileRepository.findByUserId(userId).ifPresent(profile -> {
            profile.setVerified(true);
            agencyProfileRepository.save(profile);
        });

        // Notification automatique à l'utilisateur
        notificationService.createNotification(
                userId,
                "Votre compte a été approuvé par l'administrateur. Vous pouvez maintenant publier.",
                "ACCOUNT"
        );

        return mapUserWithAgencyProfile(savedUser);
    }

    public Map<String, Object> getPendingListings() {
        List<PropertyDTO> properties = propertyRepository.findByVerificationStatusAndIsDeletedFalse(VerificationStatus.PENDING)
                .stream()
                .map(DtoMapper::toPropertyDTO)
                .toList();

        List<ResidenceDTO> residences = residenceRepository.findByVerificationStatusAndIsDeletedFalse(VerificationStatus.PENDING)
                .stream()
                .map(DtoMapper::toResidenceDTO)
                .toList();

        Map<String, Object> result = new HashMap<>();
        result.put("properties", properties);
        result.put("residences", residences);
        return result;
    }

    public List<ResidenceDTO> getPendingResidences() {
        return residenceRepository.findByVerificationStatusAndIsDeletedFalse(VerificationStatus.PENDING)
                .stream()
                .map(DtoMapper::toResidenceDTO)
                .toList();
    }

    public List<PropertyDTO> getPendingProperties() {
        return propertyRepository.findByVerificationStatusAndIsDeletedFalse(VerificationStatus.PENDING)
                .stream()
                .map(DtoMapper::toPropertyDTO)
                .toList();
    }

    @Transactional
    public PropertyDTO approveProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Bien introuvable avec l'id : " + propertyId));
        property.setVerificationStatus(VerificationStatus.VERIFIED);
        property.setAvailable(true);
        Property saved = propertyRepository.save(property);

        // Notification automatique pour le propriétaire de l'annonce
        if (saved.getOwner() != null && saved.getOwner().getId() != null) {
            String title = saved.getTitle() != null ? saved.getTitle() : "votre bien";
            notificationService.createNotification(
                    saved.getOwner().getId(),
                    "Votre annonce " + title + " a été approuvée et est maintenant en ligne.",
                    "PROPERTY"
            );
        }

        return DtoMapper.toPropertyDTO(saved);
    }

    @Transactional
    public PropertyDTO verifyProperty(Long propertyId) {
        return approveProperty(propertyId);
    }

    @Transactional
    public PropertyDTO rejectProperty(Long propertyId) {
        Property property = propertyRepository.findById(propertyId)
                .orElseThrow(() -> new RuntimeException("Bien introuvable avec l'id : " + propertyId));
        property.setVerificationStatus(VerificationStatus.REJECTED);
        property.setAvailable(false);
        Property saved = propertyRepository.save(property);

        if (saved.getOwner() != null && saved.getOwner().getId() != null) {
            String title = saved.getTitle() != null ? saved.getTitle() : "votre bien";
            notificationService.createNotification(
                    saved.getOwner().getId(),
                    "Votre annonce " + title + " n'a pas été approuvée par l'administrateur.",
                    "PROPERTY"
            );
        }

        return DtoMapper.toPropertyDTO(saved);
    }

    @Transactional
    public ResidenceDTO verifyResidence(Long residenceId) {
        Residence residence = residenceRepository.findById(residenceId)
                .orElseThrow(() -> new RuntimeException("Résidence introuvable avec l'id : " + residenceId));
        residence.setVerificationStatus(VerificationStatus.VERIFIED);
        residence.setAvailable(true);
        Residence saved = residenceRepository.save(residence);

        // Notification automatique pour le propriétaire de la résidence
        if (saved.getOwner() != null && saved.getOwner().getId() != null) {
            String name = saved.getName() != null ? saved.getName() : "votre résidence";
            notificationService.createNotification(
                    saved.getOwner().getId(),
                    "Votre annonce " + name + " a été approuvée et est maintenant en ligne.",
                    "RESIDENCE"
            );
        }

        return DtoMapper.toResidenceDTO(saved);
    }

    @Transactional
    public ResidenceDTO approveResidence(Long residenceId) {
        return verifyResidence(residenceId);
    }

    @Transactional
    public ResidenceDTO rejectResidence(Long residenceId) {
        Residence residence = residenceRepository.findById(residenceId)
                .orElseThrow(() -> new RuntimeException("Résidence introuvable avec l'id : " + residenceId));
        residence.setVerificationStatus(VerificationStatus.REJECTED);
        residence.setAvailable(false);
        Residence saved = residenceRepository.save(residence);

        if (saved.getOwner() != null && saved.getOwner().getId() != null) {
            String name = saved.getName() != null ? saved.getName() : "votre résidence";
            notificationService.createNotification(
                    saved.getOwner().getId(),
                    "Votre annonce " + name + " n'a pas été approuvée par l'administrateur.",
                    "RESIDENCE"
            );
        }

        return DtoMapper.toResidenceDTO(saved);
    }

    private UserDTO mapUserWithAgencyProfile(User user) {
        if (user == null) {
            return null;
        }
        UserDTO dto = DtoMapper.toUserDTO(user);
        agencyProfileRepository.findByUserId(user.getId()).ifPresent(profile -> {
            dto.setCompanyName(profile.getCompanyName());
            dto.setRcNumber(profile.getRcNumber());
            dto.setIceNumber(profile.getIceNumber());
            dto.setAgencyDocumentUrl(profile.getDocumentUrl());
        });
        return dto;
    }
}
