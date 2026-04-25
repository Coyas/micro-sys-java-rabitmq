package com.terrasystem.notification_service.listener;

import com.terrasystem.notification_service.config.RabbitConfig;
import com.terrasystem.notification_service.dto.OrderMessage;

// @RabbitListener marca um método como consumidor de uma fila
import org.springframework.amqp.rabbit.annotation.RabbitListener;

import org.springframework.stereotype.Component;

// @Component regista esta classe como um bean gerido pelo Spring,
// activando o @RabbitListener definido abaixo
@Component
public class OrderListener {

    // -------------------------------------------------------------------------
    // COMO O @RabbitListener FUNCIONA:
    //
    // O Spring cria em segundo plano um listener container — uma thread que fica
    // ligada ao RabbitMQ à espera de mensagens na fila configurada.
    //
    // Quando uma mensagem chega:
    //   1. O JacksonJsonMessageConverter (declarado em RabbitConfig) converte
    //      os bytes JSON num objecto OrderMessage
    //   2. O Spring invoca este método com o objecto já pronto
    //   3. Após o método terminar sem excepção, o RabbitMQ recebe um ACK
    //      (acknowledgement) e remove a mensagem da fila
    //   4. Se o método lançar uma excepção, a mensagem pode ser reenfileirada
    //      (dependendo da configuração de retry)
    // -------------------------------------------------------------------------
    @RabbitListener(queues = RabbitConfig.ORDER_QUEUE)
    public void receiveOrder(OrderMessage orderMessage) {
        // Aqui entra a lógica de notificação: e-mail, SMS, registo, etc.
        // Por enquanto apenas imprimimos para confirmar que a mensagem chegou.
        System.out.println("[notification-service] Encomenda recebida:"
                + " id="       + orderMessage.orderId()
                + " cliente="  + orderMessage.customerName()
                + " valor=€"   + orderMessage.amount());
    }
}
