package com.levelup.api.repository;

import com.levelup.api.entities.Area;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AreaRepository extends JpaRepository<Area, Long> {

    @Query("""
            SELECT a FROM Area a
            LEFT JOIN FETCH a.account acc
            WHERE acc.idAccount = :accountId OR acc.idAccount IS NULL
            ORDER BY a.custom ASC, a.idArea ASC
            """)
    List<Area> findAccessibleAreas(@Param("accountId") Long accountId);

    Optional<Area> findBySlugIgnoreCaseAndAccountIsNull(String slug);

    Optional<Area> findBySlugIgnoreCaseAndAccount_IdAccount(String slug, Long accountId);

    boolean existsBySlugIgnoreCaseAndAccountIsNull(String slug);

    boolean existsBySlugIgnoreCaseAndAccount_IdAccount(String slug, Long accountId);

    long countByAccount_IdAccountAndCustomTrue(Long accountId);

    long countByAccountIsNull();
}
