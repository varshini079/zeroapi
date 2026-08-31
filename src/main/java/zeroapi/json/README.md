# JSON Support

This package provides the dependency-free JSON parser, tree model, and writer used throughout the application.

- `JsonParser`, `ReaderBasedJsonParser`, `ParserBase`, `JsonParserEngine`: parse JSON text/readers and validate tokens.
- `JsonNode`: immutable-style tree facade with object, array, scalar, and null node types.
- `JsonWriter`, `JsonGenerator`: compact and pretty JSON serialization.
- `DupDetector`: detects duplicate object keys while parsing.
- `JsonParseException`: reports malformed JSON with source position information.

