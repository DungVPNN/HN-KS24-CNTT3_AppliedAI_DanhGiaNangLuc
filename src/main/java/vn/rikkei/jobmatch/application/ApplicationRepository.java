package vn.rikkei.jobmatch.application;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByJobIdAndCandidateEmailIgnoreCase(Long jobId, String candidateEmail);

    @Query("select count(a) from JobApplication a where a.job.level = :level")
    long countByJobLevel(@Param("level") String level);

    List<JobApplication> findByJobIdOrderByAppliedAtAscIdAsc(Long jobId);

    List<JobApplication> findByJobIdAndStatusOrderByAppliedAtAscIdAsc(Long jobId, String status);
}
