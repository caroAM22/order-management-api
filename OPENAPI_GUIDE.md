# OpenAPI 3.0 + SpringDoc Configuration Guide

## Problema: Mapeo directo Swagger en Router ❌

```java
// ❌ MAL: Swagger mezclado con lógica
@PostMapping("/orders")
@Operation(summary = "Create order", description = "Creates a new order...")
@Parameter(name = "customerId", description = "Customer ID...", required = true)
@Parameter(name = "items", description = "Order items...", required = true)
@ApiResponse(responseCode = "201", description = "Order created")
@ApiResponse(responseCode = "402", description = "Payment failed")
@ApiResponse(responseCode = "422", description = "No warehouse available")
public Mono<ResponseEntity<OrderDto>> createOrder(
    @RequestParam UUID customerId,
    @RequestBody List<ItemDto> items
) {
    // Lógica mezclada con decoradores
}
```

**Problemas:**
- Documentación acoplada a la lógica
- Difícil de mantener
- DTOs duplicados con Swagger
- Cambiar API = cambiar múltiples decoradores

---

## Solución: Interfaces + Componentes OpenAPI ✅

### Paso 1: Agregar dependencias

```gradle
dependencies {
    // OpenAPI/Swagger
    implementation 'org.springdoc:springdoc-openapi-starter-webflux-ui:2.0.4'
    implementation 'org.springdoc:springdoc-openapi-starter-common:2.0.4'
}
```

### Paso 2: Crear Interfaz de API

```java
// api/OrderApi.java
package com.canals.ordermanagement.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import reactor.core.publisher.Mono;

@Tag(name = "Orders", description = "Order management endpoints")
public interface OrderApi {

    @PostMapping("/orders")
    @Operation(
        summary = "Create a new order",
        description = "Creates an order by selecting the closest warehouse with stock"
    )
    @ApiResponse(
        responseCode = "201",
        description = "Order created successfully",
        content = @Content(schema = @Schema(implementation = OrderResponse.class))
    )
    @ApiResponse(
        responseCode = "402",
        description = "Payment declined",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))
    )
    @ApiResponse(
        responseCode = "422",
        description = "No warehouse has all requested products",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))
    )
    @ApiResponse(
        responseCode = "400",
        description = "Invalid request body",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class))
    )
    Mono<ResponseEntity<OrderResponse>> createOrder(
        @RequestBody OrderRequest request
    );
}
```

### Paso 3: Implementar Handler (SIN Swagger)

```java
// entrypoints/rest/OrderHandler.java
package com.canals.ordermanagement.infrastructure.entrypoints.rest;

import com.canals.ordermanagement.api.OrderApi;
import com.canals.ordermanagement.api.OrderRequest;
import com.canals.ordermanagement.api.OrderResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class OrderHandler implements OrderApi {

    private final CreateOrderUseCase useCase;
    private final OrderMapper mapper;

    @Override
    public Mono<ResponseEntity<OrderResponse>> createOrder(OrderRequest request) {
        return useCase.execute(mapper.toCommand(request))
                .map(order -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(mapper.toResponse(order)))
                .onErrorResume(error -> handleError(error));
    }

    private Mono<ResponseEntity<OrderResponse>> handleError(Throwable error) {
        // Manejo de errores sin Swagger
        return Mono.just(ResponseEntity.badRequest().build());
    }
}
```

### Paso 4: Definir componentes OpenAPI

```java
// api/components/OrderRequest.java
package com.canals.ordermanagement.api.components;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.UUID;

@Schema(
    name = "OrderRequest",
    description = "Request to create a new order",
    example = """
        {
          "customerId": "550e8400-e29b-41d4-a716-446655440000",
          "customerName": "John Doe",
          "shippingAddress": {
            "street": "123 Main St",
            "city": "New York",
            "country": "USA",
            "zip": "10001"
          },
          "items": [
            {
              "productId": "550e8400-e29b-41d4-a716-446655440001",
              "quantity": 2
            }
          ],
          "creditCard": "4111111111111111"
        }
    """
)
public record OrderRequest(
    @Schema(
        description = "Unique customer identifier",
        example = "550e8400-e29b-41d4-a716-446655440000",
        required = true
    )
    UUID customerId,

    @Schema(
        description = "Customer full name",
        example = "John Doe",
        minLength = 1,
        maxLength = 255,
        required = true
    )
    String customerName,

    @Schema(
        description = "Shipping address details",
        required = true
    )
    ShippingAddressRequest shippingAddress,

    @Schema(
        description = "Order items",
        minItems = 1,
        required = true
    )
    List<OrderItemRequest> items,

    @Schema(
        description = "Credit card number (no validation, mock)",
        example = "4111111111111111",
        required = true
    )
    String creditCard
) {}
```

```java
// api/components/OrderResponse.java
package com.canals.ordermanagement.api.components;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(
    name = "OrderResponse",
    description = "Successfully created order",
    example = """
        {
          "id": "550e8400-e29b-41d4-a716-446655440000",
          "customerId": "550e8400-e29b-41d4-a716-446655440001",
          "customerName": "John Doe",
          "warehouseId": "550e8400-e29b-41d4-a716-446655440002",
          "status": "CONFIRMED",
          "totalAmount": {
            "amount": "1059.97",
            "currency": "USD"
          },
          "paymentTransactionId": "txn_1234567890",
          "createdAt": "2026-08-22T12:00:00Z"
        }
    """
)
public record OrderResponse(
    @Schema(description = "Order ID", example = "550e8400-e29b-41d4-a716-446655440000")
    UUID id,

    @Schema(description = "Customer ID", example = "550e8400-e29b-41d4-a716-446655440001")
    UUID customerId,

    @Schema(description = "Customer name", example = "John Doe")
    String customerName,

    @Schema(description = "Selected warehouse ID")
    UUID warehouseId,

    @Schema(description = "Order status", example = "CONFIRMED", allowableValues = {"PENDING", "CONFIRMED", "PAYMENT_FAILED"})
    String status,

    @Schema(description = "Total order amount")
    MoneyResponse totalAmount,

    @Schema(description = "Payment transaction ID")
    String paymentTransactionId,

    @Schema(description = "Order creation timestamp")
    Instant createdAt
) {}
```

```java
// api/components/ErrorResponse.java
package com.canals.ordermanagement.api.components;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "ErrorResponse",
    description = "Error response",
    example = """
        {
          "error": "PAYMENT_FAILED",
          "message": "Payment was declined",
          "timestamp": "2026-08-22T12:00:00Z"
        }
    """
)
public record ErrorResponse(
    @Schema(description = "Error code", example = "PAYMENT_FAILED")
    String error,

    @Schema(description = "Error message", example = "Payment was declined")
    String message,

    @Schema(description = "Timestamp when error occurred")
    String timestamp
) {}
```

### Paso 5: Configurar OpenAPI en Spring

```java
// config/OpenApiConfig.java
package com.canals.ordermanagement.application.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Order Management API")
                .version("1.0.0")
                .description("E-commerce order management system")
                .contact(new Contact()
                    .name("API Support")
                    .email("support@canals.com")
                    .url("https://canals.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0.html")))
            .addServersItem(new Server()
                .url("http://localhost:8080")
                .description("Local environment"))
            .addServersItem(new Server()
                .url("https://api.canals.com")
                .description("Production environment"));
    }
}
```

### Paso 6: Registrar Handler en Router

```java
// config/WebConfig.java
@Configuration
public class WebConfig {

    @Bean
    public RouterFunction<ServerResponse> routes(OrderHandler handler) {
        return route(POST("/orders"), request ->
            handler.createOrder(request.bodyToMono(OrderRequest.class))
                .flatMap(response -> ServerResponse.ok().bodyValue(response))
        );
    }
}
```

---

## Componentes OpenAPI explicados

| Componente | Qué es | Dónde va |
|------------|--------|----------|
| **@Schema** | Describe estructura de datos | En DTOs/records |
| **@Operation** | Documenta un endpoint | En interfaz API |
| **@ApiResponse** | Respuestas posibles (201, 402, etc.) | En interfaz API |
| **@Parameter** | Describe parámetros | En interfaz API |
| **@Tag** | Agrupa endpoints en categorías | En interfaz API |
| **@Content** | Define formato de respuesta | En @ApiResponse |

---

## Ventajas de esta arquitectura

✅ **Separación de concerns**: Documentación ≠ Lógica  
✅ **DTOs reutilizables**: Un tipo de dato, una definición  
✅ **Mantenimiento fácil**: Cambiar API = cambiar interfaz  
✅ **OpenAPI válido**: Genera spec.json correcto  
✅ **Swagger UI automático**: http://localhost:8080/swagger-ui.html  
✅ **Integración con herramientas**: PostMan, Insomnia, etc.

---

## URL de Swagger/OpenAPI

Después de configurar, accede a:
- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **OpenAPI JSON**: http://localhost:8080/v3/api-docs
- **OpenAPI YAML**: http://localhost:8080/v3/api-docs.yaml

---

## Próximos pasos

1. Agregar dependencia `springdoc-openapi-starter-webflux-ui`
2. Crear interfaz `OrderApi`
3. Crear componentes en carpeta `api/components/`
4. Implementar `OrderHandler`
5. Configurar `OpenApiConfig`

¿Quieres que lo implemente en tu proyecto?
