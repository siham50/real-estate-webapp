package com.realestate.backend.service;

import com.realestate.backend.dto.PropertyDTO;
import com.realestate.backend.dto.ResidenceDTO;
import com.realestate.backend.dto.mapper.DtoMapper;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import javax.imageio.stream.ImageInputStream;
import java.io.IOException;
import java.util.Locale;

@Service @RequiredArgsConstructor
public class PanoramaService {
    private final PropertyRepository properties;
    private final ResidenceRepository residences;
    private final FileStorageService files;

    private void checkOwner(String email, String ownerEmail, boolean deleted) {
        if (!email.equals(ownerEmail)) throw new AccessDeniedException("Accès refusé.");
        if (deleted) throw new IllegalArgumentException("Cette annonce est supprimée.");
    }

    private String store(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() > 15L * 1024 * 1024)
            throw new IllegalArgumentException("Choisissez une image JPEG ou PNG de 15 Mo maximum.");
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        try (ImageInputStream stream = ImageIO.createImageInputStream(file.getInputStream())) {
            if (stream == null) throw new IllegalArgumentException("Image invalide.");
            var readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IllegalArgumentException("Choisissez une image JPEG ou PNG valide.");
            var reader = readers.next();
            try {
                String format = reader.getFormatName().toLowerCase(Locale.ROOT);
                boolean jpeg = (format.equals("jpeg") || format.equals("jpg")) && (name.endsWith(".jpg") || name.endsWith(".jpeg"));
                boolean png = format.equals("png") && name.endsWith(".png");
                if (!jpeg && !png) throw new IllegalArgumentException("Le format et l'extension doivent être JPEG ou PNG.");
                reader.setInput(stream, true, true);
                int width = reader.getWidth(0), height = reader.getHeight(0);
                if (width < 512 || width > 12000 || height < 256 || height > 6000 || Math.abs((double) width / height - 2.0) > 0.05)
                    throw new IllegalArgumentException("Utilisez une photo 360° équirectangulaire au format 2:1, de 512 × 256 à 12 000 × 6 000 pixels.");
            } finally { reader.dispose(); }
        } catch (IOException ex) { throw new IllegalArgumentException("Impossible de lire cette image."); }
        return files.storeFile(file);
    }

    @Transactional public PropertyDTO property(Long id, String email, MultipartFile file, boolean remove) {
        return property(id, email, file, remove, 0);
    }
    @Transactional public PropertyDTO property(Long id, String email, MultipartFile file, boolean remove, int slot) {
        validateSlot(slot);
        var item = properties.findById(id).orElseThrow(() -> new IllegalArgumentException("Bien introuvable."));
        checkOwner(email, item.getOwner().getEmail(), item.isDeleted());
        String url = remove ? null : store(file);
        switch (slot) { case 0 -> item.setPanoramaUrl(url); case 1 -> item.setPanoramaUrl2(url); case 2 -> item.setPanoramaUrl3(url); }
        return DtoMapper.toPropertyDTO(properties.save(item));
    }

    @Transactional public ResidenceDTO residence(Long id, String email, MultipartFile file, boolean remove) {
        return residence(id, email, file, remove, 0);
    }
    @Transactional public ResidenceDTO residence(Long id, String email, MultipartFile file, boolean remove, int slot) {
        validateSlot(slot);
        var item = residences.findById(id).orElseThrow(() -> new IllegalArgumentException("Résidence introuvable."));
        checkOwner(email, item.getOwner().getEmail(), item.isDeleted());
        String url = remove ? null : store(file);
        switch (slot) { case 0 -> item.setPanoramaUrl(url); case 1 -> item.setPanoramaUrl2(url); case 2 -> item.setPanoramaUrl3(url); }
        return DtoMapper.toResidenceDTO(residences.save(item));
    }
    private void validateSlot(int slot) { if (slot < 0 || slot > 2) throw new IllegalArgumentException("Trois photos 360° maximum."); }
}
