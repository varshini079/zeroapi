# Auth examples

ZeroAPI currently supports 4 auth handler types:

- `basic`
- `bearer`
- `apikey`
- `oauth2`

OAuth2 is implemented as a token-based auth flow and supports 3 grant types:

- `client_credentials`
- `refresh_token`
- `authorization_code` +

## Required fields by type

### Basic auth

```text
AUTH:
  type: basic
  username: {{API_USERNAME}}
  password: {{API_PASSWORD}}
```

Required:
- `type`
- `username`
- `password`

### Bearer auth

```text
AUTH:
  type: bearer
  token: {{ACCESS_TOKEN}}
```

Required:
- `type`
- `token` or `accessToken`

### API key auth

```text
AUTH:
  type: apikey
  name: X-API-Key
  value: {{API_KEY}}
```

Required:
- `type`
- `name` or `key`
- `value`

### OAuth2 auth

```text
AUTH:
  type: oauth2
  grantType: client_credentials
  tokenUrl: https://auth.example.com/oauth/token
  clientId: {{CLIENT_ID}}
  clientSecret: {{CLIENT_SECRET}}
```

Required:
- `type`
- `grantType`
- `tokenUrl`
- `clientId`
- `clientSecret` for confidential clients

Additional supported OAuth fields:
- `scope`
- `refresh_token`
- `authorizationUrl`
- `redirectUri`
- `tokenEndpointAuthMethod`
- `accessToken` / `token`

## Files in this folder

- `basic.zero` — Basic auth example
- `bearer.zero` — Bearer token example
- `api-key.zero` — API key example
- `oauth-client-credentials.zero` — OAuth client credentials flow
- `oauth-refresh-token.zero` — OAuth refresh token flow
- `oauth-authorization-code.zero` — OAuth authorization code flow
- `SingleApi.zero` — Generic single-request example using a bearer token

## Example usage

Each file can be used as a standalone .zero request or embedded as a global `AUTH:` block in a collection.
