# ZeroAPI

**ZeroAPI** is a zero-dependency Java CLI for running API tests and validating API contracts.

It runs on **Java 21+** and supports two top-level commands:

* `run` — execute API tests from JSON test files, `.zero` collections, or curl commands.
* `schema` — generate, add, validate, or remove JSON schemas.

---

# Installation

## Prerequisites

* Java 21+
* Maven (for cloning and to run)
* Windows PowerShell, Command Prompt, or VS Code , notepad

## Method 1 — Use `zeroapi.cmd`

Clone or download the project and open the **ZeroAPI project folder** in a terminal.

```text
zeroapi\
├── zeroapi.cmd
├── zeroapi.jar
└── ...
```

The `zeroapi.cmd` launcher runs the JAR automatically. --> give the permission

From the project folder: in file manager type cmd 

```powershell
.\zeroapi.cmd
```
Check whether it is available:

```powershell
Get-Command zeroapi
```

## Method 2 — Run the JAR directly

Open the **ZeroAPI project folder** in a terminal.

Build the project: 

```bash
mvn package -DskipTests
```

Run the JAR:

```bash
java -jar .\target\zeroapi-1.0.0.jar run <file-name|curl-command>
```

No `PATH` configuration is required for this method.

---

# Commands

## `zeroapi`

Displays the CLI usage summary.

```text
zeroapi
```
Users can upload .json / .zero files usin  IMPORTANT

For VS Code, create or open a .zero file with:
code <filename>.zero  --> api testin
code <filename>.json  --> schema validation file

FOR Notepad
notepad <filename>.zero
notepad <filename>.json save it as All files or rename cmd to convert to .json

## `zeroapi run`

Runs API tests.

```text
zeroapi run <file-name|curl-command> [OPTIONS]
```

### Options

```text
--env <file-name>          Load environment variables
--request <REQUEST-ID>     Run one request from a collection
--timeout <duration>       Set request timeout
--fail-fast                Stop after the first failure
--quiet                    Suppress verbose output
--silent                   Same as --quiet
--verbose                  Show detailed request/response output
```

Supported timeout formats include milliseconds, seconds, and minutes.

A `.zero` collection runs all requests by default. Use `--request` to run a specific request.

---

# `zeroapi schema`

Manages JSON schemas.

```text
zeroapi schema <subcommand>
```

### Schema commands

```text
zeroapi schema <file-name>

zeroapi schema add <file-name> [--request <REQUEST-ID>]

zeroapi schema generate <file-name> --request <REQUEST-ID>

zeroapi schema validate <file-name> [--request <REQUEST-ID> | --all]

zeroapi schema remove --request <REQUEST-ID>
```

### Schema operations

| Command                                 | Purpose                                                |
| --------------------------------------- | ------------------------------------------------------ |
| `schema <file>`                         | Generate a schema from a test request body             |
| `schema add <file>`                     | Add an existing schema                                 |
| `schema add <file> --request <ID>`      | Associate a schema with a request                      |
| `schema generate <file> --request <ID>` | Generate and store a schema for one collection request |
| `schema validate <file> --request <ID>` | Validate one request against its schema                |
| `schema validate <file> --all`          | Validate all requests with registered schemas          |
| `schema remove --request <ID>`          | Remove the schema associated with a request            |

Schemas are stored in the project's `schemas/` directory and associated with requests using their `REQUEST-ID`.

---

# `.zero` Collection Format

A `.zero` file is ZeroAPI's collection format for defining one or multiple API requests.

A collection supports:

* Base URL
* Request name
* Request ID
* HTTP method
* URL
* Headers
* Parameters
* Authentication
* Request body
* Expected status
* Schema configuration
* Other supported test configuration

### Basic structure

```text
BASE_URL: https://api.example.com

REQUEST: Get User
REQUEST-ID: get-user
Method: GET
URL: /users/1
```
Supported input:

.JSON  --> single request                                     
.zero  --> a single request or multiple requests with .zero extension                                              
.curl   --> a single request  directly attac or multiple requests .curl extension                              

For complete `.zero` formats and authentication configurations, refer to the **`examples/`** folder.

---

# Environment Variables

ZeroAPI supports environment files and system/process environment variables.

Environment variables can be referenced using:

```text
{{NAME}}
```
In PowerShell, set an environment variable using before execution :

```powershell
$env:REQ_VAR = "replace-with-value" 
```

Environment variables can be used in:

* URLs
* Headers
* Parameters
* Authentication
* Request bodies

---

# Authentication

ZeroAPI supports the following authentication types:

| Auth Type | Required Fields                  |
| --------- | -------------------------------- |
| `basic`   | `type`, `username`, `password`   |
| `bearer`  | `type`, `token` or `accessToken` |
| `apikey`  | `type`, `name` or `key`, `value` |
| `oauth2`  | `type`, `grantType`, `tokenUrl`  |

### OAuth 2.0 Grant Types

| Grant Type                  | Supported |
| --------------------------- | --------- |
| `client_credentials`        | Yes       |
| `refresh_token`             | Yes       |
| `authorization_code`        | Yes       |
| `authorization_code + PKCE` | Yes       |

Additional OAuth 2.0 configuration fields are supported where applicable, including:

* `scope`
* `refresh_token`
* `authorizationUrl`
* `redirectUri`
* `tokenEndpointAuthMethod`
* `accessToken`
* `token`

For complete authentication configuration formats, refer to the **`examples/`** folder.

---

# Request and Response Validation

ZeroAPI can validate API contracts before and after requests.

Validation can check:

* HTTP status
* Headers
* Request body
* Response body
* JSON Schema constraints

Schemas are matched using the **REQUEST-ID**.

A collection can therefore contain requests with schemas and requests without schemas.

For schema formats and validation examples, refer to the **`examples/`** folder. 

---

# Expected Status

Expected HTTP status can be defined as:

* A single integer
* An array of integers

If no expected status is specified, **2xx responses pass by default**.

HTTP `401` and `403` responses are treated as failures and their response body is displayed.

For supported test formats, refer to the **`examples/`** folder.

---

# Schema Registry

Generated and imported schemas are stored under:

```text
schemas/
```

Schemas are associated with requests using their **REQUEST-ID**.

Therefore, a collection can contain multiple requests while only selected requests have schemas.

# Command Summary

```text
zeroapi

zeroapi run <file-name|curl-command> [OPTIONS]

zeroapi schema <file-name>

zeroapi schema add <file-name> [--request <REQUEST-ID>]

zeroapi schema generate <file-name> --request <REQUEST-ID>

zeroapi schema validate <file-name> --request <REQUEST-ID>

zeroapi schema validate <file-name> --all

zeroapi schema remove --request <REQUEST-ID>
```

### `run` options

```text
--env <file-name>
--request <REQUEST-ID>
--timeout <duration>
--fail-fast
--quiet
--silent
--verbose
```

---

# Basic Usage Flow

```text
Install / Clone / Download
          ↓
        Build
          ↓
    zeroapi.cmd
          ↓
     zeroapi run
          ↓
    Execute API tests
          ↓
Validate status / headers / body / schema
          ↓
       PASS / FAIL
```

For a multi-request collection:

```text
.zero collection
      ↓
Request 1
Request 2
Request 3
      ↓
Execute requests
      ↓
PASS / FAIL
```

For schema validation:

```text
Request
   ↓
Schema Registry
   ↓
Request/Response Validation
   ↓
PASS / FAIL
```

