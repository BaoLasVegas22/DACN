package com.jobconnect.jobs.repository;

import com.jobconnect.jobs.entity.SavedJob;
import java.util.List;
import org.springframework.data.jpa.repository.*;

public interface SavedJobRepository extends JpaRepository<SavedJob, Long> {
    @Query("select s.jobId from SavedJob s where s.userId = :userId order by s.id desc")
    List<Long> findJobIds(String userId);

    @Modifying
    @Query(value = "INSERT INTO saved_jobs(user_id, job_id) VALUES (:userId, :jobId) ON DUPLICATE KEY UPDATE job_id = job_id", nativeQuery = true)
    void saveOnce(String userId, Long jobId);

    @Modifying
    @Query("delete from SavedJob s where s.userId = :userId and s.jobId = :jobId")
    void remove(String userId, Long jobId);
}
