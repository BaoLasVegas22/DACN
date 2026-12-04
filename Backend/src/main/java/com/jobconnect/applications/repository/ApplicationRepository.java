package com.jobconnect.applications.repository;

import com.jobconnect.applications.entity.Application;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    List<Application> findByCandidate_IdOrderByCreatedAtDesc(String candidateId);
    Optional<Application> findByIdAndCandidate_Id(Long id, String candidateId);
    Optional<Application> findByIdAndJob_Company_Owner_Id(Long id, String ownerId);
    List<Application> findByJob_Company_Owner_IdOrderByCreatedAtDesc(String ownerId);
    boolean existsByCandidate_IdAndJob_Id(String candidateId, Long jobId);
}
