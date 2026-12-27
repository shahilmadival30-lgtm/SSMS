package com.ssms.repository;

import com.ssms.entity.Timetable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalTime;
import java.util.List;

public interface TimetableRepository extends JpaRepository<Timetable, Long> {
    List<Timetable> findByInstitutionIdOrderByDayOfWeekAscStartTimeAsc(Long instId);
    List<Timetable> findBySectionIdOrderByDayOfWeekAscStartTimeAsc(Long sectionId);
    List<Timetable> findByFacultyIdOrderByDayOfWeekAscStartTimeAsc(Long facultyId);

    @Query("SELECT t FROM Timetable t WHERE t.institution.id = :instId AND t.dayOfWeek = :day " +
           "AND t.startTime < :endTime AND t.endTime > :startTime " +
           "AND (:excludeId IS NULL OR t.id <> :excludeId) " +
           "AND (t.faculty.id = :facultyId OR t.classroom.id = :roomId OR t.section.id = :sectionId)")
    List<Timetable> findConflicts(@Param("instId") Long instId,
                                  @Param("day") String day,
                                  @Param("startTime") LocalTime startTime,
                                  @Param("endTime") LocalTime endTime,
                                  @Param("facultyId") Long facultyId,
                                  @Param("roomId") Long roomId,
                                  @Param("sectionId") Long sectionId,
                                  @Param("excludeId") Long excludeId);
}
