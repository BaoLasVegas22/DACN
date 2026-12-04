package com.jobconnect.interviews.repository;

import com.jobconnect.interviews.entity.Interview;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplication_Candidate_IdOrderByScheduledAtAsc(String candidateId);
    List<Interview> findByApplication_Job_Company_Owner_IdOrderByScheduledAtAsc(String ownerId);
    Optional<Interview> findByIdAndApplication_Candidate_Id(Long id, String candidateId);
    Optional<Interview> findByIdAndApplication_Job_Company_Owner_Id(Long id, String ownerId);
}
