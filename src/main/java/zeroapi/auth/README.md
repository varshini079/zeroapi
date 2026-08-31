# Authentication

Authentication handlers add API-key, Basic, and Bearer credentials to requests. OAuth flow classes obtain tokens using client credentials, refresh tokens, or authorization code plus PKCE.

- `AuthHandler`: common request/header application and auth-type factory helpers.
- `ApiKeyAuthHandler`, `BasicAuthHandler`, `BearerAuthHandler`: concrete credential handlers and accessors.
- `OAuthAuthHandler`: resolves and applies OAuth bearer credentials.
- `OAuthToken`, `TokenCache`: token value/expiry model and in-memory cache operations.
- `OAuthTokenProvider`: resolves OAuth settings, builds form requests, parses tokens, and persists refresh tokens.
- `ClientCredentialsFlow`, `RefreshTokenFlow`, `AuthorizationCodeFlow`: OAuth grant exchanges; the latter also handles the browser callback.
- `PkceHelper`: creates and resolves PKCE verifiers and challenges.

