package com.levelup.api.repository;

import com.levelup.api.entities.Area;
import com.levelup.api.entities.Quest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface QuestRepository extends JpaRepository<Quest, Long>, JpaSpecificationExecutor<Quest> {

    // Usado ao excluir a conta: as missões apontam para a conta sem cascata no banco
    void deleteAllByAccount_IdAccount(Long idAccount);

    @Override
    @EntityGraph(attributePaths = {"area"})
    List<Quest> findAll(Specification<Quest> spec, Sort sort);

    @EntityGraph(attributePaths = {"area"})
    Optional<Quest> findWithAreaByIdQuest(Long idQuest);

    @Modifying
    @Query("UPDATE Quest q SET q.area = :targetArea WHERE q.area.idArea = :sourceAreaId")
    int reassignArea(@Param("sourceAreaId") Long sourceAreaId, @Param("targetArea") Area targetArea);

    @Query("""
            SELECT q FROM Quest q
            JOIN FETCH q.area
            WHERE q.account.idAccount = :accountId
              AND q.missionType = com.levelup.api.enums.MissionType.DIARIA
              AND q.createdAt < :beforeExclusive
            ORDER BY q.createdAt ASC
            """)
    List<Quest> findAccountDailiesCreatedBefore(
            @Param("accountId") Long accountId,
            @Param("beforeExclusive") LocalDateTime beforeExclusive
    );
}
