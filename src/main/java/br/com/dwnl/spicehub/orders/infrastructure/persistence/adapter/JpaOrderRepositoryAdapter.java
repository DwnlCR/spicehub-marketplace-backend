package br.com.dwnl.spicehub.orders.infrastructure.persistence.adapter;

import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.domain.repository.OrderRepository;
import br.com.dwnl.spicehub.orders.infrastructure.persistence.entity.OrderJpaEntity;
import br.com.dwnl.spicehub.orders.infrastructure.persistence.mapper.OrderJpaMapper;
import br.com.dwnl.spicehub.orders.infrastructure.persistence.repository.SpringDataOrderRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class JpaOrderRepositoryAdapter implements OrderRepository {

    private final SpringDataOrderRepository repository;
    private final OrderJpaMapper mapper;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public Order save(Order order) {
        OrderJpaEntity entity = mapper.toEntity(order);

        entityManager.persist(entity);

        return mapper.toDomain(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(UUID id) {
        return repository.findById(id)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findByIdAndUserId(UUID id, UUID userId) {
        return repository.findByIdAndUserId(id, userId)
                .map(mapper::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Order> findByUserId(UUID userId, int page, int size) {
        return repository.findByUserIdOrderByCreatedAtDescIdDesc(userId, PageRequest.of(page, size))
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long countByUserId(UUID userId) {
        return repository.countByUserId(userId);
    }
}