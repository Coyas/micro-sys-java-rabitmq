package com.terrasystem.order_service;

import com.terrasystem.order_service.controller.OrderController;
import com.terrasystem.order_service.dto.OrderMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

// TIPO: Teste unitário — testa só o OrderController, sem subir o Spring nem o RabbitMQ de verdade.
// Mockito substitui as dependências reais por objetos falsos (mocks) que você controla.
@ExtendWith(MockitoExtension.class) // Activa o Mockito nesta classe de teste
class OrderControllerTest {

    // @Mock cria um RabbitTemplate falso — ele não envia nada para nenhuma fila.
    // Serve para isolar o teste: não queremos depender do RabbitMQ aqui.
    @Mock
    private RabbitTemplate rabbitTemplate;

    // @InjectMocks cria o OrderController real e injeta o mock acima nele automaticamente.
    // É equivalente a fazer: new OrderController(rabbitTemplate)
    @InjectMocks
    private OrderController controller;

    // @Test marca o método como um caso de teste — o JUnit vai executá-lo automaticamente.
    @Test
    void deveRetornarOkAoPublicarEncomenda() {
        // ARRANGE — prepara os dados de entrada
        OrderMessage msg = new OrderMessage(1L, "Alice", 9.9);

        // ACT — executa a ação que queremos testar
        ResponseEntity<String> response = controller.createOrder(msg);

        // ASSERT — verifica se o resultado é o esperado
        // Aqui confirmamos que o endpoint retornou HTTP 200 OK
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        // E que o corpo da resposta menciona o id da encomenda
        assertThat(response.getBody()).contains("id=1");
    }

    @Test
    void devePublicarMensagemNaFilaCorrecta() {
        OrderMessage msg = new OrderMessage(42L, "Bob", 250.0);

        controller.createOrder(msg);

        // verify() confirma que o método convertAndSend foi chamado com os argumentos certos.
        // Como o rabbitTemplate é um mock, ele grava todas as chamadas recebidas.
        // Se o controller não tivesse chamado convertAndSend, este teste falharia.
        verify(rabbitTemplate).convertAndSend("order-queue", msg);
    }
}
