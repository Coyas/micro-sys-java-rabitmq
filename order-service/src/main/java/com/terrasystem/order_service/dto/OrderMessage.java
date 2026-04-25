package com.terrasystem.order_service.dto;

// DTO (Data Transfer Object) — objeto que representa a mensagem trafegada pelo RabbitMQ.
//
// "record" é um recurso do Java 16+: gera automaticamente construtor, getters,
// equals, hashCode e toString — ideal para objetos imutáveis como mensagens de fila.
//
// O Jackson serializa este record para JSON usando os nomes dos campos como chaves:
// OrderMessage(1L, "Ana", 99.9) → {"orderId":1,"customerName":"Ana","amount":99.9}
//
// O notification-service tem um record idêntico para desserializar a mesma estrutura.
public record OrderMessage(Long orderId, String customerName, Double amount) {
}
