package com.realestate.backend.service;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.entity.AgencyProfile;
import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.PropertyDocument;
import com.realestate.backend.entity.PropertyImage;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.entity.User;
import com.realestate.backend.entity.enums.PropertyPurpose;
import com.realestate.backend.entity.enums.PropertyType;
import com.realestate.backend.entity.enums.Role;
import com.realestate.backend.entity.enums.VerificationStatus;
import com.realestate.backend.repository.AgencyProfileRepository;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import com.realestate.backend.repository.UserRepository;
import com.realestate.backend.repository.ReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final ResidenceRepository residenceRepository;
    private final AgencyProfileRepository agencyProfileRepository;
    private final ReviewRepository reviewRepository;

    public List<PropertyDTO> getAllProperties() {
        return propertyRepository.findByVerificationStatusAndIsDeletedFalse(VerificationStatus.VERIFIED).stream()
                .filter(p -> p.getOwner() != null && p.getOwner().isActive() && !p.isDeleted() && !p.isArchived() && p.isAvailable() && p.getVerificationStatus() == VerificationStatus.VERIFIED)
                .map(DtoMapper::toPropertyDTO)
                .toList();
    }

    public PropertyDTO getPropertyById(Long id) {
        Property property = findPropertyById(id);
        return DtoMapper.toPropertyDTO(property);
    }

    public Property findPropertyById(Long id) {
        return propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Property not found"));
    }

    public PropertyDTO createProperty(Property property) {
        if (property.getImages() != null && property.getImages().size() > 10)
            throw new IllegalArgumentException("Vous pouvez ajouter au maximum 10 photos.");
        if (property.getOwner() != null && property.getOwner().getId() != null) {
            User owner = userRepository.findById(property.getOwner().getId())
                    .orElseThrow(() -> new RuntimeException("Owner not found"));
            property.setOwner(owner);
        }

        if (property.getOwner() != null) {
            User owner = property.getOwner();
            if (owner.getRole() == Role.PROFESSIONAL) {
                AgencyProfile agencyProfile = agencyProfileRepository.findByUserId(owner.getId())
                        .orElseThrow(() -> new RuntimeException("Votre compte agence doit être vérifié par un administrateur avant de publier."));
                if (!agencyProfile.isVerified()) {
                    throw new RuntimeException("Votre compte agence doit être vérifié par un administrateur avant de publier.");
                }
                property.setVerificationStatus(VerificationStatus.VERIFIED);
                property.setAvailable(true);
            } else if (owner.getRole() == Role.CLIENT) {
                if (!Boolean.TRUE.equals(owner.getIsIdentityVerified())) {
                    throw new RuntimeException("Vous devez faire vérifier votre CIN avant de publier.");
                }
                property.setVerificationStatus(VerificationStatus.PENDING);
                property.setAvailable(false);
            }
        }

        if (property.getResidence() != null && property.getResidence().getId() != null) {
            Residence residence = residenceRepository.findById(property.getResidence().getId())
                    .orElse(null);
            property.setResidence(residence);
        } else {
            property.setResidence(null);
        }

        if (property.getDocuments() != null) {
            for (PropertyDocument doc : property.getDocuments()) {
                doc.setProperty(property);
            }
        }

        if (property.getDocumentUrl() != null && !property.getDocumentUrl().isBlank()) {
            if (property.getDocuments() == null) {
                property.setDocuments(new ArrayList<>());
            }
            boolean exists = property.getDocuments().stream()
                    .anyMatch(d -> property.getDocumentUrl().equals(d.getDocumentUrl()));
            if (!exists) {
                PropertyDocument doc = PropertyDocument.builder()
                        .property(property)
                        .documentUrl(property.getDocumentUrl())
                        .build();
                property.getDocuments().add(doc);
            }
        }

        if (property.getOwner() != null && property.getOwner().getRole() == Role.CLIENT) {
            if (property.getDocuments() != null && property.getDocuments().size() > 5)
                throw new IllegalArgumentException("Vous pouvez ajouter au maximum 5 documents de propriété.");
            if (property.getDocuments() == null || property.getDocuments().isEmpty()) {
                throw new RuntimeException("Vous devez fournir au moins un document justificatif de propriété.");
            }
        }

        if (property.getImages() != null && !property.getImages().isEmpty()) {
            boolean hasPrimary = property.getImages().stream().anyMatch(PropertyImage::isPrimary);
            if (!hasPrimary) {
                property.getImages().get(0).setPrimary(true);
            }
            for (PropertyImage img : property.getImages()) {
                img.setProperty(property);
            }
        } else {
            property.setImages(new ArrayList<>());
        }

        Property savedProperty = propertyRepository.save(property);
        return DtoMapper.toPropertyDTO(savedProperty);
    }

    public PropertyDTO updateProperty(Long id, Property updatedProperty) {
        Property existingProperty = findPropertyById(id);
        if (updatedProperty.getImages() != null && updatedProperty.getImages().size() > 10
                && (existingProperty.getImages() == null || updatedProperty.getImages().stream().anyMatch(img ->
                existingProperty.getImages().stream().noneMatch(old -> java.util.Objects.equals(old.getImageUrl(), img.getImageUrl())))))
            throw new IllegalArgumentException("Vous pouvez ajouter au maximum 10 photos.");
        if (existingProperty.getOwner() != null && existingProperty.getOwner().getRole() == Role.CLIENT
                && updatedProperty.getDocuments() != null && updatedProperty.getDocuments().size() > 5
                && (existingProperty.getDocuments() == null || updatedProperty.getDocuments().stream().anyMatch(doc ->
                existingProperty.getDocuments().stream().noneMatch(old -> java.util.Objects.equals(old.getDocumentUrl(), doc.getDocumentUrl())))))
            throw new IllegalArgumentException("Vous pouvez ajouter au maximum 5 documents de propriété.");

        if (updatedProperty.getTitle() != null) {
            existingProperty.setTitle(updatedProperty.getTitle());
        }
        if (updatedProperty.getDescription() != null) {
            existingProperty.setDescription(updatedProperty.getDescription());
        }
        if (updatedProperty.getType() != null) {
            existingProperty.setType(updatedProperty.getType());
        }
        if (updatedProperty.getPurpose() != null) {
            existingProperty.setPurpose(updatedProperty.getPurpose());
        }
        if (updatedProperty.getPrice() != null) {
            existingProperty.setPrice(updatedProperty.getPrice());
        }
        if (updatedProperty.getSurfaceArea() != null) {
            existingProperty.setSurfaceArea(updatedProperty.getSurfaceArea());
        }
        if (updatedProperty.getAddress() != null) {
            existingProperty.setAddress(updatedProperty.getAddress());
        }
        if (updatedProperty.getCity() != null) {
            existingProperty.setCity(updatedProperty.getCity());
        }
        if (updatedProperty.getLatitude() != null) {
            existingProperty.setLatitude(updatedProperty.getLatitude());
        }
        if (updatedProperty.getLongitude() != null) {
            existingProperty.setLongitude(updatedProperty.getLongitude());
        }
        if (updatedProperty.getResidence() != null) {
            if (updatedProperty.getResidence().getId() != null) {
                Residence residence = residenceRepository.findById(updatedProperty.getResidence().getId())
                        .orElse(null);
                existingProperty.setResidence(residence);
            } else {
                existingProperty.setResidence(null);
            }
        }
        if (updatedProperty.getOwner() != null && updatedProperty.getOwner().getId() != null) {
            User owner = userRepository.findById(updatedProperty.getOwner().getId())
                    .orElseThrow(() -> new RuntimeException("Owner not found"));
            existingProperty.setOwner(owner);
        }
        if (updatedProperty.getImages() != null) {
            existingProperty.getImages().clear();
            boolean hasPrimary = updatedProperty.getImages().stream().anyMatch(PropertyImage::isPrimary);
            if (!hasPrimary && !updatedProperty.getImages().isEmpty()) {
                updatedProperty.getImages().get(0).setPrimary(true);
            }
            for (PropertyImage img : updatedProperty.getImages()) {
                img.setProperty(existingProperty);
                existingProperty.getImages().add(img);
            }
        }

        Property savedProperty = propertyRepository.save(existingProperty);
        return DtoMapper.toPropertyDTO(savedProperty);
    }

    public void deleteProperty(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Property not found"));
        property.setDeleted(true);
        propertyRepository.save(property);
    }

    public PropertyDTO toggleAvailability(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Property not found"));
        property.setAvailable(!property.isAvailable());
        Property updated = propertyRepository.save(property);
        return DtoMapper.toPropertyDTO(updated);
    }

    public List<PropertyDTO> getPropertiesByOwnerId(Long ownerId, String requesterEmail) {
        return propertyRepository.findByOwnerIdAndIsDeletedFalse(ownerId).stream()
                .filter(p -> p.getOwner() != null && (p.getOwner().isActive() || (Boolean.TRUE.equals(p.getOwner().getVoluntarilyDeactivated()) && p.getOwner().getEmail().equals(requesterEmail))))
                .map(DtoMapper::toPropertyDTO)
                .toList();
    }

    public List<PropertyDTO> getAllPropertiesAdmin() {
        return propertyRepository.findAll().stream()
                .map(DtoMapper::toPropertyDTO)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PropertyDTO> searchProperties(String city, String type, String purpose, BigDecimal minPrice, BigDecimal maxPrice, String sort) {
        String sortKey = sort == null ? "" : sort.trim().toUpperCase(java.util.Locale.ROOT);
        if (!sortKey.isEmpty() && !sortKey.equals("VIEWS") && !sortKey.equals("RATING"))
            throw new IllegalArgumentException("Critère de tri invalide.");
        PropertyType propertyType = null;
        if (type != null && !type.trim().isEmpty()) {
            try {
                propertyType = PropertyType.valueOf(type.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }

        PropertyPurpose propertyPurpose = null;
        if (purpose != null && !purpose.trim().isEmpty()) {
            try {
                propertyPurpose = PropertyPurpose.valueOf(purpose.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
            }
        }

        String searchCity = (city != null && !city.trim().isEmpty()) ? city.trim() : null;

        List<PropertyDTO> results = propertyRepository.searchProperties(searchCity, propertyType, propertyPurpose, minPrice, maxPrice).stream()
                .map(DtoMapper::toPropertyDTO).collect(Collectors.toCollection(ArrayList::new));
        if (!results.isEmpty()) {
            Map<Long, ReviewRepository.PropertyRating> ratings = reviewRepository.summarizeByPropertyIds(results.stream().map(PropertyDTO::getId).toList()).stream()
                    .collect(Collectors.toMap(ReviewRepository.PropertyRating::getPropertyId, item -> item));
            for (PropertyDTO property : results) {
                var rating = ratings.get(property.getId());
                property.setAverageRating(rating == null ? null : rating.getAverageRating());
                property.setReviewCount(rating == null ? 0L : rating.getReviewCount());
            }
        }
        if (sortKey.equals("VIEWS")) {
            results.sort(Comparator.comparing((PropertyDTO p) -> p.getViews() == null ? 0 : p.getViews(), Comparator.reverseOrder()).thenComparing(PropertyDTO::getId));
        } else if (sortKey.equals("RATING")) {
            results.sort(Comparator.comparing(PropertyDTO::getAverageRating, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(PropertyDTO::getReviewCount, Comparator.reverseOrder()).thenComparing(PropertyDTO::getId));
        }
        return results;
    }

    public void hardDeleteProperty(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Property not found"));
        propertyRepository.delete(property);
    }

    public PropertyDTO incrementViews(Long id) {
        Property property = propertyRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Property not found"));
        property.setViews((property.getViews() != null ? property.getViews() : 0) + 1);
        Property saved = propertyRepository.save(property);
        return DtoMapper.toPropertyDTO(saved);
    }
}
