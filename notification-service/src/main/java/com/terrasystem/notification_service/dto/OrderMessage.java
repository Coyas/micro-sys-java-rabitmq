package com.terrasystem.notification_service.dto;

// DTO (Data Transfer Object) — objeto cujo único propósito é carregar dados entre sistemas.
// Aqui representa a mensagem que sai do order-service e chega ao notification-service.
//
// "record" é um recurso do Java 16+: gera automaticamente construtor, getters,
// equals, hashCode e toString — ideal para objetos imutáveis como mensagens.
//
// IMPORTANTE: os campos devem ter os mesmos nomes e tipos do OrderMessage do
// order-service, pois o Jackson usa esses nomes para fazer o parse do JSON.
public record OrderMessage(Long orderId, String customerName, Double amount) {
}
