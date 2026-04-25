package com.terrasystem.notification_service.listener;

import com.terrasystem.notification_service.config.RabbitConfig;
import com.terrasystem.notification_service.dto.OrderMessage;

// RabbitListener é a anotação que marca um método como consumidor de uma fila
import org.springframework.amqp.rabbit.annotation.RabbitListener;

import org.springframework.stereotype.Component;

// @Component registra esta classe como um bean gerenciado pelo Spring,
// ativando o @RabbitListener definido abaixo
@Component
public class OrderListener {

    // -------------------------------------------------------------------------
    // COMO O @RabbitListener FUNCIONA?
    //
    // O Spring cria em segundo plano um "listener container" — uma thread que
    // fica conectada ao RabbitMQ e aguarda mensagens na fila configurada.
    //
    // Quando uma mensagem chega:
    //   1. O JacksonJsonMessageConverter (declarado em RabbitConfig) converte
    //      os bytes JSON em um objeto OrderMessage
    //   2. O Spring chama este método passando o objeto pronto
    //   3. Após o método retornar sem exceção, o RabbitMQ recebe um ACK
    //      (acknowledgement) e remove a mensagem da fila
    //   4. Se o método lançar exceção, a mensagem pode ser reenfileirada
    //      (dependendo da configuração de retry)
    // -------------------------------------------------------------------------
    @RabbitListener(queues = RabbitConfig.ORDER_QUEUE)
    public void receiveOrder(OrderMessage orderMessage) {
        // Aqui entra a lógica de notificação: e-mail, SMS, log, etc.
        // Por enquanto apenas imprimimos para confirmar que a mensagem chegou.
        System.out.println("[notification-service] Pedido recebido:"
                + " id="       + orderMessage.orderId()
                + " cliente="  + orderMessage.customerName()
                + " valor=R$"  + orderMessage.amount());
    }
}
