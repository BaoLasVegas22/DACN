package com.jobconnect.jobs.repository;

import com.jobconnect.jobs.entity.JobPosting;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long>, JpaSpecificationExecutor<JobPosting> {
    @Override @EntityGraph(attributePaths = "company")
    Page<JobPosting> findAll(Specification<JobPosting> specification, Pageable pageable);

    @Query("select distinct j.location from JobPosting j where j.published = true and (j.expiresAt is null or j.expiresAt > :now) order by j.location")
    List<String> findActiveLocations(Instant now);

    @Query("select skill from JobPosting j join j.skills skill where j.published = true and (j.expiresAt is null or j.expiresAt > :now) and trim(skill) <> '' group by skill order by count(distinct j.id) desc, skill asc")
    List<String> findPopularSkills(Instant now, Pageable pageable);

    @Query("select count(distinct j.company.id) from JobPosting j where j.published = true and (j.expiresAt is null or j.expiresAt > :now)")
    long countActiveCompanies(Instant now);
}
