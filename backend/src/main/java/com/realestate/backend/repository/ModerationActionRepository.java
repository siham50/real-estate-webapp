package com.realestate.backend.repository;
import com.realestate.backend.entity.ModerationAction;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ModerationActionRepository extends JpaRepository<ModerationAction, Long> {
    java.util.List<ModerationAction> findAllByOrderByIdDesc();
}
