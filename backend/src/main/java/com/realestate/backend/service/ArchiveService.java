package com.realestate.backend.service;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.ResidenceDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @RequiredArgsConstructor
public class ArchiveService {
    private final PropertyRepository properties;
    private final ResidenceRepository residences;
    private void checkOwner(String email, String ownerEmail, boolean deleted) {
        if (!email.equals(ownerEmail)) throw new AccessDeniedException("Accès refusé");
        if (deleted) throw new IllegalArgumentException("Annonce supprimée.");
    }
    @Transactional public PropertyDTO property(Long id, boolean archived, String email) {
        var item = properties.findById(id).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
        checkOwner(email, item.getOwner().getEmail(), item.isDeleted());
        item.setArchived(archived);
        return DtoMapper.toPropertyDTO(properties.save(item));
    }
    @Transactional public ResidenceDTO residence(Long id, boolean archived, String email) {
        var item = residences.findById(id).orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
        checkOwner(email, item.getOwner().getEmail(), item.isDeleted());
        item.setArchived(archived);
        return DtoMapper.toResidenceDTO(residences.save(item));
    }
}
