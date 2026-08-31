# Configuration And File Parsing

This package converts supported input files into domain models and manages the project schema registry.

- `AuthFileLoader`, `CollectionLoader`, `TestFileLoader`: load auth, collection, and single-test files.
- `CurlFileLoader`: tokenizes curl input and creates API tests.
- `ZeroFileLoader`, `ZeroFileParser`, `ZeroFileRequestParser`: load and parse `.zero` collections, requests, globals, and block values.
- `ZeroFileSyntax`, `ZeroFileValueParser`, `ZeroFileValidator`: recognize syntax, parse scalar/JSON values, and reject malformed configuration.
- `ZeroFileAuthResolver`: selects request-specific or global auth settings.
- `SchemaRegistry`: loads, saves, imports, validates, applies, and removes request schemas.

