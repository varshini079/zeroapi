# ZeroAPI .zero examples

This folder shows the supported .zero file patterns that match the current parser behavior in this project.

## Validation rules

- `AUTH:` is optional.
- A request can use a global `AUTH:` block for all requests, or a per-request `Auth:` block.
- If `AUTH:` is used with `requestIds`, it applies only to matching requests.
- If no auth is needed, omit `AUTH:` and `Auth:` completely.
- `REQUEST-ID` is strongly recommended for all requests; it is required for reliable schema matching, request selection, and multi-request collection behavior.
- `WAIT:` is not a supported .zero field in the parser. Use `TIMEOUT:` instead.

## Supported top-level items

- `AUTH:`
- `BASE_URL:`
- `TIMEOUT:`
- `REQUEST:`

## Supported request fields

- `REQUEST-ID:`
- `Method:`
- `URL:`
- `Headers:`
- `Body:`
- `Auth:`
- `Expected-Status:`
- `Expected-Body:`
- `Expected-Response-Header:`

## Single-request file format

```text
BASE_URL: https://api.example.com
REQUEST: get-user
REQUEST-ID: get-user
Method: GET
URL: /users/42
Headers:
  Accept: application/json
Expected-Status: 200
```

## Multi-request collection format

```text
BASE_URL: https://api.example.com

REQUEST: list-users
REQUEST-ID: list-users
Method: GET
URL: /users
Expected-Status: 200

REQUEST: create-user
REQUEST-ID: create-user
Method: POST
URL: /users
Headers:
  Content-Type: application/json
Body:
{
  "name": "Alice",
  "email": "alice@example.com"
}
Expected-Status: 201
```

## Auth examples

Global auth:

```text
AUTH:
  type: bearer
  token: {{ACCESS_TOKEN}}
```

Request-scoped auth:

```text
REQUEST: get-user
REQUEST-ID: get-user
Method: GET
URL: /users/42
Auth:
  type: bearer
  token: {{ACCESS_TOKEN}}
```

Scoped auth by request id:

```text
AUTH:
  type: bearer
  token: {{ACCESS_TOKEN}}
  requestIds:
    - get-user
    - update-user
```

## HTTP methods covered in this folder

- GET
- POST
- PUT
- PATCH
- DELETE

## Timeout format

```text
TIMEOUT: 30s
```

The parser accepts numeric values, millisecond/second/minute/hour suffixes, and `infinite`.
