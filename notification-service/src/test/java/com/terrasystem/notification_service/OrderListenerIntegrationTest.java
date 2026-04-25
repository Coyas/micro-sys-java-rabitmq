package com.terrasystem.notification_service;

import com.terrasystem.notification_service.config.RabbitConfig;
import com.terrasystem.notification_service.dto.OrderMessage;
import com.terrasystem.notification_service.listener.OrderListener;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.testcontainers.containers.GenericContainer;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.verify;

// TIPO: Teste de integração do notification-service.
// Sobe o Spring completo e um RabbitMQ real via Docker para testar o fluxo assíncrono de ponta a ponta:
// publicar uma mensagem na fila → listener recebê-la automaticamente.
@SpringBootTest
class OrderListenerIntegrationTest {

    // Testcontainers sobe um container Docker com RabbitMQ antes dos testes.
    static GenericContainer<?> rabbitmq = new GenericContainer<>("rabbitmq:4-management")
            .withExposedPorts(5672);

    static {
        rabbitmq.start(); // Inicia o container uma vez antes de qualquer teste da classe
    }

    // Sobrescreve host e porta do RabbitMQ no Spring para apontar para o container Docker.
    // Sem isso, o Spring tentaria conectar no localhost:5672 e falharia.
    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.rabbitmq.host", rabbitmq::getHost);
        registry.add("spring.rabbitmq.port", () -> rabbitmq.getMappedPort(5672));
    }

    // RabbitTemplate real do Spring — usado para publicar mensagens na fila durante o teste.
    @Autowired
    private RabbitTemplate rabbitTemplate;

    // @MockitoSpyBean é diferente de @Mock:
    // — @Mock cria um objeto completamente falso que não faz nada.
    // — @MockitoSpyBean envolve o bean REAL do Spring com um "espião" do Mockito.
    // O listener real continua funcionando, mas o Mockito grava as chamadas recebidas
    // para que possamos usar verify() depois.
    @MockitoSpyBean
    private OrderListener orderListener;

    @Test
    void deveReceberMensagemPublicadaNaFila() {
        OrderMessage msg = new OrderMessage(1L, "Alice", 9.9);

        // Publica a mensagem na fila real do RabbitMQ (via container Docker).
        rabbitTemplate.convertAndSend(RabbitConfig.ORDER_QUEUE, msg);

        // Como o @RabbitListener processa mensagens de forma assíncrona (em outra thread),
        // não podemos fazer assertThat imediatamente — a mensagem pode ainda não ter chegado.
        // Awaitility resolve isso: fica a verificar a condição a cada 100ms por até 5 segundos.
        // Quando a condição for satisfeita (listener chamado), o teste passa.
        // Se passar 5 segundos sem o listener ser chamado, o teste falha com timeout.
        await().atMost(5, SECONDS)
               .untilAsserted(() -> verify(orderListener).receiveOrder(msg));
    }
}
