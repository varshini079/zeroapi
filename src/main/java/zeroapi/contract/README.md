# Contract Validation

Contract classes compare API requests and responses with expected statuses, headers, bodies, and JSON Schema-like definitions.

- `ContractValidator`: validates requests, responses, and schema values, returning `ValidationError` objects.
- `DriftDetector`: compares expected and actual response data to report contract drift.
- `SchemaGenerator`: infers schemas from Java values or JSON text.
- `SchemaParser`: reads schema JSON from strings, paths, or readers.

