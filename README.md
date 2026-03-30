# Online Retail Ordering System
### Spring Boot 3.2 · MongoDB · JWT · REST API

A production-grade backend for an online retail platform featuring
JWT-secured authentication, a full product catalog, shopping cart management,
and end-to-end order lifecycle control.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 17 |
| Framework | Spring Boot 3.2.4 |
| Database | MongoDB |
| Security | Spring Security 6 + JWT (jjwt 0.11) |
| Build | Maven |
| Utilities | Lombok |

---

## Project Structure

```
retail-ordering-system/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/retail/ordering/
    │   │   ├── Application.java                   ← Spring Boot entry point
    │   │   │
    │   │   ├── controller/                        ← REST API Layer
    │   │   │   ├── AuthController.java            POST /auth/register, /auth/login
    │   │   │   ├── ProductController.java         CRUD + search + filter
    │   │   │   ├── CartController.java            Add / update / remove / clear
    │   │   │   └── OrderController.java           Place / history / cancel / status
    │   │   │
    │   │   ├── service/                           ← Business Logic Layer
    │   │   │   ├── AuthService.java               Register, login, JWT issuance
    │   │   │   ├── ProductService.java            Catalog CRUD, search, stock
    │   │   │   ├── CartService.java               Cart mutations, total recalc
    │   │   │   └── OrderService.java              Placement flow, cancellation
    │   │   │
    │   │   ├── repository/                        ← MongoDB Data Access Layer
    │   │   │   ├── UserRepository.java
    │   │   │   ├── ProductRepository.java
    │   │   │   ├── CartRepository.java
    │   │   │   └── OrderRepository.java
    │   │   │
    │   │   ├── model/                             ← MongoDB Documents
    │   │   │   ├── User.java
    │   │   │   ├── Product.java
    │   │   │   ├── Cart.java                      (embedded CartItem)
    │   │   │   └── Order.java                     (embedded OrderItem + ShippingAddress)
    │   │   │
    │   │   ├── dto/                               ← Request / Response Objects
    │   │   │   ├── LoginRequest.java
    │   │   │   ├── RegisterRequest.java
    │   │   │   ├── ProductRequest.java
    │   │   │   ├── CartItemRequest.java
    │   │   │   ├── OrderRequest.java
    │   │   │   ├── AuthResponse.java
    │   │   │   └── ApiResponse.java               ← Generic response envelope
    │   │   │
    │   │   ├── security/                          ← JWT Security
    │   │   │   ├── JwtUtil.java                   Token generation & validation
    │   │   │   ├── JwtFilter.java                 OncePerRequestFilter
    │   │   │   └── SecurityConfig.java            FilterChain, CORS, BCrypt
    │   │   │
    │   │   ├── config/
    │   │   │   └── MongoConfig.java               Auditing + indexes + UserDetailsService
    │   │   │
    │   │   └── exception/
    │   │       ├── CustomException.java           Domain exception + factory methods
    │   │       └── GlobalExceptionHandler.java    @RestControllerAdvice
    │   │
    │   └── resources/
    │       └── application.properties
    │
    └── test/
        ├── java/com/retail/ordering/
        │   └── ApplicationTest.java               Context load smoke test
        └── resources/
            └── application-test.properties
```

---

## API Endpoints

### Auth  `(Public)`
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/auth/register` | Register a new user |
| POST | `/api/auth/login` | Login and receive JWT |

### Products  `(GET = Public  ·  POST/PUT/DELETE = ADMIN)`
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | List all products (paginated) |
| GET | `/api/products/{id}` | Get product by ID |
| GET | `/api/products/search?keyword=` | Full-text keyword search |
| GET | `/api/products/category/{cat}` | Filter by category |
| GET | `/api/products/price-range?min=&max=` | Filter by price range |
| POST | `/api/products` | Create product *(ADMIN)* |
| PUT | `/api/products/{id}` | Update product *(ADMIN)* |
| DELETE | `/api/products/{id}` | Soft-delete product *(ADMIN)* |

### Cart  `(Authenticated)`
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/cart` | View current cart |
| POST | `/api/cart/items` | Add item to cart |
| PUT | `/api/cart/items/{productId}?quantity=` | Update item quantity |
| DELETE | `/api/cart/items/{productId}` | Remove single item |
| DELETE | `/api/cart` | Clear entire cart |

### Orders  `(Authenticated)`
| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/orders` | Place a new order |
| GET | `/api/orders` | Order history (paginated) |
| GET | `/api/orders/{id}` | Get order by ID |
| POST | `/api/orders/{id}/cancel` | Cancel order |
| PATCH | `/api/orders/{id}/status?status=` | Update status *(ADMIN)* |

---

## Order Status Flow

```
PENDING → CONFIRMED → PROCESSING → SHIPPED → DELIVERED
    ↓
CANCELLED / REFUNDED
```

---

## Getting Started

### Prerequisites
- Java 17+
- MongoDB 6+ running on `localhost:27017`
- Maven 3.8+

### Run the Application
```bash
cd retail-ordering-system
mvn spring-boot:run
```

The API will be available at: `http://localhost:8080/api`

### Run Tests
```bash
mvn test
```

---

## Security Model

- Passwords stored as BCrypt hashes (strength 10)
- JWT signed with HMAC-SHA256, valid for **24 hours** by default
- All non-public endpoints require `Authorization: Bearer <token>` header
- Role-based access: `ROLE_USER` and `ROLE_ADMIN`
- CSRF disabled (stateless REST API, no cookies)

---

## Key Design Decisions

| Decision | Rationale |
|---|---|
| Embedded cart items | Single-document read = no N+1 queries |
| Embedded order snapshots | Historical order accuracy even if products change |
| Soft delete for products | Preserves foreign-key integrity in order history |
| Stock deduction in OrderService | Single transaction boundary, not split across services |
| Generic `ApiResponse<T>` wrapper | Consistent JSON shape for all client responses |
| `@EnableMongoAuditing` | Auto-populates `createdAt` / `updatedAt` fields |

---

## Environment Variables (Production)

Override in `application.properties` or via env vars:

```properties
spring.data.mongodb.uri=mongodb+srv://<user>:<pass>@cluster.mongodb.net/retail_db
jwt.secret=<min-256-bit-hex-string>
jwt.expiration.ms=86400000
```
