# Microsserviços com Spring Boot + RabbitMQ

Sistema de microsserviços orientado a eventos. O `order-service` recebe pedidos via HTTP e publica mensagens em uma fila do RabbitMQ. O `notification-service` consome essas mensagens e exibe uma notificação.

```
HTTP POST /orders
       │
       ▼
 order-service  ──→  [order-queue]  ──→  notification-service
  porta 8084         (RabbitMQ)            porta 8082
```

---

## Pré-requisitos

- [Docker](https://docs.docker.com/get-docker/) e Docker Compose instalados

---

## Subindo o projeto

```bash
docker-compose up --build
```

Isso vai:

1. Baixar e iniciar o RabbitMQ
2. Compilar e iniciar o `order-service` (porta 8084)
3. Compilar e iniciar o `notification-service` (porta 8082)

> A primeira execução demora mais porque o Docker baixa as imagens e o Gradle baixa as dependências.

Aguarde até ver nos logs algo como:

```
order-service        | Started OrderServiceApplication in X seconds
notification-service | Started NotificationServiceApplication in X seconds
```

---

## Testando

### 1. Enviando um pedido

Abra outro terminal e execute:

```bash
curl -X POST http://localhost:8084/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId": 1, "customerName": "Ana", "amount": 99.90}'
```

Resposta esperada:

```
Pedido publicado na fila: id=1
```

### 2. Verificando a notificação

No terminal onde o `docker-compose` está rodando, procure o log do `notification-service`:

```
notification-service | [notification-service] Pedido recebido: id=1 cliente=Ana valor=R$99.9
```

Isso confirma que a mensagem saiu do `order-service`, passou pelo RabbitMQ e chegou ao `notification-service`.

### 3. Enviando mais pedidos

```bash
curl -X POST http://localhost:8084/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId": 2, "customerName": "Bruno", "amount": 250.00}'

curl -X POST http://localhost:8084/orders \
  -H "Content-Type: application/json" \
  -d '{"orderId": 3, "customerName": "Carla", "amount": 15.50}'
```

---

## Painel de administração do RabbitMQ

Acesse **http://localhost:15672** no navegador.

- **Usuário:** `guest`
- **Senha:** `guest`

No painel você consegue:

- Ver a fila `order-queue` em **Queues and Streams**
- Inspecionar mensagens pendentes
- Ver taxa de envio/consumo em tempo real

---

## Encerrando

```bash
# Para os containers
docker-compose down

# Para os containers e apaga os dados do RabbitMQ
docker-compose down -v
```

---

## Portas utilizadas

| Serviço              | Porta |
| -------------------- | ----- |
| order-service (HTTP) | 8084  |
| notification-service | 8082  |
| RabbitMQ AMQP        | 5672  |
| RabbitMQ Management  | 15672 |
