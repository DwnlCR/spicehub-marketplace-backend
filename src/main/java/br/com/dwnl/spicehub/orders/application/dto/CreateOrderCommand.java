package br.com.dwnl.spicehub.orders.application.dto;

import java.util.List;
import java.util.UUID;

public record CreateOrderCommand(List<UUID> cartItemIds) {
}
