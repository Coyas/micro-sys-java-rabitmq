package com.terrasystem.order_service.controller;

// RabbitTemplate é injectado aqui para publicar mensagens na fila
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.web.bind.annotation.*;
import com.terrasystem.order_service.config.RabbitConfig;
import com.terrasystem.order_service.dto.OrderMessage;
import org.springframework.http.ResponseEntity;

// @RestController combina @Controller + @ResponseBody:
// todos os métodos devolvem dados (JSON/texto) directamente na resposta HTTP
@RestController
// @RequestMapping define o prefixo do URL para todos os endpoints desta classe
@RequestMapping("/orders")
public class OrderController {

    // RabbitTemplate é o objecto do Spring para interagir com o RabbitMQ (enviar, receber, etc.)
    private final RabbitTemplate rabbitTemplate;

    // Injecção de dependência via construtor — o Spring passa o RabbitTemplate
    // configurado em RabbitConfig automaticamente ao criar este controller
    public OrderController(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // -------------------------------------------------------------------------
    // FLUXO COMPLETO AO RECEBER POST /orders:
    //
    //  1. HTTP chega com body JSON: {"orderId":1,"customerName":"Alice","amount":9.9}
    //  2. @RequestBody desserializa o JSON num objecto OrderMessage
    //  3. convertAndSend() serializa o objecto para JSON e publica na fila
    //     (usa o JacksonJsonMessageConverter configurado no RabbitConfig)
    //  4. O order-service responde HTTP 200 imediatamente — não aguarda o consumer
    //     Esta é a essência do processamento assíncrono: quem publica não sabe
    //     quando nem quem vai processar a mensagem.
    // -------------------------------------------------------------------------
    @PostMapping
    public ResponseEntity<String> createOrder(@RequestBody OrderMessage orderMessage) {
        // Parâmetros: (nome da fila, objecto a publicar)
        // O converter transforma o orderMessage em JSON antes de enviar
        rabbitTemplate.convertAndSend(RabbitConfig.ORDER_QUEUE, orderMessage);
        return ResponseEntity.ok("Encomenda publicada na fila: id=" + orderMessage.orderId());
    }
}
