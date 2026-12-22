package br.com.dwnl.spicehub.orders.infrastructure.persistence.repository;

import br.com.dwnl.spicehub.orders.infrastructure.persistence.entity.OrderJpaEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SpringDataOrderRepository extends JpaRepository<OrderJpaEntity, UUID> {

    Optional<OrderJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    List<OrderJpaEntity> findByUserIdOrderByCreatedAtDescIdDesc(UUID userId, Pageable pageable);

    long countByUserId(UUID userId);
}
