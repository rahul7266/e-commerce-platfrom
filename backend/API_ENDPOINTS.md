# E-Commerce API Endpoints Documentation

## Base URL
```
http://localhost:8080
```

---

## Authentication Endpoints

### 1. Register a New User
**Endpoint:** `POST /api/v1/auth/register`

**Method:** POST

**Content-Type:** `multipart/form-data`

**Request Parameters:**
```
firstName: John
lastName: Doe
email: john.doe@example.com
password: SecurePassword123!
role: ROLE_USER
file: (optional image file)
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -F "firstName=John" \
  -F "lastName=Doe" \
  -F "email=john.doe@example.com" \
  -F "password=SecurePassword123!" \
  -F "role=ROLE_USER"
```

**Expected Response (201 Created):**
```json
{
  "message": "User registered. Please check your email for verification.",
  "token": "550e8400-e29b-41d4-a716-446655440000"
}
```

---

### 2. Verify Email
**Endpoint:** `GET /api/v1/auth/verify-email`

**Method:** GET

**Query Parameters:**
- `token` (required): The verification token received in registration response or email

**cURL Command:**
```bash
curl -X GET "http://localhost:8080/api/v1/auth/verify-email?token=550e8400-e29b-41d4-a716-446655440000"
```

**Expected Response (200 OK):**
```json
{
  "message": "Email verified successfully!"
}
```

---

### 3. Login
**Endpoint:** `POST /api/v1/auth/login`

**Method:** POST

**Content-Type:** `application/json`

**Request Body:**
```json
{
  "email": "john.doe@example.com",
  "password": "SecurePassword123!"
}
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "password": "SecurePassword123!"
  }'
```

**Expected Response (200 OK):**
```json
{
  "message": "Login successful",
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "profileImageUrl": null,
  "role": "ROLE_USER"
}
```

---

### 4. Refresh Token
**Endpoint:** `POST /api/v1/auth/refresh-token`

**Method:** POST

**Content-Type:** `application/json`

**Request Body:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
}
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/refresh-token \
  -H "Content-Type: application/json" \
  -d '{
    "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
  }'
```

**Expected Response (200 OK):**
```json
{
  "message": "Token refreshed successfully",
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "profileImageUrl": null,
  "role": "ROLE_USER"
}
```

---

### 5. Update Profile
**Endpoint:** `PUT /api/v1/auth/update-profile`

**Method:** PUT

**Content-Type:** `multipart/form-data`

**Headers:**
```
Authorization: Bearer <accessToken>
```

**Request Parameters:**
```
firstName: Jane (optional)
lastName: Smith (optional)
file: (optional image file)
```

**cURL Command:**
```bash
curl -X PUT http://localhost:8080/api/v1/auth/update-profile \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -F "firstName=Jane" \
  -F "lastName=Smith"
```

**Expected Response (200 OK):**
```json
{
  "message": "Profile updated successfully",
  "firstName": "Jane",
  "lastName": "Smith",
  "profileImageUrl": null
}
```

---

### 6. Get Current User Profile
**Endpoint:** `GET /api/v1/auth/me`

**Method:** GET

**Headers:**
```
Authorization: Bearer <accessToken>
```

**cURL Command:**
```bash
curl -X GET http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

**Expected Response (200 OK):**
```json
{
  "email": "john.doe@example.com",
  "firstName": "John",
  "lastName": "Doe",
  "profileImageUrl": null
}
```

---

### 7. Update Password
**Endpoint:** `PUT /api/v1/auth/update-password`

**Method:** PUT

**Content-Type:** `application/json`

**Headers:**
```
Authorization: Bearer <accessToken>
```

**Request Body:**
```json
{
  "oldPassword": "SecurePassword123!",
  "newPassword": "NewSecurePassword456!"
}
```

**cURL Command:**
```bash
curl -X PUT http://localhost:8080/api/v1/auth/update-password \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -H "Content-Type: application/json" \
  -d '{
    "oldPassword": "SecurePassword123!",
    "newPassword": "NewSecurePassword456!"
  }'
```

**Expected Response (200 OK):**
```json
{
  "message": "Password updated successfully"
}
```

---

### 8. Forgot Password
**Endpoint:** `POST /api/v1/auth/forgot-password`

**Method:** POST

**Content-Type:** `application/json`

**Request Body:**
```json
{
  "email": "john.doe@example.com"
}
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/forgot-password \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com"
  }'
```

**Expected Response (200 OK):**
```json
{
  "message": "OTP sent successfully. Please check your inbox.",
  "otp": "123456"
}
```

---

### 9. Reset Password
**Endpoint:** `POST /api/v1/auth/reset-password`

**Method:** POST

**Content-Type:** `application/json`

**Request Body:**
```json
{
  "email": "john.doe@example.com",
  "otp": "123456",
  "newPassword": "NewSecurePassword789!"
}
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/reset-password \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "otp": "123456",
    "newPassword": "NewSecurePassword789!"
  }'
```

**Expected Response (200 OK):**
```json
{
  "message": "Password reset successfully"
}
```

---

### 10. Logout
**Endpoint:** `POST /api/v1/auth/logout`

**Method:** POST

**Headers:**
```
Authorization: Bearer <accessToken>
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/auth/logout \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

**Expected Response (200 OK):**
```json
{
  "message": "Logged out successfully"
}
```

---

## Product Endpoints

### 1. Create Product (Seller Only)
**Endpoint:** `POST /api/v1/products`

**Method:** POST

**Content-Type:** `multipart/form-data`

**Headers:**
```
Authorization: Bearer <accessToken>
```

**Request Parameters:**
```
name: Laptop Pro
description: High-performance laptop for professionals
price: 1299.99
categoryId: 1
stock: 50
file: (optional product image)
```

**cURL Command:**
```bash
curl -X POST http://localhost:8080/api/v1/products \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -F "name=Laptop Pro" \
  -F "description=High-performance laptop for professionals" \
  -F "price=1299.99" \
  -F "categoryId=1" \
  -F "stock=50"
```

**Expected Response (201 Created):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "name": "Laptop Pro",
  "description": "High-performance laptop for professionals",
  "price": 1299.99,
  "categoryId": 1,
  "stock": 50,
  "productImageUrl": null,
  "sellerEmail": "seller@example.com",
  "isActive": true,
  "createdAt": "2026-04-18T12:30:00"
}
```

---

### 2. Get All Products
**Endpoint:** `GET /api/v1/products`

**Method:** GET

**cURL Command:**
```bash
curl -X GET http://localhost:8080/api/v1/products
```

**Expected Response (200 OK):**
```json
[
  {
    "id": "550e8400-e29b-41d4-a716-446655440001",
    "name": "Laptop Pro",
    "description": "High-performance laptop for professionals",
    "price": 1299.99,
    "categoryId": 1,
    "stock": 50,
    "productImageUrl": null,
    "sellerEmail": "seller@example.com",
    "isActive": true,
    "createdAt": "2026-04-18T12:30:00"
  }
]
```

---

### 3. Get Product by ID
**Endpoint:** `GET /api/v1/products/{id}`

**Method:** GET

**Path Parameters:**
- `id`: Product UUID

**cURL Command:**
```bash
curl -X GET http://localhost:8080/api/v1/products/550e8400-e29b-41d4-a716-446655440001
```

**Expected Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "name": "Laptop Pro",
  "description": "High-performance laptop for professionals",
  "price": 1299.99,
  "categoryId": 1,
  "stock": 50,
  "productImageUrl": null,
  "sellerEmail": "seller@example.com",
  "isActive": true,
  "createdAt": "2026-04-18T12:30:00"
}
```

---

### 4. Update Product (Seller/Admin Only)
**Endpoint:** `PUT /api/v1/products/{id}`

**Method:** PUT

**Content-Type:** `multipart/form-data`

**Headers:**
```
Authorization: Bearer <accessToken>
```

**Path Parameters:**
- `id`: Product UUID

**Request Parameters (all optional):**
```
name: Laptop Pro Max
description: Ultra high-performance laptop
price: 1599.99
categoryId: 1
stock: 75
file: (optional new product image)
```

**cURL Command:**
```bash
curl -X PUT http://localhost:8080/api/v1/products/550e8400-e29b-41d4-a716-446655440001 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..." \
  -F "name=Laptop Pro Max" \
  -F "price=1599.99" \
  -F "stock=75"
```

**Expected Response (200 OK):**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440001",
  "name": "Laptop Pro Max",
  "description": "Ultra high-performance laptop",
  "price": 1599.99,
  "categoryId": 1,
  "stock": 75,
  "productImageUrl": null,
  "sellerEmail": "seller@example.com",
  "isActive": true,
  "updatedAt": "2026-04-18T12:35:00"
}
```

---

### 5. Delete Product (Seller/Admin Only)
**Endpoint:** `DELETE /api/v1/products/{id}`

**Method:** DELETE

**Headers:**
```
Authorization: Bearer <accessToken>
```

**Path Parameters:**
- `id`: Product UUID

**cURL Command:**
```bash
curl -X DELETE http://localhost:8080/api/v1/products/550e8400-e29b-41d4-a716-446655440001 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
```

**Expected Response (200 OK):**
```json
{
  "message": "Product deleted successfully"
}
```

---

## Testing Flow

### Step 1: Register a User
```bash
curl -X POST http://localhost:8080/api/v1/auth/register \
  -F "firstName=John" \
  -F "lastName=Doe" \
  -F "email=john.doe@example.com" \
  -F "password=SecurePassword123!" \
  -F "role=ROLE_USER"
```

### Step 2: Verify Email
```bash
curl -X GET "http://localhost:8080/api/v1/auth/verify-email?token=<token_from_step_1>"
```

### Step 3: Login
```bash
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john.doe@example.com",
    "password": "SecurePassword123!"
  }'
```

### Step 4: Get Current User Profile (with access token from login)
```bash
curl -X GET http://localhost:8080/api/v1/auth/me \
  -H "Authorization: Bearer <accessToken_from_step_3>"
```

---

## Common Response Codes

- **200 OK**: Request successful
- **201 Created**: Resource created successfully
- **400 Bad Request**: Invalid request parameters
- **401 Unauthorized**: Authentication required or failed
- **403 Forbidden**: Access denied (insufficient permissions)
- **404 Not Found**: Resource not found
- **409 Conflict**: Resource already exists
- **500 Internal Server Error**: Server error

---

## Notes

1. Replace `eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...` with actual token from login response
2. All timestamps are in ISO 8601 format
3. UUIDs are used for product and user IDs
4. Images are optional in most endpoints
5. Email verification is currently disabled (commented out)
6. Email SMTP is currently not configured for production use

