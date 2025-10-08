package com.itech.itech_backend.modules.employee.repository;

import com.itech.itech_backend.modules.employee.model.EmployeeRegistration;
import com.itech.itech_backend.modules.core.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRegistrationRepository extends JpaRepository<EmployeeRegistration, Long> {

    /**
     * Check if email already exists
     */
    boolean existsByEmail(String email);

    /**
     * Check if phone already exists
     */
    boolean existsByPhone(String phone);

    /**
     * Find by user account (for approval gating)
     */
    Optional<EmployeeRegistration> findByUserAccount(User userAccount);

    /**
     * Find by email
     */
    Optional<EmployeeRegistration> findByEmail(String email);

    /**
     * Find by approval status
     */
    List<EmployeeRegistration> findByApprovalStatus(EmployeeRegistration.ApprovalStatus status);

    /**
     * Find by position
     */
    List<EmployeeRegistration> findByPosition(EmployeeRegistration.Position position);

    /**
     * Count by position
     */
    Long countByPosition(EmployeeRegistration.Position position);

    /**
     * Find registrations with filters
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE (:status IS NULL OR er.approvalStatus = :status)
        AND (:position IS NULL OR er.position = :position)
        AND (:search IS NULL OR :search = '' OR 
             LOWER(er.displayName) LIKE LOWER(CONCAT('%', :search, '%')) OR
             LOWER(er.email) LIKE LOWER(CONCAT('%', :search, '%')) OR
             LOWER(er.phone) LIKE LOWER(CONCAT('%', :search, '%')))
        AND (:city IS NULL OR :city = '' OR LOWER(er.city) = LOWER(:city))
        AND (:state IS NULL OR :state = '' OR LOWER(er.state) = LOWER(:state))
        ORDER BY er.appliedAt DESC
        """)
    Page<EmployeeRegistration> findWithFilters(
            @Param("status") EmployeeRegistration.ApprovalStatus status,
            @Param("position") EmployeeRegistration.Position position,
            @Param("search") String search,
            @Param("city") String city,
            @Param("state") String state,
            Pageable pageable);

    /**
     * Find pending registrations older than specified date
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'PENDING'
        AND er.appliedAt < :cutoffDate
        ORDER BY er.appliedAt ASC
        """)
    List<EmployeeRegistration> findPendingOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Find overdue interviews
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'INTERVIEW_SCHEDULED'
        AND er.interviewScheduled < :currentTime
        AND er.interviewStatus != 'COMPLETED'
        ORDER BY er.interviewScheduled ASC
        """)
    List<EmployeeRegistration> findOverdueInterviews(@Param("currentTime") LocalDateTime currentTime);

    /**
     * Count by approval status
     */
    long countByApprovalStatus(EmployeeRegistration.ApprovalStatus status);

    /**
     * Count approved today
     */
    @Query("""
        SELECT COUNT(er) FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'APPROVED'
        AND DATE(er.approvedAt) = CURRENT_DATE
        """)
    long countApprovedToday();

    /**
     * Get registration statistics
     */
    @Query("""
        SELECT 
            COUNT(*) as totalCount,
            SUM(CASE WHEN er.approvalStatus = 'PENDING' THEN 1 ELSE 0 END) as pendingCount,
            SUM(CASE WHEN er.approvalStatus = 'APPROVED' THEN 1 ELSE 0 END) as approvedCount,
            SUM(CASE WHEN er.approvalStatus = 'REJECTED' THEN 1 ELSE 0 END) as rejectedCount,
            SUM(CASE WHEN er.approvalStatus = 'INTERVIEW_SCHEDULED' THEN 1 ELSE 0 END) as interviewScheduledCount
        FROM EmployeeRegistration er
        """)
    Object[] getStatistics();

    /**
     * Find by city
     */
    List<EmployeeRegistration> findByCity(String city);

    /**
     * Find by state
     */
    List<EmployeeRegistration> findByState(String state);

    /**
     * Find by interview status
     */
    List<EmployeeRegistration> findByInterviewStatus(EmployeeRegistration.InterviewStatus interviewStatus);

    /**
     * Find registrations applied in date range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.appliedAt BETWEEN :startDate AND :endDate
        ORDER BY er.appliedAt DESC
        """)
    List<EmployeeRegistration> findByAppliedAtBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find registrations approved in date range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'APPROVED'
        AND er.approvedAt BETWEEN :startDate AND :endDate
        ORDER BY er.approvedAt DESC
        """)
    List<EmployeeRegistration> findApprovedBetween(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Find by technical score range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.technicalScore IS NOT NULL
        AND er.technicalScore BETWEEN :minScore AND :maxScore
        ORDER BY er.technicalScore DESC
        """)
    List<EmployeeRegistration> findByTechnicalScoreRange(
            @Param("minScore") Integer minScore, 
            @Param("maxScore") Integer maxScore);

    /**
     * Find by behavioral score range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.behavioralScore IS NOT NULL
        AND er.behavioralScore BETWEEN :minScore AND :maxScore
        ORDER BY er.behavioralScore DESC
        """)
    List<EmployeeRegistration> findByBehavioralScoreRange(
            @Param("minScore") Integer minScore, 
            @Param("maxScore") Integer maxScore);

    /**
     * Find by expected salary range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.expectedSalary IS NOT NULL
        AND er.expectedSalary BETWEEN :minSalary AND :maxSalary
        ORDER BY er.expectedSalary DESC
        """)
    List<EmployeeRegistration> findByExpectedSalaryRange(
            @Param("minSalary") Double minSalary,
            @Param("maxSalary") Double maxSalary);

    /**
     * Find by total experience range
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.totalExperience IS NOT NULL
        AND er.totalExperience BETWEEN :minExp AND :maxExp
        ORDER BY er.totalExperience DESC
        """)
    List<EmployeeRegistration> findByTotalExperienceRange(
            @Param("minExp") Double minExp,
            @Param("maxExp") Double maxExp);

    /**
     * Find registrations pending interview for more than specified days
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'INTERVIEW_SCHEDULED'
        AND er.interviewScheduled < :cutoffDate
        ORDER BY er.interviewScheduled ASC
        """)
    List<EmployeeRegistration> findInterviewsPendingLongerThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    /**
     * Count total applications in date range
     */
    @Query("""
        SELECT COUNT(er) FROM EmployeeRegistration er
        WHERE er.appliedAt BETWEEN :startDate AND :endDate
        """)
    long countApplicationsInPeriod(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate);

    /**
     * Get position-wise application count
     */
    @Query("""
        SELECT er.position, COUNT(er) FROM EmployeeRegistration er
        GROUP BY er.position
        ORDER BY COUNT(er) DESC
        """)
    List<Object[]> getPositionWiseApplicationCount();

    /**
     * Get city-wise application count
     */
    @Query("""
        SELECT er.city, COUNT(er) FROM EmployeeRegistration er
        WHERE er.city IS NOT NULL
        GROUP BY er.city
        ORDER BY COUNT(er) DESC
        """)
    List<Object[]> getCityWiseApplicationCount();

    /**
     * Get state-wise application count
     */
    @Query("""
        SELECT er.state, COUNT(er) FROM EmployeeRegistration er
        WHERE er.state IS NOT NULL
        GROUP BY er.state
        ORDER BY COUNT(er) DESC
        """)
    List<Object[]> getStateWiseApplicationCount();

    /**
     * Find recent applications (last N days)
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.appliedAt >= :sinceDate
        ORDER BY er.appliedAt DESC
        """)
    List<EmployeeRegistration> findRecentApplications(@Param("sinceDate") LocalDateTime sinceDate);

    /**
     * Find applications by gender
     */
    List<EmployeeRegistration> findByGender(EmployeeRegistration.Gender gender);

    /**
     * Count applications by month for a position
     */
    @Query("""
        SELECT YEAR(er.appliedAt), MONTH(er.appliedAt), COUNT(er)
        FROM EmployeeRegistration er
        WHERE er.position = :position
        AND er.appliedAt >= :startDate
        GROUP BY YEAR(er.appliedAt), MONTH(er.appliedAt)
        ORDER BY YEAR(er.appliedAt), MONTH(er.appliedAt)
        """)
    List<Object[]> getMonthlyApplicationStatsForPosition(
            @Param("position") EmployeeRegistration.Position position,
            @Param("startDate") LocalDateTime startDate);

    /**
     * Find high-performing candidates (both technical and behavioral scores above threshold)
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.technicalScore IS NOT NULL
        AND er.behavioralScore IS NOT NULL
        AND er.technicalScore >= :techThreshold
        AND er.behavioralScore >= :behavioralThreshold
        ORDER BY (er.technicalScore + er.behavioralScore) DESC
        """)
    List<EmployeeRegistration> findHighPerformingCandidates(
            @Param("techThreshold") Integer techThreshold,
            @Param("behavioralThreshold") Integer behavioralThreshold);

    /**
     * Find applications requiring urgent action
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE (er.approvalStatus = 'PENDING' AND er.appliedAt < :pendingThreshold)
        OR (er.approvalStatus = 'INTERVIEW_SCHEDULED' AND er.interviewScheduled < :interviewThreshold)
        OR (er.approvalStatus = 'ASSESSMENT_PENDING' AND er.interviewCompleted < :assessmentThreshold)
        ORDER BY er.appliedAt ASC
        """)
    List<EmployeeRegistration> findUrgentApplications(
            @Param("pendingThreshold") LocalDateTime pendingThreshold,
            @Param("interviewThreshold") LocalDateTime interviewThreshold,
            @Param("assessmentThreshold") LocalDateTime assessmentThreshold);

    /**
     * Find approved registrations without user accounts
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE er.approvalStatus = 'APPROVED'
        AND er.userAccount IS NULL
        """)
    List<EmployeeRegistration> findApprovedWithoutAccounts();

    /**
     * Find registrations by skills containing keyword
     */
    @Query("""
        SELECT er FROM EmployeeRegistration er
        WHERE LOWER(er.skills) LIKE LOWER(CONCAT('%', :keyword, '%'))
        """)
    List<EmployeeRegistration> findBySkillsContaining(@Param("keyword") String keyword);

    /**
     * Get average scores by position
     */
    @Query("""
        SELECT er.position, 
               AVG(er.technicalScore) as avgTechnical,
               AVG(er.behavioralScore) as avgBehavioral
        FROM EmployeeRegistration er
        WHERE er.technicalScore IS NOT NULL
        AND er.behavioralScore IS NOT NULL
        GROUP BY er.position
        """)
    List<Object[]> getAverageScoresByPosition();
}