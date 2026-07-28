package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;
import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, UUID> {
    @EntityGraph(attributePaths = {"user"})
    Page<Card> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"user"})
    Page<Card> findAllByUser_Id(UUID userId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Card c WHERE c.id = :userId")
    Optional<Card> findByIdForUpdate(@Param("userId") UUID from);
}
