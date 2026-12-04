package com.jobconnect.candidate.repository;

import com.jobconnect.candidate.entity.CandidateCvEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CandidateCvRepository extends JpaRepository<CandidateCvEntity, Long> {
    List<CandidateCvEntity> findByUser_IdOrderByCreatedAtDesc(String userId);
    Optional<CandidateCvEntity> findByIdAndUser_Id(Long id, String userId);
}
