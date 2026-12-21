package br.com.dwnl.spicehub.catalog.infrastructure.persistence.repository;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductMinimumPriceRow(UUID productId, BigDecimal minPrice) {
}