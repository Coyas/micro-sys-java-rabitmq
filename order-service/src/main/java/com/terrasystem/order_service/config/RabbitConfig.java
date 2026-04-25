package com.terrasystem.order_service.config;

// Queue representa a fila no RabbitMQ que será declarada (criada se não existir)
import org.springframework.amqp.core.Queue;

// RabbitTemplate é o objeto que o Spring usa para enviar mensagens ao RabbitMQ
import org.springframework.amqp.rabbit.core.RabbitTemplate;

// ConnectionFactory gerencia a conexão TCP com o broker RabbitMQ
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

// JacksonJsonMessageConverter converte objetos Java → JSON antes de enviar
// É a versão atual (Jackson 3, Spring AMQP 4.0+), substituta do Jackson2JsonMessageConverter
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// @Configuration indica ao Spring que esta classe declara beans gerenciados
@Configuration
public class RabbitConfig {

    // Nome da fila compartilhado com o OrderController para evitar repetição de string
    public static final String ORDER_QUEUE = "order-queue";

    // -------------------------------------------------------------------------
    // DECLARAÇÃO DA FILA
    // Ao iniciar, o Spring AMQP verifica se a fila já existe no RabbitMQ.
    // Se não existir, ele a cria com as propriedades definidas aqui.
    // Se já existir, ele apenas a verifica (não sobrescreve).
    // -------------------------------------------------------------------------
    @Bean
    public Queue orderQueue() {
        // Parâmetros: (nome da fila, durable)
        // durable = true → a fila persiste mesmo se o RabbitMQ reiniciar
        return new Queue(ORDER_QUEUE, true);
    }

    // -------------------------------------------------------------------------
    // CONVERTER: Java → JSON → bytes
    // Sem converter, o RabbitTemplate enviaria uma representação binária do
    // objeto Java (Java serialization), que é frágil e não interoperável.
    // Com o JacksonJsonMessageConverter, o objeto é serializado em JSON antes
    // de ser enviado — qualquer consumidor que entenda JSON pode ler a mensagem.
    // -------------------------------------------------------------------------
    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    // -------------------------------------------------------------------------
    // RABBITTEMPLATE: o objeto que envia mensagens
    // Precisamos configurá-lo manualmente aqui para associar o converter.
    // O Spring Boot auto-configura um RabbitTemplate padrão, mas sem o
    // converter JSON — por isso sobrescrevemos com este bean.
    // -------------------------------------------------------------------------
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        // Associa o converter: agora rabbitTemplate.convertAndSend() serializa em JSON
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }
}
