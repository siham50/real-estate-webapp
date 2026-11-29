package com.realestate.backend.service;

import com.realestate.backend.entity.Property;
import com.realestate.backend.entity.Residence;
import com.realestate.backend.entity.User;
import com.realestate.backend.repository.PropertyRepository;
import com.realestate.backend.repository.ResidenceRepository;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PanoramaServiceTest {
    private MockMultipartFile image(int width, int height) throws Exception {
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("file", "panorama.png", "image/png", bytes.toByteArray());
    }

    @Test void ownerCanAddReplaceAndRemovePanorama() throws Exception {
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var storage = mock(FileStorageService.class);
        var item = Property.builder().id(1L).owner(User.builder().email("owner@example.com").build()).build();
        when(properties.findById(1L)).thenReturn(Optional.of(item));
        when(properties.save(item)).thenReturn(item);
        when(storage.storeFile(any())).thenReturn("/uploads/first.png", "/uploads/second.png");
        var service = new PanoramaService(properties, residences, storage);
        assertEquals("/uploads/first.png", service.property(1L, "owner@example.com", image(512, 256), false).getPanoramaUrl());
        assertEquals("/uploads/second.png", service.property(1L, "owner@example.com", image(512, 256), false).getPanoramaUrl());
        assertNull(service.property(1L, "owner@example.com", null, true).getPanoramaUrl());
    }

    @Test void rejectsOtherUsersAndInvalidPanoramasWithoutSaving() throws Exception {
        var properties = mock(PropertyRepository.class);
        var residences = mock(ResidenceRepository.class);
        var storage = mock(FileStorageService.class);
        var residence = Residence.builder().id(2L).owner(User.builder().email("owner@example.com").build()).build();
        when(residences.findById(2L)).thenReturn(Optional.of(residence));
        var service = new PanoramaService(properties, residences, storage);
        assertThrows(AccessDeniedException.class, () -> service.residence(2L, "other@example.com", image(512, 256), false));
        assertThrows(IllegalArgumentException.class, () -> service.residence(2L, "owner@example.com", image(512, 512), false));
        assertThrows(IllegalArgumentException.class, () -> service.residence(2L, "owner@example.com", new MockMultipartFile("file", "fake.png", "image/png", new byte[]{1, 2}), false));
        verify(storage, never()).storeFile(any());
        verify(residences, never()).save(any());
    }

    @Test void preservesOtherSlotsAndRejectsFourth() throws Exception {
        var properties = mock(PropertyRepository.class);
        var storage = mock(FileStorageService.class);
        var item = Property.builder().id(1L).owner(User.builder().email("owner@example.com").build()).panoramaUrl("/uploads/first.png").build();
        when(properties.findById(1L)).thenReturn(Optional.of(item));
        when(properties.save(item)).thenReturn(item);
        when(storage.storeFile(any())).thenReturn("/uploads/second.png");
        var service = new PanoramaService(properties, mock(ResidenceRepository.class), storage);
        var updated = service.property(1L, "owner@example.com", image(512, 256), false, 1);
        assertEquals("/uploads/first.png", updated.getPanoramaUrl());
        assertEquals("/uploads/second.png", updated.getPanoramaUrl2());
        assertThrows(IllegalArgumentException.class, () -> service.property(1L, "owner@example.com", image(512, 256), false, 3));
    }
}
