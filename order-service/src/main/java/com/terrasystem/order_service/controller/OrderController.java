package com.terrasystem.order_service.controller;

// RabbitTemplate é injetado aqui para publicar mensagens na fila
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import org.springframework.web.bind.annotation.*;
import com.terrasystem.order_service.config.RabbitConfig;
import com.terrasystem.order_service.dto.OrderMessage;
import org.springframework.http.ResponseEntity;

// @RestController combina @Controller + @ResponseBody:
// todos os métodos retornam dados (JSON/texto) diretamente na resposta HTTP
@RestController
// @RequestMapping define o prefixo da URL para todos os endpoints desta classe
@RequestMapping("/orders")
public class OrderController {

    // RabbitTemplate é o objeto do Spring para interagir com o RabbitMQ
    // (enviar mensagens, receber, etc.)
    private final RabbitTemplate rabbitTemplate;

    // Injeção de dependência via construtor — o Spring passa o RabbitTemplate
    // configurado em RabbitConfig automaticamente ao criar este controller
    public OrderController(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    // -------------------------------------------------------------------------
    // FLUXO COMPLETO AO RECEBER POST /orders:
    //
    //  1. HTTP chega com body JSON: {"orderId":1,"customerName":"Ana","amount":99.9}
    //  2. @RequestBody desserializa o JSON em um objeto OrderMessage
    //  3. convertAndSend() serializa o objeto de volta para JSON e publica na fila
    //     (usa o JacksonJsonMessageConverter configurado no RabbitConfig)
    //  4. O order-service responde HTTP 200 imediatamente — não espera o consumer
    //     Isso é a essência do processamento assíncrono: quem publica não sabe
    //     quando nem quem vai processar a mensagem.
    // -------------------------------------------------------------------------
    @PostMapping
    public ResponseEntity<String> createOrder(@RequestBody OrderMessage orderMessage) {
        // Parâmetros: (nome da fila, objeto a publicar)
        // O converter transforma orderMessage em JSON antes de enviar
        rabbitTemplate.convertAndSend(RabbitConfig.ORDER_QUEUE, orderMessage);
        return ResponseEntity.ok("Pedido publicado na fila: id=" + orderMessage.orderId());
    }
}
