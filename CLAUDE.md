# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Overview

Event-driven microservices system using Spring Boot 4 and RabbitMQ. Two independent services communicate asynchronously via a message queue — `order-service` publishes order events, `notification-service` consumes them.

## Build & Run Commands

Each service is a standalone Gradle project. Run commands from within the service directory.

```bash
# Build
./gradlew build

# Run locally (requires RabbitMQ on localhost:5672)
./gradlew bootRun

# Run tests
./gradlew test

# Run a single test class
./gradlew test --tests "com.terrasystem.order_service.OrderServiceApplicationTests"

# Build Docker image (used by docker-compose)
./gradlew clean bootJar --no-daemon
```

**Start everything together (recommended):**
```bash
docker-compose up --build
```

This brings up RabbitMQ + both services with correct environment wiring.

## Service Ports

| Service              | Port  |
|----------------------|-------|
| order-service        | 8081  |
| notification-service | 8082  |
| RabbitMQ AMQP        | 5672  |
| RabbitMQ Management  | 15672 |

## Architecture

```
HTTP Client
    │
    ▼
OrderController (POST /orders)
    │  converts JSON → OrderMessage record
    ▼
RabbitTemplate → order-queue (RabbitMQ)
                       │
                       ▼
              [notification-service consumer — not yet implemented]
```

**order-service** (`order-service/src/main/java/com/terrasystem/order_service/`):
- `RabbitConfig` — declares the durable `order-queue` as a Spring Bean
- `OrderController` — REST endpoint that accepts `OrderMessage` JSON and publishes to the queue
- `OrderMessage` — immutable Java Record `(Long orderId, String customerName, Double amount)`

**notification-service** (`notification-service/src/main/java/com/terrasystem/notification_service/`):
- Currently a skeleton — no `@RabbitListener` consumer is implemented yet

## RabbitMQ Connection

Both services read the broker address from environment variables, defaulting to localhost:

```properties
spring.rabbitmq.host=${SPRING_RABBITMQ_HOST:localhost}
spring.rabbitmq.port=${SPRING_RABBITMQ_PORT:5672}
```

Docker Compose injects `SPRING_RABBITMQ_HOST=rabbitmq` automatically.

## Tech Stack

- **Java 17**, **Spring Boot 4.0.5**, **Gradle 9.4.1**
- **Spring AMQP** (`spring-boot-starter-amqp`) — RabbitMQ integration, order-service only
- **RabbitMQ 4** with management plugin
- No database — stateless messaging only
