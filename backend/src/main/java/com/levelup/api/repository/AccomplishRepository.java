package com.levelup.api.repository;

import com.levelup.api.entities.Accomplish;
import com.levelup.api.enums.AccomplishStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccomplishRepository extends JpaRepository<Accomplish, Long> {

    @Query("""
            SELECT a FROM Accomplish a
            JOIN FETCH a.quest q
            JOIN FETCH q.area
            LEFT JOIN FETCH q.account
            WHERE a.account.idAccount = :accountId
            ORDER BY a.createdAt DESC, a.idAccomplish DESC
            """)
    List<Accomplish> findAllByAccountIdWithQuest(@Param("accountId") Long accountId);

    @Query("""
            SELECT a FROM Accomplish a
            JOIN FETCH a.quest q
            JOIN FETCH q.area
            LEFT JOIN FETCH q.account
            WHERE a.account.idAccount = :accountId
              AND a.status = :status
            ORDER BY a.createdAt DESC, a.idAccomplish DESC
            """)
    List<Accomplish> findByAccountIdAndStatusWithQuest(
            @Param("accountId") Long accountId,
            @Param("status") AccomplishStatus status
    );

    @Query("""
            SELECT a FROM Accomplish a
            JOIN FETCH a.quest q
            JOIN FETCH q.area
            LEFT JOIN FETCH q.account
            WHERE a.idAccomplish = :idAccomplish
              AND a.account.idAccount = :accountId
            """)
    Optional<Accomplish> findByIdAndAccountIdWithQuest(
            @Param("idAccomplish") Long idAccomplish,
            @Param("accountId") Long accountId
    );

    Optional<Accomplish> findFirstByAccount_IdAccountAndQuest_IdQuestAndStatusOrderByCreatedAtDesc(
            Long accountId,
            Long questId,
            AccomplishStatus status
    );

    boolean existsByAccount_IdAccountAndQuest_IdQuestAndStatus(
            Long accountId,
            Long questId,
            AccomplishStatus status
    );

    boolean existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
            Long accountId,
            Long questId,
            AccomplishStatus status,
            LocalDateTime startInclusive,
            LocalDateTime endExclusive
    );

    long countByAccount_IdAccountAndQuest_IdQuestAndStatusAndCompletedAtGreaterThanEqualAndCompletedAtLessThan(
            Long accountId,
            Long questId,
            AccomplishStatus status,
            LocalDateTime startInclusive,
            LocalDateTime endExclusive
    );

    boolean existsByAccount_IdAccountAndQuest_IdQuestAndStatusAndFailedAtGreaterThanEqualAndFailedAtLessThan(
            Long accountId,
            Long questId,
            AccomplishStatus status,
            LocalDateTime startInclusive,
            LocalDateTime endExclusive
    );

    @Query("""
            SELECT a FROM Accomplish a
            JOIN FETCH a.quest
            WHERE a.account.idAccount = :accountId
              AND (
                (a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED
                  AND a.completedAt >= :startInclusive AND a.completedAt < :endExclusive)
                OR
                (a.status = com.levelup.api.enums.AccomplishStatus.FAILED
                  AND a.failedAt >= :startInclusive AND a.failedAt < :endExclusive)
                OR
                (a.status = com.levelup.api.enums.AccomplishStatus.PENDING
                  AND a.createdAt < :endExclusive)
              )
            """)
    List<Accomplish> findRelevantForDailyCheck(
            @Param("accountId") Long accountId,
            @Param("startInclusive") LocalDateTime startInclusive,
            @Param("endExclusive") LocalDateTime endExclusive
    );

    @Query("""
            SELECT a FROM Accomplish a
            JOIN FETCH a.quest q
            JOIN FETCH q.area
            LEFT JOIN FETCH q.account
            WHERE a.account.idAccount = :accountId
              AND a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED
              AND a.completedAt IS NOT NULL
            """)
    List<Accomplish> findCompletedByAccountIdWithQuest(@Param("accountId") Long accountId);

    // XP ganho por conta desde uma data (ranking da semana)
    @Query("""
            SELECT a.account.idAccount, COALESCE(SUM(a.xpEarned), 0) FROM Accomplish a
            WHERE a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED AND a.completedAt >= :since
            GROUP BY a.account.idAccount
            """)
    List<Object[]> sumXpByAccountSince(@Param("since") LocalDateTime since);

    // Momentos de conclusão das contas informadas (para as sequências de dias)
    @Query("""
            SELECT a.account.idAccount, a.completedAt FROM Accomplish a
            WHERE a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED AND a.completedAt IS NOT NULL
              AND a.account.idAccount IN :ids
            """)
    List<Object[]> findCompletedTimesByAccounts(@Param("ids") Collection<Long> ids);

    // Missões cumpridas por área (conquistas)
    @Query("""
            SELECT q.area.slug, COUNT(a) FROM Accomplish a JOIN a.quest q
            WHERE a.account.idAccount = :accountId AND a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED
            GROUP BY q.area.slug
            """)
    List<Object[]> countCompletedByArea(@Param("accountId") Long accountId);

    @Query("""
            SELECT COALESCE(SUM(a.gcEarned), 0) FROM Accomplish a
            WHERE a.account.idAccount = :accountId AND a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED
            """)
    long sumGoldEarned(@Param("accountId") Long accountId);

    // Registros de uma missão em grupo dentro do prazo, por conta
    @Query("""
            SELECT a.account.idAccount, COUNT(a) FROM Accomplish a
            WHERE a.status = com.levelup.api.enums.AccomplishStatus.COMPLETED AND a.quest.groupPostId = :postId
              AND a.completedAt >= :start AND a.completedAt < :end
            GROUP BY a.account.idAccount
            """)
    List<Object[]> countGroupRegistrations(@Param("postId") Long postId,
                                           @Param("start") LocalDateTime start,
                                           @Param("end") LocalDateTime end);
}
