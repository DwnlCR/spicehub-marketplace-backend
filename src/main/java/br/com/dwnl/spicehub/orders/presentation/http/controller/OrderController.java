package br.com.dwnl.spicehub.orders.presentation.http.controller;

import br.com.dwnl.spicehub.orders.application.dto.CreateOrderCommand;
import br.com.dwnl.spicehub.orders.application.dto.OrderPage;
import br.com.dwnl.spicehub.orders.application.usecase.CreateOrderUseCase;
import br.com.dwnl.spicehub.orders.application.usecase.GetOrderUseCase;
import br.com.dwnl.spicehub.orders.application.usecase.ListOrdersUseCase;
import br.com.dwnl.spicehub.orders.domain.model.Order;
import br.com.dwnl.spicehub.orders.presentation.http.dto.CreateOrderRequest;
import br.com.dwnl.spicehub.orders.presentation.http.dto.OrderPageResponse;
import br.com.dwnl.spicehub.orders.presentation.http.dto.OrderResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final CreateOrderUseCase createOrderUseCase;
    private final GetOrderUseCase getOrderUseCase;
    private final ListOrdersUseCase listOrdersUseCase;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@Valid @RequestBody CreateOrderRequest request){
        CreateOrderCommand command = new CreateOrderCommand(request.cartItemIds());

        Order order = createOrderUseCase.execute(command);

        return OrderResponse.from(order);
    }

    @GetMapping("/{orderId}")
    public OrderResponse get(@PathVariable UUID orderId){
        Order order = getOrderUseCase.execute(orderId);

        return OrderResponse.from(order);
    }

    @GetMapping
    public OrderPageResponse list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ){
        OrderPage result = listOrdersUseCase.execute(page, size);

        return OrderPageResponse.from(result);
    }
}
