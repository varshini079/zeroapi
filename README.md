# ZeroAPI

ZeroAPI is a dependency-free API contract runner for Java 21. Runtime code uses
only the JDK (`java.net.http`, no third-party libraries).

## Build and run

```text
mvn package
java -jar target/zeroapi-1.0.0.jar run "curl -X GET https://api.restful-api.dev/objects/1"
java -jar target/zeroapi-1.0.0.jar run tests/requests.curl
java -jar target/zeroapi-1.0.0.jar run tests/user.zero
java -jar target/zeroapi-1.0.0.jar run tests/user-test.json
java -jar target/zeroapi-1.0.0.jar run tests/users.json --env environments/dev.env
java -jar target/zeroapi-1.0.0.jar run collection.zero
java -jar target/zeroapi-1.0.0.jar run collection.zero --request request-3
java -jar target/zeroapi-1.0.0.jar schema tests/user-test.json
java -jar target/zeroapi-1.0.0.jar schema add schemas/schemas.json
java -jar target/zeroapi-1.0.0.jar schema generate collection.zero --request request-3 --expected expected.json
java -jar target/zeroapi-1.0.0.jar schema compile schemas/request-3.zeroschema --request request-3
```
{
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "Generated Schema",
  "type": "object",
  "properties": {
    "name": {
      "type": "string"
    },
    "method": {
      "type": "string"
    },
    "url": {
      "type": "string",
      "format": "uri"
    },
    "headers": {
      "type": "object",
      "properties": {
        "Accept": {
          "type": "string"
        }
      },
      "required": [
        "Accept"
      ]
    },
    "expectedStatus": {
      "type": "integer"
    }
  },
  "required": [
    "name",
    "method",
    "url",
    "headers",
    "expectedStatus"
  ]
}
## CLI commands

ZeroAPI supports a project-scoped schema registry under `schemas/schemas.json` and optional per-request schema resolution by `REQUEST-ID`.

- `zeroapi run collection.zero` runs all requests in a `.zero` collection.
- `zeroapi run collection.zero --request request-3` runs only the request whose `REQUEST-ID` is `request-3`.
- `zeroapi schema add schemas.json` copies or merges the provided schema registry into the project's `schemas/` directory as `schemas/schemas.json`.
- `zeroapi schema generate collection.zero --request request-3 --expected expected.json` infers a JSON Schema from the expected payload, writes an editable contract file to `schemas/request-3.zeroschema`, and stores the generated schema in the project registry.
- `zeroapi schema compile schemas/request-3.zeroschema --request request-3` reads the edited `.zeroschema` contract and writes the compiled schema into the common `schemas/schemas.json` using the `REQUEST-ID` key.
- `zeroapi schema <test-file>` keeps the older behavior of generating a JSON Schema directly from a request body.

## Multi-request `.zero` collection format

Each request inside a collection can declare a unique `REQUEST-ID` and may optionally have a matching schema. Requests without a schema are still executed with the normal runtime checks such as expected status validation.

```text
BASE_URL: https://api.example.com

REQUEST: request-1
Method: GET
URL: /users
REQUEST-ID: request-1
Expected-Status: 200

REQUEST: request-2
REQUEST-ID: request-2
Method: POST
URL: /users
Headers:
  Content-Type: application/json
Body: {"name":"Alice"}
Expected-Status: 201

REQUEST: request-3
REQUEST-ID: request-3
Method: GET
URL: /users/42
Expected-Status: 200
```

The generated contracts and shared schemas live under the project `schemas/` folder. The registry is keyed by `REQUEST-ID`, so a collection can mix request files with and without schemas without needing a separate file for each request.

## Generated `.zeroschema` contract

The generated editable contract file is plain text JSON and can be edited in Notepad or any JSON-friendly text editor. It keeps type information and required fields in a format that can be compiled into JSON Schema.

```json
{
  "requestId": "request-3",
  "$schema": "https://json-schema.org/draft/2020-12/schema",
  "title": "ZeroAPI contract for request-3",
  "type": "object",
  "required": ["id", "name"],
  "properties": {
    "id": { "type": "integer", "required": true },
    "name": { "type": "string", "required": true },
    "email": { "type": "string", "optional": true }
  }
}
```

## Test file format

```json
{
  "name": "get user",
  "request": {
    "method": "GET",
    "url": "{{baseUrl}}/users/{id}",
    "pathParams": {"id": "1"},
    "queryParams": {"verbose": "true"},
    "headers": {"Accept": "application/json"},
    "auth": {"type": "bearer", "token": "{{token}}"}
  },
  "contract": {
    "expectedStatus": 200,
    "requiredHeaders": {"Accept": "application/json"},
    "responseHeaders": {"Content-Type": "application/json"},
    "responseSchema": {
      "type": "object", "required": ["id"],
      "properties": {"id": {"type": "integer"}}
    }
  }
}
```

`method` and `url` may also be at the top level. `body` can be any JSON value.
Collections are either a JSON array of test objects or
`{"tests": [ ... ]}`. Statuses may be an integer or an array.

Environment files use `NAME=value` lines (comments begin with `#`) or a JSON
object. Values are substituted as `{{NAME}}` or `${NAME}` in URLs, headers,
parameters, authentication and JSON bodies. The process environment is also
available.

Supported authentication is API-key (`{"type":"api-key","key":"X-Api-Key",
"value":"..."}`), Basic (`username`/`password`), Bearer, and OAuth bearer
tokens (`accessToken`/`token`). Request contracts are checked before sending;
response status, headers, body and a practical JSON Schema subset are checked
afterward. Failures and contract drift are printed by the console reporter.
 java -jar target/zeroapi-1.0.0.jar run "curl -X GET https://api.restful-api.dev/objects/1"
  java -jar target/zeroapi-1.0.0.jar run tests/requests.curl     