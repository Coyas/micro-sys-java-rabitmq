package com.terrasystem.notification_service.config;

// Queue representa uma fila no RabbitMQ — onde as mensagens ficam armazenadas até serem consumidas
import org.springframework.amqp.core.Queue;

// JacksonJsonMessageConverter converte automaticamente JSON (bytes) <-> objecto Java
// É a versão actual (Jackson 3, Spring AMQP 4.0+), substituta do Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @Configuration indica ao Spring que esta classe declara beans — objectos geridos
// pelo container do Spring e injectados automaticamente onde necessário
@Configuration
public class RabbitConfig {

    // Constante com o nome da fila, reutilizada no listener para evitar repetição da string
    public static final String ORDER_QUEUE = "order-queue";

    // -------------------------------------------------------------------------
    // O QUE É UMA FILA NO RABBITMQ?
    // Uma fila é um buffer intermédio: o order-service deposita mensagens nela
    // e o notification-service consome-as. Se o consumidor estiver offline, as
    // mensagens ficam à espera na fila até ele voltar.
    // -------------------------------------------------------------------------
    @Bean
    public Queue orderQueue() {
        // Parâmetros: (nome da fila, durable)
        // durable = true  -> a fila persiste mesmo que o RabbitMQ seja reiniciado
        // durable = false -> a fila é eliminada ao reiniciar (apenas para testes rápidos)
        return new Queue(ORDER_QUEUE, true);
    }

    // -------------------------------------------------------------------------
    // PORQUE PRECISAMOS DE UM CONVERTER?
    // O RabbitMQ transmite mensagens como bytes brutos. Sem converter receberíamos
    // um array de bytes e teríamos de fazer o parsing do JSON manualmente.
    // Com o JacksonJsonMessageConverter, o Spring faz isso automaticamente:
    //   bytes brutos -> JSON -> OrderMessage (objecto Java)
    //
    // O Spring Boot detecta este bean e aplica-o automaticamente ao listener
    // container — não é necessário configurar a factory do listener manualmente.
    // -------------------------------------------------------------------------
    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        // O construtor sem argumentos confia em todos os pacotes ("*"),
        // o que é suficiente para um ambiente interno controlado como este.
        return new JacksonJsonMessageConverter();
    }
}
