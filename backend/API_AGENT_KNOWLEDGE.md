# API Agent Knowledge Base

This document is designed for a custom agent to understand and track the full API architecture and implementation of the backend. Use this as a reference for code changes, feature updates, and architectural guidance.

---

## API Endpoints

### Category API (`/api/v1/categories`)
- **POST** `/` (ADMIN): Create category
- **GET** `/`: List all categories
- **GET** `/{id}`: Get category by ID
- **PUT** `/{id}` (ADMIN): Update category
- **DELETE** `/{id}` (ADMIN): Delete category

### Order API (`/api/v1/orders`)
- **POST** `/`: Create order from cart
- **POST** `/direct`: Direct order (single product)
- **GET** `/`: List user’s orders (paginated)
- **GET** `/{id}`: Get order by ID
- **PATCH** `/{id}/cancel`: Cancel order

### Wishlist API (`/api/v1/wishlist`)
- **POST** `/add/{productId}`: Add product to wishlist
- **DELETE** `/remove/{productId}`: Remove product from wishlist
- **GET** `/`: Get wishlist
- **DELETE** `/clear`: Clear wishlist

### Cart API (`/api/v1/cart`)
- **POST** `/add`: Add product to cart
- **PUT** `/update`: Update cart item quantity
- **DELETE** `/remove/{productId}`: Remove item from cart
- **GET** `/`: Get cart
- **DELETE** `/clear`: Clear cart

### Payment API (`/api/v1/payments`)
- **POST** `/create/{orderId}`: Create Stripe checkout session
- **GET** `/confirm?session_id=...`: Confirm payment
- **POST** `/refund`: Refund payment

### Payment Redirect (`/payment/success`)
- **GET** `/payment/success`: Forwards to static success page

### Seller API (`/api/v1/seller`)
- **POST** `/request`: Request to become seller (multipart)
- **GET** `/seller-requests` (ADMIN): List pending seller requests
- **POST** `/approve/{requestId}` (ADMIN): Approve seller request
- **POST** `/reject/{requestId}` (ADMIN): Reject seller request

---

## Database (Entity/Table) Structure

### Users (`users`)
- `id` (UUID, PK)
- `firstName`, `lastName`, `email` (unique), `password`
- `role` (USER, ADMIN, SELLER)
- `enabled`, `emailVerified`, `verificationCode`, `resetPasswordToken`, `resetTokenExpiry`, `profileImageUrl`
- `createdAt`, `updatedAt`
- Relationships: One-to-One with Cart, Wishlist, SellerProfile; One-to-Many with Orders, OTP, SellerRequest

### Role (Enum)
- `ROLE_USER`, `ROLE_ADMIN`, `ROLE_SELLER`

### Category (`categories`)
- `id` (PK), `name` (unique), `description`, `createdAt`, `updatedAt`
- Relationships: Self-referencing parent/child, One-to-Many with Product

### Product (`products`)
- `id` (UUID, PK), `name`, `description`, `price`, `stock`, `imageUrl`, `active`, `createdAt`, `updatedAt`
- Relationships: Many-to-One with Category, Many-to-One with Users (seller)

### Cart (`carts`)
- `id` (UUID, PK), `user` (One-to-One), `items` (One-to-Many CartItem), `createdAt`, `updatedAt`

### CartItem (`cart_items`)
- `id` (UUID, PK), `cart` (Many-to-One), `product` (Many-to-One), `quantity`

### Order (`orders`)
- `id` (PK), `user` (Many-to-One), `items` (One-to-Many OrderItem), `totalAmount`, `status`, `shippingAddress`, `createdAt`, `updatedAt`

### OrderItem (`order_items`)
- `id` (PK), `order` (Many-to-One), `product` (Many-to-One), `quantity`, `priceAtPurchase`

### OrderStatus (Enum)
- `CREATED`, `DELIVERED`, `PAID`, `CANCELLED`, `FAILED`, `REFUNDED`

### Wishlist (`wishlists`)
- `id` (UUID, PK), `user` (One-to-One), `products` (Many-to-Many)

### SellerProfile (`seller_profiles`)
- `id` (PK), `user` (One-to-One), `storeName`, `createdAt`

### SellerRequest (`seller_requests`)
- `id` (PK), `user` (One-to-One), `storeName`, `documentUrl`, `reason`, `status`, `createdAt`, `reviewedAt`, `reviewedBy`
- Status: `PENDING`, `APPROVED`, `REJECTED`

### Payment (`payments`)
- `id` (PK), `orderId`, `sessionId` (unique), `platformFeeAmount`, `sellerAmount`, `sellerStripeAccountId`, `paymentIntentId` (unique), `status`, `createdAt`, `paidAt`, `expiresAt`, `refundedAt`
- Status: `CREATED`, `PAID`, `FAILED`, `REFUNDED`

### VerificationToken, OTP, PasswordResetAttempt
- Used for email verification, OTP, and password reset flows. Linked to Users.

---

## Architecture

- **Controllers**: Handle HTTP requests, map to service methods.
- **Services**: Business logic, interact with repositories.
- **Repositories**: Data access (JPA/Hibernate).
- **DTOs**: Used for request/response payloads.
- **Entities**: Represent database tables.
- **Security**: Uses Spring Security for authentication/authorization.
- **Exception Handling**: Centralized via `GlobalExceptionHandler`.

---

## Implementation Flow Example

1. **Controller** receives HTTP request, validates input, and calls the appropriate service method.
2. **Service** contains business logic, may call multiple repositories, and returns DTOs or entities.
3. **Repository** interfaces (Spring Data JPA) handle database operations.
4. **DTOs** are used for input/output to decouple API from internal models.
5. **Entities** map to database tables.
6. **Security** annotations (e.g., `@PreAuthorize`) restrict access by role.

---

## Code Structure & Conventions

### 1. Controllers
- **Location:** `src/main/java/com/example/backend/[Module]/Controller/`
- **Naming:** `*Controller.java` (e.g., `OrderController.java`)
- **Annotations:** `@RestController`, `@RequestMapping`, method-level mappings (`@GetMapping`, `@PostMapping`, etc.), `@PreAuthorize` for security.
- **Dependency Injection:** Constructor injection with `@RequiredArgsConstructor` or `@AllArgsConstructor`.
- **Responsibilities:** Handle HTTP requests, validate input, call service methods, return DTOs or ResponseEntity.
- **How to Extend:** Add new endpoints as methods, inject new services as needed.

### 2. Services
- **Location:** `src/main/java/com/example/backend/[Module]/service/`
- **Naming:** `*Service.java` (e.g., `OrderService.java`)
- **Annotations:** `@Service` (if implementation class), interface + implementation pattern common.
- **Dependency Injection:** Constructor injection.
- **Responsibilities:** Business logic, orchestrate repository calls, handle transactions, throw exceptions as needed.
- **How to Extend:** Add new methods for business logic, inject repositories or other services.

### 3. Repositories
- **Location:** `src/main/java/com/example/backend/[Module]/repository/`
- **Naming:** `*Repository.java` (e.g., `OrderRepository.java`)
- **Annotations:** `@Repository` (optional, Spring Data JPA auto-detects interfaces).
- **Inheritance:** Extend `JpaRepository<Entity, IdType>`.
- **Responsibilities:** Data access, custom queries.
- **How to Extend:** Add query methods using Spring Data JPA conventions or `@Query`.

### 4. Entities
- **Location:** `src/main/java/com/example/backend/[Module]/entity/` or `.../entity/`
- **Naming:** Singular, e.g., `Order.java`, `Product.java`.
- **Annotations:** `@Entity`, `@Table`, field-level JPA annotations, Lombok (`@Data`, `@Getter`, `@Setter`, etc.).
- **Relationships:** Use JPA annotations (`@OneToMany`, `@ManyToOne`, etc.).
- **How to Extend:** Add fields, relationships, update equals/hashCode if needed.

### 5. DTOs
- **Location:** `src/main/java/com/example/backend/[Module]/dto/`
- **Naming:** `*Request.java`, `*Response.java`, etc.
- **Annotations:** Lombok (`@Data`, `@Builder`, etc.), validation (`@NotNull`, `@Valid`).
- **Responsibilities:** API input/output, decouple API from entities.
- **How to Extend:** Add fields as needed for new API requirements.

### 6. Exceptions
- **Location:** `src/main/java/com/example/backend/[Module]/exception/` or `.../exception/`
- **Naming:** `*Exception.java` (e.g., `OrderNotFoundException.java`).
- **Inheritance:** Extend `RuntimeException`.
- **How to Extend:** Add new exception classes for new error cases.

### 7. Configurations
- **Location:** `src/main/java/com/example/backend/Config/`
- **Naming:** `*Config.java` (e.g., `SecurityConfig.java`, `SwaggerConfig.java`).
- **Annotations:** `@Configuration`, `@Bean` methods.
- **Responsibilities:** Application-wide configuration (security, Swagger, cloud, etc.).
- **How to Extend:** Add new beans or configuration classes as needed.

### 8. Security
- **Location:** `src/main/java/com/example/backend/auth/security/`
- **Files:** `SecurityConfig.java`, JWT filter, authentication entry point, access denied handler.
- **How to Extend:** Update `SecurityConfig` for new rules, add new filters or handlers as needed.

### 9. Utility Classes
- **Location:** `src/main/java/com/example/backend/util/`
- **Naming:** `*Util.java`, `*Helper.java`.
- **Responsibilities:** Shared logic, helpers.

---

## File Structure (Example)

```
backend/
├── pom.xml
├── src/
│   └── main/
│       ├── java/
│       │   └── com/
│       │       └── example/
│       │           └── backend/
│       │               ├── BackendApplication.java
│       │               ├── [Module]/
│       │               │   ├── Controller/
│       │               │   │   └── [Module]Controller.java
│       │               │   ├── service/
│       │               │   │   └── [Module]Service.java
│       │               │   ├── repository/
│       │               │   │   └── [Module]Repository.java
│       │               │   ├── entity/
│       │               │   │   └── [Entity].java
│       │               │   ├── dto/
│       │               │   │   └── [Request|Response].java
│       │               │   └── exception/
│       │               │       └── [Module]Exception.java
│       │               ├── Config/
│       │               │   └── [Config].java
│       │               ├── auth/
│       │               │   ├── security/
│       │               │   │   └── SecurityConfig.java
│       │               │   └── ...
│       │               ├── util/
│       │               │   └── [Helper|Util].java
│       │               └── ...
│       └── resources/
│           ├── application.properties
│           └── static/
│               └── ...
└── ...
```

- `[Module]` = Cart, Order, Product, Category, Wishlist, Seller, Payment, etc.
- Each module contains its own controller, service, repository, entity, dto, and exception packages.
- Shared configs in `Config/`, security in `auth/security/`, utilities in `util/`.
- Application entry point: `BackendApplication.java`.
- Static resources and properties in `resources/`.

---

(For the actual structure, see your workspace tree. Follow this pattern for new modules and files.)

---

**General Conventions:**
- Use Lombok for boilerplate (`@Data`, `@Builder`, etc.).
- Use constructor injection for dependencies.
- Keep controllers thin; put business logic in services.
- Use DTOs for all API input/output.
- Use JPA for all entity relationships and persistence.
- Handle exceptions in services and propagate to global handler.
- Use enums for status/role fields.

---

This knowledge base is up-to-date as of May 31, 2026.
