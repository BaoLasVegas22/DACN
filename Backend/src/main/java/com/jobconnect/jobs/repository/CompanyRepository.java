package com.jobconnect.jobs.repository;

import com.jobconnect.jobs.entity.Company;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;

public interface CompanyRepository extends JpaRepository<Company, Long> {
    Optional<Company> findByOwner_Id(String ownerId);
    @Query("select c from Company c where exists (select j.id from JobPosting j where j.company = c and j.published = true and (j.expiresAt is null or j.expiresAt > :now)) order by c.name, c.id")
    List<Company> findHiringCompanies(Instant now, Pageable pageable);
}
