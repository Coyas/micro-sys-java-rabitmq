package com.terrasystem.notification_service;

import com.terrasystem.notification_service.dto.OrderMessage;
import com.terrasystem.notification_service.listener.OrderListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

// TIPO: Teste unitário do listener do notification-service.
// Não sobe Spring nem RabbitMQ — testa só a lógica do OrderListener isolado.
@ExtendWith(MockitoExtension.class)
class OrderListenerTest {

    // OrderListener não tem dependências injectadas, mas @InjectMocks ainda é usado
    // para criar a instância — mantém o padrão consistente com outros testes.
    @InjectMocks
    private OrderListener orderListener;

    @Test
    void deveProcessarEncomendaSemLancarExcepcao() {
        OrderMessage msg = new OrderMessage(1L, "Alice", 9.9);

        // assertDoesNotThrow garante que o método não lança nenhuma excepção.
        // Útil para confirmar que o listener não quebra ao receber uma mensagem válida.
        assertDoesNotThrow(() -> orderListener.receiveOrder(msg));
    }

    @Test
    void deveImprimirDadosDaEncomendaNoLog() {
        // Redireciona o System.out para um buffer em memória,
        // assim conseguimos capturar e verificar o que foi impresso no console.
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        System.setOut(new PrintStream(output));

        orderListener.receiveOrder(new OrderMessage(7L, "Bob", 250.0));

        // Restaura o System.out original após capturar a saída.
        System.setOut(System.out);

        // Verifica se os dados da encomenda apareceram no log impresso.
        String log = output.toString();
        assertThat(log).contains("id=7");
        assertThat(log).contains("cliente=Bob");
        assertThat(log).contains("250.0");
    }
}
