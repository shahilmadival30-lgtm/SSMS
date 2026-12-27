package com.ssms.repository;

import com.ssms.entity.Announcement;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {
    List<Announcement> findByInstitutionIdOrderByPinnedDescCreatedAtDesc(Long institutionId);
}
