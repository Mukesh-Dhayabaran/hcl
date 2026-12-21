# JWT Authentication and Authorization Flow

## 1. Purpose

This document explains how the Assignment 7 application authenticates a
user, issues a JSON Web Token (JWT), validates that token on protected
requests, and enforces role-based access control.

The application uses Spring Security, BCrypt password hashing, and
HS256-signed JWT access tokens.

## 2. Login-to-Protected-Request Flow

``` mermaid
flowchart TD
    A([Client / User]) --> B[POST /api/auth/login]
    B --> C[AuthenticationManager]
    C --> D[Load user details from database]
    D --> E{Password matches BCrypt hash?}

    E -->|No| F[Return 401 Unauthorized]
    E -->|Yes| G[Create JWT access token]

    G --> H[Add username, roles, issued-at and expiry claims]
    H --> I[Sign token using HS256 and configured secret]
    I --> J[Return Bearer access token to client]

    J --> K[Client requests a protected endpoint]
    K --> L[Send Authorization: Bearer JWT header]
    L --> M[Spring Security Resource Server validates JWT]

    M --> N{Signature valid and token not expired?}
    N -->|No| O[Return 401 Unauthorized]
    N -->|Yes| P[Read username and roles claims]

    P --> Q{Does user have the required role?}
    Q -->|No| R[Return 403 Forbidden]
    Q -->|Yes| S[Allow request to controller]

    S --> T([Return successful response])
```

## 3. Explanation of the Flow

1.  **User login:** The client sends the username and password to
    `POST /api/auth/login`.
2.  **Authentication request:** Spring Security's
    `AuthenticationManager` processes the authentication request.
3.  **User lookup:** The application's `UserDetailsService` loads the
    registered user from the database.
4.  **Password verification:** The submitted password is checked against
    the stored BCrypt password hash. The application does not store the
    plain-text password.
5.  **JWT generation:** After successful authentication, the application
    creates an access token containing the username, roles, issued-at
    time, and expiration time.
6.  **JWT signing:** The token is signed using the HS256 algorithm and
    the configured secret key. The client receives the token as a Bearer
    access token.
7.  **Protected request:** The client sends the token in the
    `Authorization` header, for example:
    `Authorization: Bearer <access-token>`.
8.  **JWT validation:** Spring Security validates the token signature
    and checks its expiration time. A token with an invalid signature or
    an expired token is rejected.
9.  **Role extraction:** If the token is valid, the application reads
    the username and roles claims and converts the roles into Spring
    Security authorities.
10. **Authorization:** Spring Security checks whether the user's role is
    allowed to access the requested endpoint.
11. **Response:** If authentication and authorization succeed, the
    controller handles the request. Otherwise, the application returns
    an appropriate HTTP error response.

## 4. Endpoint Access Examples

  ----------------------------------------------------------------------------
  Endpoint                     Access rule             Expected result
  ---------------------------- ----------------------- -----------------------
  `GET /api/public/hello`      Public; no token        `200 OK`
                               required                

  `GET /api/student/profile`   Requires `STUDENT`      `200 OK` for a valid
                                                       STUDENT token

  `GET /api/admin/dashboard`   Requires `ADMIN`        `200 OK` for a valid
                                                       ADMIN token
  ----------------------------------------------------------------------------

A STUDENT token sent to the ADMIN endpoint is rejected with
`403 Forbidden`. A protected request without a valid token is rejected
with `401 Unauthorized`.

## 5. JWT Security Concepts

### Token expiry

The application configures access tokens to expire after **3600 seconds
(one hour)**. After expiry, the client must authenticate again to obtain
a new access token. The server rejects expired tokens.

### Signature validation

The application uses **HS256**, a symmetric signing algorithm. The
application signs tokens using a configured secret key and validates
incoming tokens using the corresponding key. If the token payload or
signature is altered, validation fails and the request is rejected.

The secret must be strong, kept outside source control, and supplied
through secure environment or secret-management configuration.

### Refresh-token risks

This assignment uses short-lived access tokens and does not implement
refresh tokens. If refresh tokens are introduced, they must be protected
carefully. A stolen refresh token could be reused to obtain new access
tokens. Production implementations should consider secure storage,
rotation, reuse detection, revocation, and token-family invalidation.

## 6. HTTP Response Summary

  -----------------------------------------------------------------------
  HTTP status                         Meaning in this application
  ----------------------------------- -----------------------------------
  `200 OK`                            Public request or protected request
                                      succeeded

  `201 Created`                       User registration succeeded

  `401 Unauthorized`                  Credentials are invalid, or a
                                      protected request has a missing,
                                      malformed, invalid, or expired JWT

  `403 Forbidden`                     The JWT is valid, but the user's
                                      role does not have permission to
                                      access the endpoint
  -----------------------------------------------------------------------

## 7. Security Notes

-   Passwords are stored as BCrypt hashes, not plain text.
-   New registrations receive the `STUDENT` role from server-side logic;
    clients cannot self-assign the `ADMIN` role.
-   The application uses stateless session management for bearer-token
    authentication.
-   The JWT secret is provided through the `APP_JWT_SECRET` environment
    variable and must not be committed to source control.
-   HTTPS, login rate limiting, secure secret management, database
    migrations, and token-revocation controls should be addressed before
    production deployment.
