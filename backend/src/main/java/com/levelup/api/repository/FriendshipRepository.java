package com.levelup.api.repository;

import com.levelup.api.entities.*;
import com.levelup.api.enums.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FriendshipRepository extends JpaRepository<Friendship, Long> {

    @Query("""
            SELECT f FROM Friendship f JOIN FETCH f.requester JOIN FETCH f.addressee
            WHERE (f.requester.idAccount = :a AND f.addressee.idAccount = :b)
               OR (f.requester.idAccount = :b AND f.addressee.idAccount = :a)
            """)
    Optional<Friendship> findBetween(@Param("a") Long a, @Param("b") Long b);

    @Query("""
            SELECT f FROM Friendship f JOIN FETCH f.requester JOIN FETCH f.addressee
            WHERE f.requester.idAccount = :id OR f.addressee.idAccount = :id
            ORDER BY f.createdAt DESC
            """)
    List<Friendship> findAllInvolving(@Param("id") Long id);

    @Modifying
    @Query("DELETE FROM Friendship f WHERE f.requester.idAccount = :id OR f.addressee.idAccount = :id")
    void deleteAllInvolving(@Param("id") Long id);
}
