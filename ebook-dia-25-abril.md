# Microsserviços com Java, Spring Boot e RabbitMQ
### O que construí hoje — 25 de Abril de 2026

---

## Índice

1. [Visão Geral do Projecto](#1-visão-geral-do-projecto)
2. [Arquitectura do Sistema](#2-arquitectura-do-sistema)
3. [order-service — Publicar mensagens](#3-order-service--publicar-mensagens)
4. [notification-service — Consumir mensagens](#4-notification-service--consumir-mensagens)
5. [Serialização JSON com Jackson](#5-serialização-json-com-jackson)
6. [Docker Compose — Subir tudo junto](#6-docker-compose--subir-tudo-junto)
7. [Escalar instâncias com replicas](#7-escalar-instâncias-com-replicas)
8. [Script de teste automatizado](#8-script-de-teste-automatizado)
9. [Docker faz load balancing automático?](#9-docker-faz-load-balancing-automático)
10. [Próximos passos](#10-próximos-passos)

---

## 1. Visão Geral do Projecto

Construí um sistema de microsserviços orientado a eventos usando:

| Tecnologia | Versão | Papel |
|---|---|---|
| Java | 17 | Linguagem |
| Spring Boot | 4.0.5 | Framework dos serviços |
| Spring AMQP | 4.0+ | Integração com RabbitMQ |
| RabbitMQ | 4 | Message broker |
| Docker Compose | — | Orquestração local |
| Gradle | 9.4.1 | Build tool |

**Dois serviços comunicam-se de forma assíncrona via fila de mensagens:**

```
HTTP Client → order-service → [order-queue] → notification-service
```

O `order-service` não sabe quando nem quem vai processar a mensagem. É essa a essência do processamento assíncrono.

---

## 2. Arquitectura do Sistema

```
HTTP Client
    │
    ▼ POST /orders  {"orderId":1,"customerName":"Alice","amount":9.9}
    │
OrderController
    │  @RequestBody → OrderMessage(record)
    ▼
RabbitTemplate.convertAndSend()
    │  JacksonJsonMessageConverter → JSON bytes
    ▼
[order-queue]  ← fila durável no RabbitMQ
    │
    ▼  JacksonJsonMessageConverter → OrderMessage(record)
OrderListener.receiveOrder()
    │
    ▼  ACK → mensagem removida da fila
System.out.println("[notification-service] Encomenda recebida: ...")
```

### Portas dos serviços

| Serviço | Porta |
|---|---|
| order-service | 8084 |
| notification-service | 8082 (sem exposição externa) |
| RabbitMQ AMQP | 5672 |
| RabbitMQ Management UI | 15672 |

---

## 3. order-service — Publicar mensagens

### OrderMessage (DTO)

```java
public record OrderMessage(Long orderId, String customerName, Double amount) {
}
```

Um `record` Java (Java 16+) é a forma ideal para mensagens de fila:
- Imutável por definição
- Gera automaticamente construtor, getters, `equals`, `hashCode` e `toString`
- O Jackson serializa os campos directamente para JSON:

```
OrderMessage(1L, "Alice", 9.9)  →  {"orderId":1,"customerName":"Alice","amount":9.9}
```

### RabbitConfig

```java
@Configuration
public class RabbitConfig {

    public static final String ORDER_QUEUE = "order-queue";

    @Bean
    public Queue orderQueue() {
        return new Queue(ORDER_QUEUE, true);  // durable = true
    }

    @Bean
    public JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
            JacksonJsonMessageConverter messageConverter) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(messageConverter);
        return rabbitTemplate;
    }
}
```

**Por que configurar o `RabbitTemplate` manualmente?**
O Spring Boot auto-configura um `RabbitTemplate` por omissão, mas sem converter JSON. Sobrescrevemos com este bean para associar o `JacksonJsonMessageConverter` — assim o `convertAndSend()` serializa automaticamente em JSON.

**O que é `durable = true`?**
A fila persiste mesmo que o RabbitMQ seja reiniciado. Com `durable = false`, a fila seria eliminada ao reiniciar (útil apenas para testes rápidos).

### OrderController

```java
@RestController
@RequestMapping("/orders")
public class OrderController {

    private final RabbitTemplate rabbitTemplate;

    public OrderController(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @PostMapping
    public ResponseEntity<String> createOrder(@RequestBody OrderMessage orderMessage) {
        rabbitTemplate.convertAndSend(RabbitConfig.ORDER_QUEUE, orderMessage);
        return ResponseEntity.ok("Encomenda publicada na fila: id=" + orderMessage.orderId());
    }
}
```

**Fluxo completo ao receber `POST /orders`:**

1. HTTP chega com body JSON: `{"orderId":1,"customerName":"Alice","amount":9.9}`
2. `@RequestBody` desserializa o JSON num objecto `OrderMessage`
3. `convertAndSend()` serializa o objecto para JSON e publica na fila
4. O `order-service` responde **HTTP 200 imediatamente** — não aguarda o consumer
5. O `notification-service` processa a mensagem de forma independente

---

## 4. notification-service — Consumir mensagens

### Como o `@RabbitListener` funciona

O Spring cria em segundo plano um **listener container** — uma thread que fica ligada ao RabbitMQ à espera de mensagens na fila configurada.

Quando uma mensagem chega:

1. O `JacksonJsonMessageConverter` converte os bytes JSON num objecto `OrderMessage`
2. O Spring invoca o método anotado com o objecto já pronto
3. Após o método terminar sem excepção, o RabbitMQ recebe um **ACK** (acknowledgement) e remove a mensagem da fila
4. Se o método lançar uma excepção, a mensagem pode ser reenfileirada (dependendo da configuração de retry)

### OrderListener

```java
@Component
public class OrderListener {

    @RabbitListener(queues = RabbitConfig.ORDER_QUEUE)
    public void receiveOrder(OrderMessage orderMessage) {
        System.out.println("[notification-service] Encomenda recebida:"
                + " id="      + orderMessage.orderId()
                + " cliente=" + orderMessage.customerName()
                + " valor=€"  + orderMessage.amount());
    }
}
```

Este foi o componente central implementado hoje — transformou o `notification-service` de um esqueleto vazio num consumer funcional.

---

## 5. Serialização JSON com Jackson

### Porquê precisamos de um converter?

O RabbitMQ transmite mensagens como **bytes brutos**. Sem converter:
- O `order-service` enviaria uma representação binária Java (`Java serialization`) — frágil e não interoperável
- O `notification-service` receberia um array de bytes e teria de fazer o parsing do JSON manualmente

Com o `JacksonJsonMessageConverter`:

```
order-service:       OrderMessage  →  JSON bytes  →  [fila]
notification-service:    [fila]  →  JSON bytes  →  OrderMessage
```

### Jackson 3 vs Jackson 2

No Spring AMQP 4.0+ (com Jackson 3), usa-se `JacksonJsonMessageConverter` em vez do antigo `Jackson2JsonMessageConverter`. A API é idêntica mas o nome mudou.

### Contrato entre serviços

O `OrderMessage` do `order-service` e do `notification-service` devem ter **os mesmos nomes e tipos de campos**. O Jackson usa os nomes dos campos como chaves JSON. Se os nomes divergirem, a desserialização falha.

---

## 6. Docker Compose — Subir tudo junto

```yaml
services:
  rabbitmq:
    image: rabbitmq:4-management
    container_name: rabbitmq
    ports:
      - "5672:5672"
      - "15672:15672"

  order-service:
    build: ./order-service
    ports:
      - "8084-8089:8084"
    depends_on:
      - rabbitmq
    environment:
      - SPRING_RABBITMQ_HOST=rabbitmq
      - SPRING_RABBITMQ_PORT=5672
    deploy:
      replicas: 4

  notification-service:
    build: ./notification-service
    depends_on:
      - rabbitmq
    environment:
      - SPRING_RABBITMQ_HOST=rabbitmq
      - SPRING_RABBITMQ_PORT=5672
    deploy:
      replicas: 4
```

**Porquê remover `container_name`?**
Com múltiplas réplicas, cada contentor precisa de um nome único. Definir `container_name` fixo impede o Docker de criar mais do que uma instância.

**Como os serviços encontram o RabbitMQ?**
A variável `SPRING_RABBITMQ_HOST=rabbitmq` substitui o valor por omissão `localhost`. O Docker Compose cria uma rede interna onde os serviços se resolvem pelo nome do serviço (`rabbitmq`, `order-service`, etc.).

**Comando para iniciar:**

```bash
docker-compose up --build
```

---

## 7. Escalar instâncias com replicas

```yaml
deploy:
  replicas: 4
```

Com 4 réplicas do `notification-service`, todas ficam **à escuta na mesma fila**. O RabbitMQ distribui as mensagens entre os consumers activos — cada mensagem vai a **apenas um** consumer.

Isto é o padrão **Competing Consumers**:

```
[order-queue]
    ├── notification-service-1  (recebe mensagem A)
    ├── notification-service-2  (recebe mensagem B)
    ├── notification-service-3  (recebe mensagem C)
    └── notification-service-4  (recebe mensagem D)
```

Ao contrário do `notification-service`, o `order-service` tem 4 réplicas para escalar a **publicação** — mas sem um proxy na frente, o tráfego externo vai sempre para a mesma instância (ver secção 9).

---

## 8. Script de teste automatizado

Criou-se o script `test-orders.sh` para enviar encomendas em loop infinito:

```bash
#!/bin/bash

ORDERS=(
  '{"orderId": 1, "customerName": "Alice",   "amount": 99.90}'
  '{"orderId": 2, "customerName": "Bob",     "amount": 250.00}'
  # ... mais encomendas
)

ID=1
while true; do
  for ORDER in "${ORDERS[@]}"; do
    PAYLOAD=$(echo "$ORDER" | sed "s/\"orderId\": *[0-9]*/\"orderId\": $ID/")
    curl -s -X POST http://localhost:8084/orders \
      -H "Content-Type: application/json" \
      -d "$PAYLOAD"
    ID=$((ID + 1))
  done
done
```

**Para usar:**
```bash
chmod +x test-orders.sh
./test-orders.sh
```

Acompanhar o tráfego na Management UI: [http://localhost:15672](http://localhost:15672) (guest/guest)

---

## 9. Docker faz load balancing automático?

**Não.** Depende da ferramenta:

| Ferramenta | Load Balancing |
|---|---|
| `docker-compose` | Não — cada serviço tem portas fixas |
| `docker swarm` | Sim, nativo via overlay network |
| `Kubernetes` | Sim, via Services (ClusterIP/LoadBalancer) |
| Nginx/Traefik na frente | Sim, mas configurado manualmente |

### O que foi observado hoje

Com 4 réplicas do `order-service` e `docker-compose`, verificou-se que:
- Uma instância tinha ~40% de uso
- As outras três tinham ~8% cada

Isto acontece porque o acesso externo (porta `8084`) vai **sempre para a mesma instância**. As outras ficam ociosas para requisições externas.

A comunicação **interna** entre serviços Docker usa DNS round-robin, mas isso não afecta requisições vindas de fora.

### Solução: proxy reverso

Para distribuir o tráfego externo entre réplicas, seria necessário adicionar **Nginx** ou **Traefik** ao `docker-compose.yml`:

```
Cliente → localhost:80 → Traefik → order-service-1
                                 → order-service-2
                                 → order-service-3
                                 → order-service-4
```

---

## 10. Próximos passos

- [ ] Adicionar Traefik ou Nginx para load balancing real entre réplicas do `order-service`
- [ ] Implementar lógica real no `OrderListener` (e-mail, SMS, base de dados)
- [ ] Adicionar Dead Letter Queue (DLQ) para mensagens que falham repetidamente
- [ ] Configurar retry com backoff exponencial no consumer
- [ ] Migrar para Docker Swarm ou Kubernetes para orquestração em produção

---

*Documento gerado em 25 de Abril de 2026*
