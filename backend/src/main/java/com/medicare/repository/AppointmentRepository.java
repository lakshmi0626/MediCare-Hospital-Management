package com.medicare.repository;

import com.medicare.entity.Appointment;
import com.medicare.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientIdOrderByAppointmentDateDescStartTimeDesc(Long patientId);
    List<Appointment> findByDoctorIdOrderByAppointmentDateDescStartTimeDesc(Long doctorId);
    List<Appointment> findByDoctorIdAndAppointmentDateOrderByStartTimeAsc(Long doctorId, LocalDate date);
    List<Appointment> findByAppointmentDateOrderByStartTimeAsc(LocalDate date);
    boolean existsByAppointmentCode(String appointmentCode);
    long countByAppointmentDate(LocalDate date);
    long countByStatusIn(Collection<AppointmentStatus> statuses);
    long countByStatus(AppointmentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT a FROM Appointment a
        WHERE a.doctor.id = :doctorId
          AND a.appointmentDate = :date
          AND a.startTime < :requestedEndTime
          AND a.endTime > :requestedStartTime
          AND a.status NOT IN (com.medicare.entity.AppointmentStatus.CANCELLED, com.medicare.entity.AppointmentStatus.NO_SHOW)
        """)
    List<Appointment> findConflictingActiveAppointments(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("requestedStartTime") LocalTime requestedStartTime,
            @Param("requestedEndTime") LocalTime requestedEndTime
    );

    @Query("""
        SELECT a FROM Appointment a
        WHERE (:date IS NULL OR a.appointmentDate = :date)
          AND (:doctorId IS NULL OR a.doctor.id = :doctorId)
          AND (:patientId IS NULL OR a.patient.id = :patientId)
          AND (:status IS NULL OR a.status = :status)
          AND (:search IS NULL OR :search = '' OR
               LOWER(a.appointmentCode) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(a.patient.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR
               LOWER(a.doctor.fullName) LIKE LOWER(CONCAT('%', :search, '%')))
        ORDER BY a.appointmentDate DESC, a.startTime ASC
        """)
    List<Appointment> filterAppointments(
            @Param("date") LocalDate date,
            @Param("doctorId") Long doctorId,
            @Param("patientId") Long patientId,
            @Param("status") AppointmentStatus status,
            @Param("search") String search
    );

    @Query("SELECT a FROM Appointment a WHERE a.appointmentDate BETWEEN :start AND :end ORDER BY a.appointmentDate ASC, a.startTime ASC")
    List<Appointment> findByDateBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
