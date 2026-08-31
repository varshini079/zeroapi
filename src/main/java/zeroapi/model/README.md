# Domain Models

Plain data objects shared by parsers, runners, validators, and reporters.

- `ApiRequest`: HTTP method, URL, headers, parameters, body, auth, and timeout data.
- `ApiTest`: named request plus request ID, timeout, contract, and assertions.
- `ContractConfig`: expected statuses, headers, schemas, body, and strictness settings.
- `TimeoutConfig`: timeout parsing, precedence resolution, formatting, and duration conversion.
- `ValidationError`: structured validation failure with display and value formatting.

