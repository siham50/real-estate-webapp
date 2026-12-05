package com.realestate.backend.controller;

import com.realestate.backend.dto.ReviewDTO;
import com.realestate.backend.entity.Review;
import com.realestate.backend.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @PostMapping
    public ResponseEntity<ReviewDTO> createReview(@RequestBody Review review, org.springframework.security.core.Authentication authentication) {
        try {
            ReviewDTO created = reviewService.createReview(review, authentication.getName());
            return ResponseEntity.status(HttpStatus.CREATED).body(created);
        } catch (org.springframework.security.access.AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @GetMapping("/target/{targetUserId}")
    public ResponseEntity<List<ReviewDTO>> getReviewsByTargetUser(@PathVariable Long targetUserId) {
        return ResponseEntity.ok(reviewService.getReviewsByTargetUserId(targetUserId));
    }

    @GetMapping("/client/{clientId}")
    public ResponseEntity<List<ReviewDTO>> getReviewsByClient(@PathVariable Long clientId) {
        return ResponseEntity.ok(reviewService.getReviewsByClientId(clientId));
    }

    @GetMapping("/property/{propertyId}")
    public ResponseEntity<List<ReviewDTO>> getReviewsByProperty(@PathVariable Long propertyId) {
        return ResponseEntity.ok(reviewService.getReviewsByPropertyId(propertyId));
    }
}
