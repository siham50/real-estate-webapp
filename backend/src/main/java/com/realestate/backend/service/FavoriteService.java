package com.realestate.backend.service;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.entity.Favorite;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service @RequiredArgsConstructor
public class FavoriteService {
    private final FavoriteRepository favorites;
    private final UserRepository users;
    private final PropertyRepository properties;

    private User user(String email) { return users.findByEmail(email).orElseThrow(); }

    @Transactional(readOnly = true)
    public List<PropertyDTO> list(String email) {
        return favorites.findByUserIdOrderByIdDesc(user(email).getId()).stream()
                .map(Favorite::getProperty)
                .filter(p -> p.getOwner() != null && p.getOwner().isActive() && !p.isDeleted() && !p.isArchived() && p.isAvailable() && p.getVerificationStatus() == VerificationStatus.VERIFIED)
                .map(DtoMapper::toPropertyDTO).toList();
    }

    @Transactional
    public void add(String email, Long propertyId) {
        User user = user(email);
        var property = properties.findById(propertyId).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
        if (property.getOwner() == null || !property.getOwner().isActive() || property.isDeleted() || property.isArchived() || !property.isAvailable() || property.getVerificationStatus() != VerificationStatus.VERIFIED)
            throw new IllegalArgumentException("Ce bien n'est plus disponible.");
        if (favorites.findByUserIdAndPropertyId(user.getId(), propertyId).isEmpty())
            favorites.save(Favorite.builder().user(user).property(property).build());
    }

    @Transactional
    public void remove(String email, Long propertyId) {
        favorites.findByUserIdAndPropertyId(user(email).getId(), propertyId).ifPresent(favorites::delete);
    }
}
