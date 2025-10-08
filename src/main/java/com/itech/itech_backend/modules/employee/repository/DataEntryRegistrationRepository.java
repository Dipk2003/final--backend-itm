package com.itech.itech_backend.modules.employee.repository;

import com.itech.itech_backend.modules.employee.model.DataEntryRegistration;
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
public interface DataEntryRegistrationRepository extends JpaRepository<DataEntryRegistration, Long> {

    // Basic finding methods
    Optional<DataEntryRegistration> findByEmail(String email);
    Optional<DataEntryRegistration> findByPhone(String phone);
    boolean existsByEmail(String email);
    boolean existsByPhone(String phone);

    // Find by approval status
    List<DataEntryRegistration> findByApprovalStatus(DataEntryRegistration.ApprovalStatus status);
    Page<DataEntryRegistration> findByApprovalStatus(DataEntryRegistration.ApprovalStatus status, Pageable pageable);

    // Find pending registrations older than specified days
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.approvalStatus = 'PENDING' AND d.appliedAt < :cutoffDate")
    List<DataEntryRegistration> findPendingOlderThan(@Param("cutoffDate") LocalDateTime cutoffDate);

    // Find overdue interviews
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.interviewStatus = 'SCHEDULED' AND d.interviewScheduled < :now")
    List<DataEntryRegistration> findOverdueInterviews(@Param("now") LocalDateTime now);

    // Search with filters
    @Query("SELECT d FROM DataEntryRegistration d WHERE " +
           "(:status IS NULL OR d.approvalStatus = :status) AND " +
           "(:search IS NULL OR LOWER(CONCAT(d.firstName, ' ', d.lastName)) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(d.email) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:city IS NULL OR LOWER(d.city) LIKE LOWER(CONCAT('%', :city, '%'))) AND " +
           "(:state IS NULL OR LOWER(d.state) LIKE LOWER(CONCAT('%', :state, '%')))")
    Page<DataEntryRegistration> findWithFilters(
            @Param("status") DataEntryRegistration.ApprovalStatus status,
            @Param("search") String search,
            @Param("city") String city,
            @Param("state") String state,
            Pageable pageable
    );

    // Count by status
    long countByApprovalStatus(DataEntryRegistration.ApprovalStatus status);

    // Count approved today
    @Query("SELECT COUNT(d) FROM DataEntryRegistration d WHERE d.approvalStatus = 'APPROVED' AND DATE(d.approvedAt) = CURRENT_DATE")
    long countApprovedToday();

    // Count by city
    @Query("SELECT d.city, COUNT(d) FROM DataEntryRegistration d GROUP BY d.city ORDER BY COUNT(d) DESC")
    List<Object[]> countByCity();

    // Count by state
    @Query("SELECT d.state, COUNT(d) FROM DataEntryRegistration d GROUP BY d.state ORDER BY COUNT(d) DESC")
    List<Object[]> countByState();

    // Count by skills
    @Query("SELECT skill, COUNT(d) FROM DataEntryRegistration d JOIN d.skills skill GROUP BY skill ORDER BY COUNT(d) DESC")
    List<Object[]> countBySkills();

    // Find by interview status
    List<DataEntryRegistration> findByInterviewStatus(DataEntryRegistration.InterviewStatus interviewStatus);

    // Find interviewed but pending decision
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.interviewStatus = 'COMPLETED' AND d.approvalStatus = 'INTERVIEW_SCHEDULED'")
    List<DataEntryRegistration> findInterviewedPendingDecision();

    // Find by date range
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.appliedAt BETWEEN :startDate AND :endDate")
    List<DataEntryRegistration> findByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    // Find approved registrations without user accounts
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.approvalStatus = 'APPROVED' AND d.userAccount IS NULL")
    List<DataEntryRegistration> findApprovedWithoutAccounts();

    // Statistics queries
    @Query("SELECT " +
           "COUNT(d) as totalCount, " +
           "COUNT(CASE WHEN d.approvalStatus = 'PENDING' THEN 1 END) as pendingCount, " +
           "COUNT(CASE WHEN d.approvalStatus = 'APPROVED' THEN 1 END) as approvedCount, " +
           "COUNT(CASE WHEN d.approvalStatus = 'REJECTED' THEN 1 END) as rejectedCount, " +
           "COUNT(CASE WHEN d.approvalStatus = 'INTERVIEW_SCHEDULED' THEN 1 END) as interviewScheduledCount " +
           "FROM DataEntryRegistration d")
    Object[] getStatistics();

    // Monthly statistics
    @Query("SELECT " +
           "MONTH(d.appliedAt) as month, " +
           "YEAR(d.appliedAt) as year, " +
           "COUNT(d) as count " +
           "FROM DataEntryRegistration d " +
           "WHERE d.appliedAt >= :startDate " +
           "GROUP BY YEAR(d.appliedAt), MONTH(d.appliedAt) " +
           "ORDER BY YEAR(d.appliedAt), MONTH(d.appliedAt)")
    List<Object[]> getMonthlyStatistics(@Param("startDate") LocalDateTime startDate);

    // Find by skill
    @Query("SELECT d FROM DataEntryRegistration d JOIN d.skills s WHERE s = :skill")
    List<DataEntryRegistration> findBySkill(@Param("skill") DataEntryRegistration.DataEntrySkill skill);

    // Find by software knowledge
    @Query("SELECT d FROM DataEntryRegistration d JOIN d.softwareKnowledge s WHERE s = :software")
    List<DataEntryRegistration> findBySoftware(@Param("software") DataEntryRegistration.SoftwareKnowledge software);

    // Find by typing speed range
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.typingSpeedWpm BETWEEN :minSpeed AND :maxSpeed")
    List<DataEntryRegistration> findByTypingSpeedRange(@Param("minSpeed") Integer minSpeed, @Param("maxSpeed") Integer maxSpeed);

    // Find by experience range
    @Query("SELECT d FROM DataEntryRegistration d WHERE d.totalExperienceYears BETWEEN :minExp AND :maxExp")
    List<DataEntryRegistration> findByExperienceRange(@Param("minExp") Integer minExp, @Param("maxExp") Integer maxExp);
    
    // Find by user account (for approval gating)
    Optional<DataEntryRegistration> findByUserAccount(User userAccount);
}