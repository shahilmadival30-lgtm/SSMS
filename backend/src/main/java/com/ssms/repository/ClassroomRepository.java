package com.ssms.repository;

import com.ssms.entity.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
    List<Classroom> findByInstitutionIdOrderByRoomNumberAsc(Long institutionId);
}
