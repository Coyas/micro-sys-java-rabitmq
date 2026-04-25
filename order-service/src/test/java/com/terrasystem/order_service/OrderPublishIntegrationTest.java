package com.terrasystem.order_service;

import com.terrasystem.order_service.config.RabbitConfig;
import com.terrasystem.order_service.controller.OrderController;
import com.terrasystem.order_service.dto.OrderMessage;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;

import static org.assertj.core.api.Assertions.assertThat;

// TIPO: Teste de integração — sobe o Spring completo e um RabbitMQ real dentro de um container Docker.
// Diferença do teste unitário: aqui testamos se as peças funcionam juntas de verdade.
// Requer Docker rodando na máquina.
@SpringBootTest // Sobe o contexto Spring completo (todos os beans, configurações, etc.)
class OrderPublishIntegrationTest {

    // Testcontainers sobe um container Docker com RabbitMQ antes dos testes rodarem.
    // withExposedPorts(5672) expõe a porta AMQP do RabbitMQ para o teste acessar.
    static GenericContainer<?> rabbitmq = new GenericContainer<>("rabbitmq:4-management")
            .withExposedPorts(5672);

    // Bloco estático roda uma vez antes de qualquer teste da classe.
    // Inicia o container aqui para que ele já esteja pronto quando o Spring subir.
    static {
        rabbitmq.start();
    }

    // @DynamicPropertySource sobrescreve as propriedades do application.properties em tempo de teste.
    // Como o Testcontainers atribui uma porta aleatória ao container, precisamos informar
    // ao Spring qual host e porta usar — sem isso ele tentaria conectar no localhost:5672 padrão.
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitmq::getHost);
        registry.add("spring.rabbitmq.port", () -> rabbitmq.getMappedPort(5672));
    }

    // @Autowired injeta o bean real do Spring — aqui é o controller e o template reais,
    // não mocks. Isso é o que diferencia o teste de integração do unitário.
    @Autowired
    private OrderController orderController;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Test
    void devePublicarEncomendaNaFila() {
        // ARRANGE
        OrderMessage order = new OrderMessage(1L, "Alice", 9.9);

        // ACT — chama o endpoint real que publica na fila real do RabbitMQ
        ResponseEntity<String> response = orderController.createOrder(order);

        // ASSERT — verifica a resposta HTTP
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("id=1");

        // Confirmação extra: puxa a mensagem da fila para garantir que ela chegou lá de verdade.
        // receiveAndConvert bloqueia até 3000ms esperando uma mensagem — se a fila estiver vazia
        // após esse tempo, retorna null e o teste falha no assertThat abaixo.
        OrderMessage received = (OrderMessage) rabbitTemplate
                .receiveAndConvert(RabbitConfig.ORDER_QUEUE, 3000);

        assertThat(received).isNotNull();
        assertThat(received.orderId()).isEqualTo(1L);
        assertThat(received.customerName()).isEqualTo("Alice");
        assertThat(received.amount()).isEqualTo(9.9);
    }
}
