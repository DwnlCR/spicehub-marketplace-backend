package br.com.dwnl.spicehub.orders.presentation.http.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;
import java.util.UUID;

public record CreateOrderRequest(@NotEmpty List<@NotNull UUID> cartItemIds) {
}
