package com.ssms.repository;

import com.ssms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCaseAndDeletedFalse(String email);
    Optional<User> findByUsernameIgnoreCaseAndDeletedFalse(String username);
    @Query("SELECT u FROM User u WHERE u.deleted = false AND (LOWER(u.email) = LOWER(:id) OR LOWER(u.username) = LOWER(:id))")
    Optional<User> findByLoginIdentifier(@Param("id") String identifier);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
    long countByDeletedFalse();
    long countByInstitutionIdAndDeletedFalse(Long institutionId);

    @Query("SELECT DISTINCT u FROM User u LEFT JOIN u.roles r WHERE u.deleted = false " +
           "AND (:instId IS NULL OR u.institution.id = :instId) " +
           "AND (:role = '' OR r.name = :role) " +
           "AND (:q = '' OR LOWER(CONCAT(u.firstName,' ',u.lastName,' ',u.email,' ',u.username)) LIKE LOWER(CONCAT('%',:q,'%')))")
    Page<User> searchUsers(@Param("instId") Long instId, @Param("role") String role, @Param("q") String q, Pageable pageable);

    @Query("SELECT DISTINCT u FROM User u JOIN u.roles r WHERE u.deleted = false AND u.institution.id = :instId AND r.name = :role")
    List<User> findByInstitutionAndRole(@Param("instId") Long instId, @Param("role") String role);

    List<User> findByInstitutionIdAndDeletedFalse(Long institutionId);
}
