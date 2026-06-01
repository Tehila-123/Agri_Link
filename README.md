# AgriLink – Real-Time Farmer Marketplace

A full-stack reactive web application connecting farmers directly with buyers using Spring WebFlux, WebSockets, and React.

## Tech Stack

**Backend:** Java 21 · Spring Boot 3 · Spring WebFlux · Spring Security · JWT · Reactive MongoDB · Maven  
**Frontend:** React 18 · React Router · Axios · WebSocket · Tailwind CSS

---

## Prerequisites

- Java 21
- Maven 3.9+
- Node.js 18+
- MongoDB running on `localhost:27017`

---

## Running the App

### 1. Start MongoDB
```bash
mongod
```

### 2. Start the Backend
```bash
cd agrilink-backend
mvn spring-boot:run
```
Backend runs on http://localhost:8080

### 3. Start the Frontend
```bash
cd agrilink-frontend
npm run dev
```
Frontend runs on http://localhost:3000

---

## Architecture

```
agrilink-backend/
├── model/          # MongoDB documents (User, Product, Offer, Order, Message, Notification)
├── repository/     # Reactive repositories (ReactiveMongoRepository)
├── service/        # Business logic (reactive Mono/Flux)
├── controller/     # REST controllers
├── websocket/      # WebSocket handlers (market, chat, notifications)
├── event/          # EventBus (Sinks.Many multicast hot streams)
├── security/       # JWT filter + utility
├── config/         # Security + WebSocket config
├── dto/            # Request/response DTOs
└── exception/      # Global exception handler

agrilink-frontend/
├── api/            # Axios API modules per domain
├── context/        # AuthContext (JWT storage)
├── hooks/          # useWebSocket (auto-reconnect)
├── components/     # Navbar, ProductCard, StatusBadge, ProtectedRoute
└── pages/          # Home, Login, Register, Marketplace, ProductDetail,
                    # Dashboard, NewProduct, Orders, Offers, Chat,
                    # Notifications, Profile
```

---

## API Endpoints

### Auth
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/auth/register` | Register user |
| POST | `/api/auth/login` | Login |

### Products
| Method | Path | Description |
|--------|------|-------------|
| GET | `/api/products` | All active products |
| GET | `/api/products/{id}` | Single product |
| GET | `/api/products/search` | Search (query, category, location, price range) |
| POST | `/api/products` | Create product (FARMER) |
| PUT | `/api/products/{id}` | Update product (FARMER) |
| DELETE | `/api/products/{id}` | Soft-delete product (FARMER) |

### Offers
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/offers` | Create offer (BUYER) |
| GET | `/api/offers/buyer` | Buyer's offers |
| GET | `/api/offers/farmer` | Farmer's received offers |
| PUT | `/api/offers/{id}/accept` | Accept offer (FARMER) |
| PUT | `/api/offers/{id}/reject` | Reject offer (FARMER) |

### Orders
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/orders` | Place order (BUYER) |
| GET | `/api/orders/buyer` | Buyer's orders |
| GET | `/api/orders/farmer` | Farmer's orders |
| PUT | `/api/orders/{id}/status` | Update status (FARMER) |

### Messages & Notifications
| Method | Path | Description |
|--------|------|-------------|
| POST | `/api/messages` | Send message |
| GET | `/api/messages/conversation/{userId}` | Chat history |
| GET | `/api/notifications` | User notifications |
| PUT | `/api/notifications/{id}/read` | Mark as read |

---

## WebSocket Endpoints

| Endpoint | Auth | Description |
|----------|------|-------------|
| `ws://localhost:8080/ws/market` | None | Live product feed (all clients) |
| `ws://localhost:8080/ws/chat?token=JWT` | JWT query param | Real-time chat messages |
| `ws://localhost:8080/ws/notifications?token=JWT` | JWT query param | User notifications |

### Event Flow
```
Farmer creates/updates product
  → ProductService saves to MongoDB
  → EventBus.publishProductEvent()
  → MarketWebSocketHandler broadcasts to all /ws/market subscribers

Buyer sends message
  → MessageService saves to MongoDB
  → EventBus.publishMessage()
  → ChatWebSocketHandler delivers to receiver's /ws/chat session
  → NotificationService creates notification
  → EventBus.publishNotification()
  → NotificationWebSocketHandler delivers to receiver's /ws/notifications session
```

---

## Reactive Programming Patterns

All services use non-blocking reactive types:

```java
// Flux — multiple items
public Flux<Product> getAllProducts() {
    return productRepository.findByActiveTrue();
}

// Mono — single item
public Mono<Product> getProductById(String id) {
    return productRepository.findById(id)
        .switchIfEmpty(Mono.error(new RuntimeException("Product not found")));
}

// Combining multiple reactive sources
public Mono<Order> createOrder(String buyerId, OrderRequest request) {
    return Mono.zip(
        userRepository.findById(buyerId),
        productRepository.findById(request.getProductId())
    ).flatMap(tuple -> { ... });
}
```

---

## User Roles

**FARMER** — Register, list products, manage offers (accept/reject), manage orders, chat with buyers  
**BUYER** — Browse marketplace, search products, make offers, place orders, chat with farmers
"# Agri_Link" 
