# AgriLink Microservices — Startup Guide

## Architecture Summary

```
React Frontend (:3000)
       │  HTTP / WebSocket
       ▼
API Gateway (:8080)          ← Spring Cloud Gateway
       │  JWT validation, routing, CORS
       │  lb://service-name  ← Eureka resolves
       ▼
Eureka Server (:8761)        ← Service Registry

┌─────────────────────────────────────────────────────────┐
│ auth-service         :8081  DB: agrilink_auth           │
│ product-service      :8082  DB: agrilink_products       │
│ order-service        :8083  DB: agrilink_orders         │
│ offer-service        :8084  DB: agrilink_offers         │
│ chat-service         :8085  DB: agrilink_chat           │
│ notification-service :8086  DB: agrilink_notifications  │
└─────────────────────────────────────────────────────────┘
       │  Async events
       ▼
Kafka (:9092)   Topics: order.placed, offer.created,
                        offer.accepted, offer.rejected,
                        message.sent, product.created,
                        product.updated, order.status.changed
```

## Communication Patterns

### Synchronous (Feign/REST)
| Caller         | Called          | Why                            |
|----------------|-----------------|--------------------------------|
| order-service  | product-service | Check stock + reduce quantity  |
| offer-service  | product-service | Get farmerId + product details |

### Asynchronous (Kafka)
| Producer             | Topic                  | Consumer              |
|----------------------|------------------------|-----------------------|
| product-service      | product.created        | (future consumers)    |
| product-service      | product.updated        | (future consumers)    |
| order-service        | order.placed           | notification-service  |
| order-service        | order.status.changed   | notification-service  |
| offer-service        | offer.created          | notification-service  |
| offer-service        | offer.accepted         | notification-service  |
| offer-service        | offer.rejected         | notification-service  |
| chat-service         | message.sent           | notification-service  |

---

## Prerequisites

- Java 21
- Maven 3.9+
- MongoDB running on localhost:27017
- Apache Kafka + Zookeeper (or Docker)
- Node.js 18+ (for frontend)

---

## Step 1 — Start Infrastructure

### MongoDB
```bash
mongod --dbpath /data/db
```

### Kafka (using Docker — easiest)
```bash
# docker-compose.yml provided below
docker-compose up -d zookeeper kafka
```

Or manually:
```bash
# Terminal 1 — Zookeeper
zookeeper-server-start.sh config/zookeeper.properties

# Terminal 2 — Kafka
kafka-server-start.sh config/server.properties
```

### Create Kafka Topics
```bash
chmod +x scripts/create-kafka-topics.sh
./scripts/create-kafka-topics.sh
```

---

## Step 2 — Start Services (in order)

Open a separate terminal for each:

```bash
# 1. Eureka Server (must start first)
cd eureka-server
mvn spring-boot:run

# Verify: open http://localhost:8761 — Eureka dashboard

# 2. API Gateway
cd api-gateway
mvn spring-boot:run

# 3. Auth Service
cd auth-service
mvn spring-boot:run

# 4. Product Service
cd product-service
mvn spring-boot:run

# 5. Order Service
cd order-service
mvn spring-boot:run

# 6. Offer Service
cd offer-service
mvn spring-boot:run

# 7. Chat Service
cd chat-service
mvn spring-boot:run

# 8. Notification Service
cd notification-service
mvn spring-boot:run
```

Wait ~30 seconds for all services to register with Eureka.
Refresh http://localhost:8761 — you should see all 6 services registered.

---

## Step 3 — Start Frontend

```bash
cd agrilink-frontend
npm run dev
# Opens at http://localhost:3000
```

The frontend already points to localhost:8080 (the gateway) — no changes needed.

---

## Docker Compose (Infrastructure only)

Save as `agrilink-microservices/docker-compose.yml`:

```yaml
version: '3.8'
services:
  zookeeper:
    image: confluentinc/cp-zookeeper:7.6.0
    environment:
      ZOOKEEPER_CLIENT_PORT: 2181
    ports:
      - "2181:2181"

  kafka:
    image: confluentinc/cp-kafka:7.6.0
    depends_on: [zookeeper]
    ports:
      - "9092:9092"
    environment:
      KAFKA_BROKER_ID: 1
      KAFKA_ZOOKEEPER_CONNECT: zookeeper:2181
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: "true"

  mongodb:
    image: mongo:7
    ports:
      - "27017:27017"
    volumes:
      - mongo_data:/data/db

volumes:
  mongo_data:
```

Start everything with:
```bash
docker-compose up -d
```

---

## API Endpoints (all through Gateway :8080)

### Auth
| Method | Path                  |
|--------|-----------------------|
| POST   | /api/auth/register    |
| POST   | /api/auth/login       |

### Products
| Method | Path                        |
|--------|-----------------------------|
| GET    | /api/products               |
| GET    | /api/products/{id}          |
| GET    | /api/products/search        |
| POST   | /api/products               |
| PUT    | /api/products/{id}          |
| DELETE | /api/products/{id}          |

### Orders
| Method | Path                        |
|--------|-----------------------------|
| POST   | /api/orders                 |
| GET    | /api/orders/buyer           |
| GET    | /api/orders/farmer          |
| PUT    | /api/orders/{id}/status     |

### Offers
| Method | Path                        |
|--------|-----------------------------|
| POST   | /api/offers                 |
| GET    | /api/offers/buyer           |
| GET    | /api/offers/farmer          |
| PUT    | /api/offers/{id}/accept     |
| PUT    | /api/offers/{id}/reject     |

### Messages
| Method | Path                                  |
|--------|---------------------------------------|
| GET    | /api/messages/conversation/{userId}  |

### Notifications
| Method | Path                          |
|--------|-------------------------------|
| GET    | /api/notifications            |
| GET    | /api/notifications/unread-count|
| PUT    | /api/notifications/{id}/read  |

### WebSockets (through Gateway)
| Endpoint                               | Service              |
|----------------------------------------|----------------------|
| ws://localhost:8080/ws/chat            | chat-service         |
| ws://localhost:8080/ws/notifications   | notification-service |

---

## Key Header — X-User-Id

The API Gateway validates the JWT and forwards:
- `X-User-Id`   → MongoDB userId of the caller
- `X-User-Role` → FARMER or BUYER
- `X-User-Email`→ email

All services use `@RequestHeader("X-User-Id")` instead of parsing JWT themselves.
This means services have zero JWT dependency — only the gateway handles auth.

---

## Verifying the Full Flow

1. Register two users (one FARMER, one BUYER) via POST /api/auth/register
2. Login both — get their JWT tokens
3. Farmer creates a product via POST /api/products (Bearer token required)
4. Buyer makes an offer via POST /api/offers
   - offer-service calls product-service via Feign (sync) to get farmerId
   - offer-service publishes to Kafka topic offer.created (async)
   - notification-service consumes it and saves a notification for the farmer
   - notification-service pushes via WebSocket to farmer's browser
5. Farmer accepts via PUT /api/offers/{id}/accept
   - Kafka → offer.accepted → notification-service → buyer gets notified
6. Buyer places an order via POST /api/orders
   - order-service calls product-service via Feign to check + reduce stock (sync)
   - order-service publishes to Kafka order.placed (async)
   - notification-service notifies the farmer
7. Open Eureka dashboard at http://localhost:8761 to see all registered services
