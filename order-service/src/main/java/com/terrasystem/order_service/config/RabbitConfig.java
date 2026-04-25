package com.terrasystem.order_service.config;

// Queue representa a fila no RabbitMQ que será declarada (criada se não existir)
import org.springframework.amqp.core.Queue;

// RabbitTemplate é o objecto que o Spring usa para enviar mensagens ao RabbitMQ
import org.springframework.amqp.rabbit.core.RabbitTemplate;

// ConnectionFactory gere a ligação TCP ao broker RabbitMQ
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

// JacksonJsonMessageConverter converte objectos Java -> JSON antes de enviar
// Versão actual (Jackson 3, Spring AMQP 4.0+), substituta do Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @Configuration indica ao Spring que esta classe declara beans geridos
@Configuration
public class RabbitConfig {

    // Nome da fila partilhado com o OrderController para evitar repetição da string
    public static final String ORDER_QUEUE = "order-queue";

    // -------------------------------------------------------------------------
    // DECLARAÇÃO DA FILA
    // Ao iniciar, o Spring AMQP verifica se a fila já existe no RabbitMQ.
    // Se não existir, cria-a com as propriedades aqui definidas.
    // Se já existir, apenas a verifica (não a sobrescreve).
    // -------------------------------------------------------------------------
    @Bean
    public Queue orderQueue() {
        // Parâmetros: (nome da fila, durable)
        // durable = true -> a fila persiste mesmo que o RabbitMQ seja reiniciado
        return new Queue(ORDER_QUEUE, true);
    }

    // -------------------------------------------------------------------------
    // CONVERTER: Java -> JSON -> bytes
    // Sem converter, o RabbitTemplate enviaria uma representação binária do
    // objecto Java (Java serialization), que é frágil e não interoperável.
    // Com o JacksonJsonMessageConverter, o objecto é serializado em JSON antes
    // de ser enviado — qualquer consumidor que entenda JSON pode ler a mensagem.
    // -------------------------------------------------------------------------
    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    // -------------------------------------------------------------------------
    // RABBITTEMPLATE: o objecto que envia mensagens
    // Configuramos manualmente aqui para associar o converter.
    // O Spring Boot auto-configura um RabbitTemplate por omissão, mas sem o
    // converter JSON — por isso substituímos com este bean.
    // -------------------------------------------------------------------------
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        // Associa o converter: rabbitTemplate.convertAndSend() serializa agora em JSON
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }
}
