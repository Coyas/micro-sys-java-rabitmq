package com.terrasystem.order_service.dto;

// DTO (Data Transfer Object) — objecto cujo único propósito é transportar dados entre sistemas.
// Representa a mensagem enviada pelo order-service para o RabbitMQ.
//
// "record" é uma funcionalidade do Java 16+: gera automaticamente construtor, getters,
// equals, hashCode e toString — ideal para objectos imutáveis como mensagens de fila.
//
// O Jackson serializa este record para JSON usando os nomes dos campos como chaves:
// OrderMessage(1L, "Alice", 9.9) -> {"orderId":1,"customerName":"Alice","amount":9.9}
//
// O notification-service tem um record idêntico para desserializar a mesma estrutura.
public record OrderMessage(Long orderId, String customerName, Double amount) {
}
