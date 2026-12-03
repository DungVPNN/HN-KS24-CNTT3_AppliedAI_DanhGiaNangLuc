package vn.rikkei.jobmatch.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.rikkei.jobmatch.common.BadRequestException;
import vn.rikkei.jobmatch.common.BusinessException;
import vn.rikkei.jobmatch.common.ResourceNotFoundException;
import vn.rikkei.jobmatch.job.Job;
import vn.rikkei.jobmatch.job.JobRepository;

@Service
@Transactional
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;

    public ApplicationService(ApplicationRepository applicationRepository, JobRepository jobRepository) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
    }

    public ApplicationResponse apply(Long jobId, ApplyRequest req) {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId));
        if (!"OPEN".equalsIgnoreCase(job.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "JOB_CLOSED", "Tin tuyển dụng đã đóng");
        }
        String email = req.candidateEmail().trim().toLowerCase();
        if (applicationRepository.existsByJobIdAndCandidateEmailIgnoreCase(jobId, email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "ALREADY_APPLIED", "Ứng viên đã nộp hồ sơ cho tin này");
        }
        JobApplication a = new JobApplication();
        a.setJob(job);
        a.setCandidateEmail(email);
        a.setStatus("SUBMITTED");
        a.setAppliedAt(LocalDateTime.now().withNano(0));
        return ApplicationResponse.from(applicationRepository.save(a));
    }

    /**
     * Chuyển trạng thái hồ sơ theo đúng luồng:
     * SUBMITTED -> REVIEWING | REJECTED, REVIEWING -> REJECTED | HIRED.
     * Chuyển sang HIRED thì tin tuyển dụng của hồ sơ tự đóng (CLOSED).
     */
    public ApplicationResponse updateStatus(Long id, UpdateStatusRequest req) {
        JobApplication a = applicationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hồ sơ id=" + id));
        String current = a.getStatus();
        String target = req.status();
        if (!isAllowedTransition(current, target)) {
            throw new BusinessException(HttpStatus.CONFLICT, "INVALID_TRANSITION",
                    "Không thể chuyển trạng thái từ " + current + " sang " + target);
        }
        a.setStatus(target);
        if ("HIRED".equals(target)) {
            a.getJob().setStatus("CLOSED");
        }
        return ApplicationResponse.from(applicationRepository.save(a));
    }

    private static final Set<String> APPLICATION_STATUSES =
            Set.of("SUBMITTED", "REVIEWING", "REJECTED", "HIRED");

    /** Hồ sơ của một tin, theo appliedAt tăng dần (bằng nhau thì id), lọc status nếu có. */
    public List<ApplicationResponse> listByJob(Long jobId, String status) {
        jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tin tuyển dụng id=" + jobId));
        List<JobApplication> apps;
        if (status == null || status.isBlank()) {
            apps = applicationRepository.findByJobIdOrderByAppliedAtAscIdAsc(jobId);
        } else {
            String st = status.trim().toUpperCase();
            if (!APPLICATION_STATUSES.contains(st)) {
                throw new BadRequestException("status không hợp lệ: " + status);
            }
            apps = applicationRepository.findByJobIdAndStatusOrderByAppliedAtAscIdAsc(jobId, st);
        }
        return apps.stream().map(ApplicationResponse::from).toList();
    }

    private boolean isAllowedTransition(String current, String target) {
        if ("SUBMITTED".equals(current)) {
            return "REVIEWING".equals(target) || "REJECTED".equals(target);
        }
        if ("REVIEWING".equals(current)) {
            return "REJECTED".equals(target) || "HIRED".equals(target);
        }
        return false;
    }
}
