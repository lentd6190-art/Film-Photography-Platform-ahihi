# Identity Service

Identity Service manages user registration, authentication, authorization, JWT issuance, refresh tokens, and Google OAuth 2.0 integration for the Film Photography Platform.

## 1. Technology

- Java 21
- Spring Boot 4.1.1
- Spring Security
- Spring Data JPA
- PostgreSQL
- Flyway
- JWT (JJWT)
- Spring Security OAuth2 Client (Google OpenID Connect)

## 2. Authentication Methods

The service supports two authentication methods:

### 2.1 Email and Password

Existing users can authenticate through:

`POST /api/v1/auth/login`

A successful login returns:
- Platform JWT access token
- Platform refresh token
- Token type (`Bearer`)
- Access token expiration (`900` seconds)

### 2.2 Google OAuth 2.0

Google authentication uses the OAuth 2.0 Authorization Code flow with OpenID Connect.

Public Gateway endpoints:

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/identity/oauth2/authorization/google` | Starts Google login |
| GET | `/api/identity/login/oauth2/code/google` | Google OAuth callback |

After successful Google authentication, Identity Service:
1. Validates the Google identity through Spring Security OIDC.
2. Uses Google's `sub` claim as the stable external account identifier.
3. Checks whether the Google account is already linked.
4. Links an existing platform account by email only when Google's `email_verified` claim is `true`.
5. Creates a new platform account when no matching email exists. New accounts receive the `PHOTOGRAPHER` role.
6. Rejects inactive platform accounts.
7. Issues platform JWT access and refresh tokens using the existing authentication services.

Google access and refresh tokens are not persisted. The platform uses its own JWT and refresh token mechanism.

The OAuth callback returns a JSON `LoginResponse`, not a browser redirect.

## 3. Google OAuth Configuration

### 3.1 Google Cloud Console

Create an OAuth 2.0 Client ID with application type **Web application**.

Configure the authorized redirect URI:

`http://localhost:5000/api/identity/login/oauth2/code/google`

For production, register the corresponding HTTPS callback URL of the deployed Gateway.

The Google OAuth consent screen must be configured for the intended testing or production audience.

### 3.2 Environment Variables

Configure the following variables in the project root `.env` file:

```properties
SPRING_PROFILES_ACTIVE=oauth
GOOGLE_CLIENT_ID=your-google-client-id
GOOGLE_CLIENT_SECRET=your-google-client-secret
GOOGLE_REDIRECT_URI=http://localhost:5000/api/identity/login/oauth2/code/google
```

The existing database and JWT environment variables are also required:

```properties
DB_PASSWORD=your-database-password
JWT_SECRET=your-jwt-secret
```

Do not commit `.env` or expose OAuth client secrets, JWT secrets, access tokens, or refresh tokens.

OAuth is disabled by default. Enable it by setting `SPRING_PROFILES_ACTIVE=oauth` and providing valid Google credentials.

### 3.3 OAuth Scopes

The application requests only these scopes:

- `openid`
- `email`
- `profile`

The Google issuer is configured as:

`https://accounts.google.com`

## 4. Database

Flyway migration `V4__create_user_oauth_accounts.sql` creates the `user_oauth_accounts` table.

Important constraints:

- Unique `(provider, provider_subject)` prevents one external account from being linked to multiple platform users.
- Unique `(user_id, provider)` allows at most one account per provider for each platform user.
- Foreign key references `users(id)` with `ON DELETE CASCADE`.

Google account identity is stored separately from the platform user table.

## 5. Gateway Routing

The Gateway forwards OAuth authorization and callback requests to Identity Service.

Public URLs:

- Authorization: `http://localhost:5000/api/identity/oauth2/authorization/google`
- Callback: `http://localhost:5000/api/identity/login/oauth2/code/google`

The callback URL configured in Google Cloud Console must exactly match `GOOGLE_REDIRECT_URI`.

## 6. Authorization and RBAC

The service preserves existing role-based access control.

| Endpoint pattern | Required role |
|---|---|
| `/api/v1/admin/**` | `ADMINISTRATOR` |
| `/api/v1/providers/**` | `SERVICE_PROVIDER` |
| `/api/v1/experts/**` | `PHOTOGRAPHY_EXPERT` |
| `/api/v1/photographers/**` | `PHOTOGRAPHER` |
| Other protected endpoints | Authenticated user |

Use the platform access token in protected API requests:

```http
Authorization: Bearer <platform-access-token>
```

Google tokens must not be used as platform API credentials.

## 7. Running and Testing

Run Identity Service tests:

```bash
mvn -f services/identity/pom.xml clean test
```

Run the service with Docker Compose:

```bash
docker compose up -d --build identity
```

Check service health:

```text
http://localhost:8080/health
```

### Manual OAuth Test

1. Start Identity Service with the `oauth` profile and valid Google credentials.
2. Open `http://localhost:5000/api/identity/oauth2/authorization/google`.
3. Complete Google authentication.
4. Verify that the callback returns a JSON response containing the platform access token and refresh token.
5. Use the platform access token to call a protected endpoint.
6. Verify that role restrictions remain enforced.

Expected authorization behavior:

- No access token: `401 Unauthorized`.
- Valid token with insufficient role: `403 Forbidden`.
- Valid token with required role: successful response.

## 8. Security Notes

- Never commit OAuth client secrets or production credentials.
- Use HTTPS for production OAuth redirect URIs.
- Keep OAuth scopes to the minimum required.
- Google email must be verified before linking an existing account.
- Disabled platform accounts cannot authenticate through Google.
- Store refresh tokens securely and revoke them when compromised.
- OAuth authorization uses a server-side session for the authorization request and state validation. Protected APIs continue to require platform JWT authentication.
