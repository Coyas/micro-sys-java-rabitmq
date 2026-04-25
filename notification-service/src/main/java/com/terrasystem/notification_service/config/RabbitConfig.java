package com.terrasystem.notification_service.config;

// Queue representa uma fila no RabbitMQ — onde as mensagens ficam armazenadas
import org.springframework.amqp.core.Queue;

// JacksonJsonMessageConverter converte automaticamente JSON (bytes) ↔ objeto Java
// É a versão atual (Jackson 3, Spring AMQP 4.0+), substituta do Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @Configuration indica ao Spring que esta classe declara beans — objetos gerenciados
// pelo container do Spring e injetados automaticamente onde necessário
@Configuration
public class RabbitConfig {

    // Constante com o nome da fila, usada aqui e no listener para evitar repetição de string
    public static final String ORDER_QUEUE = "order-queue";

    // -------------------------------------------------------------------------
    // O QUE É UMA FILA NO RABBITMQ?
    // Uma fila é um buffer intermediário: o order-service deposita mensagens nela
    // e o notification-service as consome. Se o consumidor estiver offline, as
    // mensagens ficam esperando na fila até ele voltar.
    // -------------------------------------------------------------------------
    @Bean
    public Queue orderQueue() {
        // Parâmetros: (nome da fila, durable)
        // durable = true  → a fila persiste mesmo se o RabbitMQ reiniciar
        // durable = false → a fila é apagada ao reiniciar (só para testes rápidos)
        return new Queue(ORDER_QUEUE, true);
    }

    // -------------------------------------------------------------------------
    // POR QUE PRECISAMOS DE UM CONVERTER?
    // O RabbitMQ trafega mensagens como bytes brutos. Sem converter, você receberia
    // um array de bytes e teria que fazer o parsing manual do JSON.
    // Com o JacksonJsonMessageConverter, o Spring faz isso automaticamente:
    //   bytes brutos → JSON → OrderMessage (objeto Java)
    //
    // O Spring Boot detecta este bean e o aplica automaticamente ao listener
    // container — não precisamos configurar a factory do listener manualmente.
    // -------------------------------------------------------------------------
    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        // O construtor sem argumentos confia em todos os pacotes ("*"),
        // o que é suficiente para um ambiente interno controlado como este.
        return new JacksonJsonMessageConverter();
    }
}
