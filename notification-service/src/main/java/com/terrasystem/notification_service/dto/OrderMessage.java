package com.terrasystem.notification_service.dto;

// DTO (Data Transfer Object) — objecto cujo único propósito é transportar dados entre sistemas.
// Representa a mensagem que chega do order-service via RabbitMQ.
//
// "record" é uma funcionalidade do Java 16+: gera automaticamente construtor, getters,
// equals, hashCode e toString — ideal para objectos imutáveis como mensagens de fila.
//
// IMPORTANTE: os nomes e tipos dos campos têm de coincidir com o OrderMessage do
// order-service, pois o Jackson usa esses nomes para fazer o parse do JSON.
public record OrderMessage(Long orderId, String customerName, Double amount) {
}
