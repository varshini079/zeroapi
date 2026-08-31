# ZeroAPI stdlib substitutions

This project keeps a zero-dependency runtime by using only the Java platform library.

- java.net.http.HttpClient / HttpRequest / HttpResponse
  Replaces OkHttp and Apache HttpClient for REST calls and OAuth token exchange.

- java.nio.file.Files and Path
  Replaces filesystem helper libraries for reading config files, writing generated schemas, and walking workspace files.

- java.util.regex.Pattern and Matcher
  Replaces regex dependency libraries used in environment variable substitution and request parsing.

- java.util.HexFormat
  Replaces commons-codec-style hex formatting for any byte-to-hex conversion work.

- java.security.MessageDigest
  Replaces external hashing libraries for SHA-256 used in PKCE code challenges.

- javax.crypto
  Replaces third-party crypto helpers for secure key derivation and signing-related functionality.

- java.util.zip
  Replaces zip/gzip helper libraries for compression-related work where the project needs archive handling.

- java.util.concurrent and virtual threads
  Replaces executor/thread-pool libraries by using Java 21+ virtual threads for API request orchestration.

- java.util.Properties and java.util.Map
  Replaces dotenv/config parser libraries for environment files and key/value config loading.

- java.time
  Replaces time/date helper libraries for duration and timestamp handling.

- java.net.URI
  Replaces URL helper libraries for request-target construction and validation.

- java.util.List / Set / Map / ArrayList / LinkedHashMap
  Replaces common collection library usage that would otherwise come from extra packages.

- java.lang.StringBuilder / String methods
  Replaces string utility packages for formatting, joining, and normalization.

This project does not use Maven or NuGet runtime dependencies. The only build-time tooling is the JDK and the Maven compiler/jar plugins declared in [pom.xml](pom.xml).
# ZeroAPI stdlib substitutions

This project stays zero-dependency by using only the Java platform library. The main “package killer” is JSON handling: instead of pulling in Jackson, Gson, or a JSON library, ZeroAPI implements its own parser and serializer with the JDK.

## Package killer: JSON
- Replaced: Jackson / Gson / JSON-B / org.json
- Stdlib used: java.lang, java.util, java.io, java.nio.charset, java.util.regex, java.util.Map, java.util.List, StringBuilder, Character, and a hand-rolled parser for JSON text

Why this is valid:
- Java 25 does not ship a JSON library in java.base.
- The project still keeps a zero-dependency runtime by writing the parser and serializer directly against the standard library.

### Covered
- JSON objects, arrays, strings, numbers, booleans, and null
- Nested structures and mixed types
- Escaped characters and Unicode escapes
- Number validation for standard JSON numeric forms
- Pretty-printing and compact JSON output
- Basic schema inference and validation used by API contract checks
- Duplicate-key detection for the project’s validation workflow
- Position-aware parse errors for easier debugging

### Not covered
- JSON5 / JSONC comments or trailing commas
- YAML/TOML parsing
- Streaming huge payloads
- Full general-purpose JSON ecosystem features such as XPath/JSONPath, schema validation beyond the project’s limited contract checks, or complex DOM tooling
- Performance tuning for very large files or production-scale ingestion

## Other stdlib substitutions
- java.net.http.HttpClient / HttpRequest / HttpResponse
  Replaces OkHttp or Apache HttpClient for REST calls and OAuth token exchange.

- java.nio.file.Files and Path
  Replaces file-system helper libraries for reading config, schema, and test files.

- java.util.regex.Pattern and Matcher
  Replaces regex helper libraries used in variable resolution and text extraction.

- java.security.MessageDigest
  Replaces hashing libraries for SHA-256-based PKCE challenges.

- javax.crypto
  Replaces third-party crypto helpers for secure key-derivation and related operations.

- java.util.Properties
  Replaces config/env parser libraries for environment loading.

- java.util.concurrent and virtual threads
  Replaces executor/threading libraries for request orchestration.

## Honest project limitations
- This is not a general-purpose JSON library for every ecosystem.
- It is optimized for API test execution, schema validation, and contract checks.
- It does not aim to match the breadth or performance of mature third-party JSON stacks.
- It does not provide full JSON5 support, streaming parsers, or a large feature set beyond what the project needs.
- The project intentionally keeps behavior tight and predictable rather than adding broader but unnecessary dependencies.

This project is therefore zero-dependency by design: it uses only the Java standard library and no third-party runtime packages.