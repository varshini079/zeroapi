# ZeroAPI

ZeroAPI is a dependency-free API contract runner for Java 21. Runtime code uses
only the JDK (`java.net.http`, no third-party libraries).

## Supported commands

The CLI currently supports exactly two top-level commands: `run` and `schema`.

```text
zeroapi
zeroapi run <file|curl-command> [--env file] [--request REQUEST-ID]
zeroapi schema <test-file>
zeroapi schema add <schemas.json>
zeroapi schema generate <collection.zero> --request REQUEST-ID [--expected expected.json]
```

Running the tool with no arguments prints the built-in usage summary above. The examples below show the same commands in the packaged `java -jar ...` form and the installed Windows launcher form.

## Build and run

```text
mvn package
java -jar target/zeroapi-1.0.0.jar run "curl -X GET https://api.restful-api.dev/objects/1"
java -jar target/zeroapi-1.0.0.jar run tests/requests.curl
# create the matching file first if needed, for example tests/user-test.json
java -jar target/zeroapi-1.0.0.jar run tests/user.zero
java -jar target/zeroapi-1.0.0.jar run tests/user-test.json
java -jar target/zeroapi-1.0.0.jar run tests/users.json --env environments/dev.env
java -jar target/zeroapi-1.0.0.jar run collection.zero
java -jar target/zeroapi-1.0.0.jar run collection.zero --request request-3
java -jar target/zeroapi-1.0.0.jar schema tests/user-test.json
java -jar target/zeroapi-1.0.0.jar schema add schemas/schemas.json
java -jar target/zeroapi-1.0.0.jar schema generate collection.zero --request request-3
```

## Windows installation for third-party users

ZeroAPI is distributed as a small Windows launcher directory:

```text
zeroapi/
├── zeroapi.jar
├── zeroapi.cmd
└── README.md
```

Requirements:

- Java 21 or newer installed and available on PATH
- A folder such as `C:\tools\zeroapi` or any directory you control

Build the distribution from the project root:

```powershell
mvn package
```

This creates the packaged jar in `target/zeroapi-1.0.0.jar` and copies it to the project root as `zeroapi.jar`.

Create a folder for the installed tool, for example:

```powershell
New-Item -ItemType Directory -Force -Path "C:\tools\zeroapi" | Out-Null
```

Copy these files into that folder:

```powershell
Copy-Item .\zeroapi.jar "C:\tools\zeroapi\zeroapi.jar"
Copy-Item .\zeroapi.cmd "C:\tools\zeroapi\zeroapi.cmd"
Copy-Item .\README.md "C:\tools\zeroapi\README.md"
```

Add the folder to your user PATH:

```powershell
[Environment]::SetEnvironmentVariable(
  "Path",
  $env:Path + ";C:\tools\zeroapi",
  "User"
)
```

Open a new terminal window and verify the installation:

```powershell
zeroapi
```

After that, the command works from any directory, for example:

```powershell
zeroapi run collection.zero
zeroapi schema add schemas.json
```

The Windows launcher is intentionally simple:

```bat
@echo off
java -jar "%~dp0zeroapi.jar" %*
```

This means users do not need to repeat the `java -jar zeroapi.jar ...` form each time. Once the directory is on PATH, they can invoke ZeroAPI directly as a normal command.
## CLI commands

ZeroAPI supports two main commands: `run` and `schema`. Schemas are stored directly in `schemas/schemas.json` without creating an extra editable intermediate file.

### Run command

Execute API tests from files or inline curl commands.

**Syntax:**
```text
zeroapi run <file|curl-command> [--env file] [--request REQUEST-ID]
```

**Options:**
- `--env <file>` - Load environment variables from a file
- `--request <REQUEST-ID>` - Run only a specific request from a collection

**Examples:**
```bash
# Run a single curl command
zeroapi run "curl -X GET https://api.example.com/users"

# Run a collection file
zeroapi run collection.zero

# Run a specific request from a collection
zeroapi run collection.zero --request request-3

# Run with environment variables
zeroapi run tests/users.json --env environments/dev.env

# Run a curl file
zeroapi run tests/requests.curl

# Run a single test file
zeroapi run tests/user-test.json
```

### Schema command

Create or merge schema definitions in the project registry.

#### Schema: add

Add or merge a schema registry file into the project.

**Syntax:**
```text
zeroapi schema add <schemas.json>
```

This lets users bring their own JSON schema files into the project registry. The file is merged into `schemas/schemas.json` using the request ID keys already defined inside the schema registry.

**Examples:**
```bash
# Merge a project schema registry file
zeroapi schema add schemas/schemas.json

# Merge a custom schema JSON file you already created
zeroapi schema add my-custom-schemas.json

# Merge a schema file from any other folder path
zeroapi schema add C:/tools/schemas/api-contracts.json
```

If your file contains entries like `request-1`, `request-2`, or `user-create`, those keys are added or updated in the project registry. The next `zeroapi run ...` call will automatically apply the matching schemas to requests with the same request IDs.

#### Schema: generate

Infer a JSON Schema from a request body or expected payload and save it directly to `schemas/schemas.json` under the matching `REQUEST-ID`.

**Syntax:**
```text
zeroapi schema generate <collection.zero> --request REQUEST-ID [--expected expected.json]
```

**Options:**
- `--request <REQUEST-ID>` - Request ID to save the schema under (required)
- `--expected <expected.json>` - Optional payload file to generate the schema from

**Examples:**
```bash
# Use the request body from the selected request
zeroapi schema generate collection.zero --request request-3

# Use a specific expected payload file
zeroapi schema generate collection.zero --request request-3 --expected expected.json
```

If `--expected` is not provided, ZeroAPI uses the selected request body (for example the JSON inside `data{}` or the request body field) to infer the schema.

#### Schema: from a single test file

Generate a schema directly from the body of one test file and print it. If the test has a request ID, it is also saved into `schemas/schemas.json`.

**Syntax:**
```text
zeroapi schema <test-file>
```

**Example:**
```bash
zeroapi schema tests/user-test.json  
```

This keeps the flow simple: there is no separate editable `.zeroschema` file stage.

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