 # ZeroAPI

**ZeroAPI** is a zero-dependency Java CLI for running API tests and validating API contracts.

It runs on **Java 21+** and supports two top-level commands:

* `run` — execute API tests from a single test file, `.zero` collection, curl command, or JSON test file.
* `schema` — generate, add, validate, or remove JSON schemas.

---

# Installation

You can use ZeroAPI in two ways:

1. **Clone/download the project and use `zeroapi.cmd`**
2. **Run the JAR manually with Java**

## Option 1 — Clone or download and use `zeroapi.cmd`

### Prerequisites

You need:

* Java 21 or newer
* Windows terminal such as PowerShell, Command Prompt, VS Code Terminal

Check Java:

```powershell
java -version
```

### Clone the repository

```powershell
git clone <repository-url>
cd <project-folder>
```

Or download and extract the project manually.

### Build ZeroAPI

From the project root:

```powershell
mvn package -DskipTests
```

The JAR will be created under:

```text
target\zeroapi-1.0.0.jar
```

### Run `zeroapi.cmd`

If `zeroapi.cmd` is in the project root, run:

```powershell
.\zeroapi.cmd
```

Then ZeroAPI commands can be used through:

```powershell
.\zeroapi.cmd run <file-name>
```

or, after adding the project folder to PATH:

```powershell
zeroapi run <file-name>
```

### Add ZeroAPI to PATH

If you want to use `zeroapi` from any terminal:

```powershell
[Environment]::SetEnvironmentVariable(
    "Path",
    [Environment]::GetEnvironmentVariable("Path", "User") + ";<zeroapi-folder>",
    "User"
)
open cmd in  file manaer wit tis project opened 
```

Open a new terminal and verify:

```powershell
Get-Command zeroapi
```

Then:

```powershell
zeroapi
```

### `zeroapi.cmd`

The launcher should be in the same directory as `zeroapi.jar` and contain:

```bat
@echo off
java -jar "%~dp0zeroapi.jar" %*
```

Required layout:

```text
<zeroapi-folder>\
├── zeroapi.cmd
├── zeroapi.jar
└── README.md
```

The launcher works because `%~dp0` points to the directory containing `zeroapi.cmd`.

---

# Option 2 — Run manually with Java

You do not need to add ZeroAPI to PATH.

Build the project:

```powershell
mvn package -DskipTests
```

Run it directly:

```powershell
java -jar .\target\zeroapi-1.0.0.jar run <file-name>
```

For example, from the project root:

```powershell
java -jar .\target\zeroapi-1.0.0.jar run .\tests\<file-name>
```

You can also provide the full path:

```powershell
java -jar "<path-to-zeroapi.jar>" run "<path-to-file>"
```

This is the simplest method when you do not want to modify PATH.

---

# Commands

## 1. `zeroapi`

Displays the CLI usage summary.

```text
zeroapi
```

---

# 2. `zeroapi run`

Runs API tests.

```text
zeroapi run <file-name|curl-command> [OPTIONS]
```

### Supported input

`run` can execute:

* A single JSON test file
* A `.zero` collection containing one or multiple requests
* A curl command
* A supported test/curl file

### Options

```text
--env <file-name>           Load environment variables
--request <REQUEST-ID>     Run only one request from a collection
--timeout <duration>       Set request timeout
--fail-fast                Stop after the first failure
--quiet                    Suppress verbose output
--silent                   Same as quiet
--verbose                  Show detailed request/response output
```

### Run a single test

```powershell
zeroapi run <file-name>
```

### Run a multi-request `.zero` collection

```powershell
zeroapi run <file-name>.zero
```

All requests in the collection are executed unless `--request` is supplied.

### Run one request from a collection

```powershell
zeroapi run <file-name>.zero --request <REQUEST-ID>
```

The request can be selected by its request ID or name.

### Use an environment file

```powershell
zeroapi run <file-name> --env <environment-file>
```

### Set timeout

```powershell
zeroapi run <file-name> --timeout 5000
```

Supported duration formats include:

```text
5000
30s
2m
```

### Stop on the first failure

```powershell
zeroapi run <file-name> --fail-fast
```

### Quiet output

```powershell
zeroapi run <file-name> --quiet
```

or:

```powershell
zeroapi run <file-name> --silent
```

### Detailed output

```powershell
zeroapi run <file-name> --verbose
```

Verbose output includes detailed request/response information, with secrets masked where applicable.

### Run curl

```powershell
zeroapi run "curl -X GET https://api.example.com/users"
```

---

# 3. `zeroapi schema`

Schema commands are used to generate, import, validate, and remove JSON schemas.

```text
zeroapi schema <subcommand>
```

Supported subcommands:

```text
schema <file-name>
schema add <file-name> [--request <REQUEST-ID>]
schema generate <file-name> --request <REQUEST-ID>
schema validate <file-name> [--request <REQUEST-ID> | --all |--request <REQUEST-ID>,<REQUEST-ID-1>]
schema remove --request <REQUEST-ID>
```

## Generate a schema from a test file

```powershell
zeroapi schema <file-name>
```

The request body is used to infer a JSON Schema.

If the test has a request ID, the generated schema can be stored in the project's schema registry.

## Add an existing schema

```powershell
zeroapi schema add <file-name>
```

A schema file or request-ID registry can be imported.

To associate it with one request:

```powershell
zeroapi schema add <file-name> --request <REQUEST-ID>
```

## Generate a schema for one collection request

```powershell
zeroapi schema generate <file-name>.zero --request <REQUEST-ID>
```

The schema is generated for the selected request and stored using its request ID.

## Validate requests against schemas

Validate one request:

```powershell
zeroapi schema validate <file-name>.zero --request <REQUEST-ID>
```

Validate all requests:

```powershell
zeroapi schema validate <file-name>.zero --all
```

Validation prints PASS/FAIL results and returns a non-zero exit code when validation fails.

## Remove a schema

```powershell
zeroapi schema remove --request <REQUEST-ID>
```

The schema associated with that request ID is removed from the schema registry.

---

# `.zero` Collection Files

A `.zero` file is ZeroAPI's collection format for defining one or multiple API requests.

A collection can contain:

* A single request
* Multiple requests
* Request IDs/names
* HTTP method
* URL
* Headers
* Parameters
* Authentication
* Request body
* Expected status
* Other supported test configuration

A `.zero` collection can therefore be used for both **single-API testing and multi-API test execution**.

## Important `.zero` rules

### Request ID

Requests can have a request ID/name.

The request ID is important when using:

```text
--request <REQUEST-ID>
```

and when associating schemas with requests.

Schemas are stored using the request ID as the registry key.

### Method and URL

`method` and `url` can be defined for a request.

They may also be placed at the top level where supported.

### Request body

`body` can contain any valid JSON value.

This means the body does not have to be an object. It can be another valid JSON value supported by the test format.

### Multiple requests

A `.zero` collection can contain multiple request definitions.

Running:

```powershell
zeroapi run <file-name>.zero
```

runs the collection.

To run only one request:

```powershell
zeroapi run <file-name>.zero --request <REQUEST-ID>
```

### Expected status

Expected statuses can be defined as:

* A single integer
* An array of integers

Without an `Expected-Status` value, only HTTP **2xx** responses pass.

HTTP `401` and `403` responses are treated as failures and their response body is printed.

---

# Environment Variables

ZeroAPI supports environment files and process environment variables.

Environment files can use:

```text
NAME=value
```

Comments start with:

```text
#
```

A JSON object can also be used as an environment file.

Variables can be referenced using:

```text
{{NAME}}
```

or:

```text
${NAME}
```

Environment variables can be used in:

* URLs
* Headers
* Parameters
* Authentication
* JSON request bodies

The system/process environment is also available.

## PowerShell environment variables

Set a variable:

```powershell
$env:API_KEY = "replace-with-key"
```

Then run:

```powershell
zeroapi run <file-name>
```

For multiple variables:

```powershell
$env:API_USERNAME = "replace-with-username"
$env:API_PASSWORD = "replace-with-password"
```

Do not commit real API keys, passwords, client secrets, refresh tokens, or access tokens to the repository.

---

# Authentication

ZeroAPI supports:

* API key
* Basic authentication
* Bearer token
* OAuth 2.0 bearer/access tokens
* OAuth 2.0 client credentials
* OAuth 2.0 refresh token
* OAuth 2.0 authorization code 
* OAuth 2.0 authorization code  + PKCE

Authentication values can use environment variables.


```powershell
$env:NAME = "replace-with-access-token"
```

Run:

```powershell
zeroapi run <file-name>
```
//refer te examples folder 
# Request and Response Validation

ZeroAPI can validate API contracts before and after requests.

Before sending a request, matching request contracts/schemas can be checked.

After receiving a response, ZeroAPI can check:

* HTTP status
* Headers
* Response body
* Supported JSON Schema constraints

Failures and contract drift are reported by the console reporter.

Schemas are matched using the request ID.

This allows a single collection to contain requests with and without schemas.

---

# Schema Registry

Generated and shared schemas are stored under the project's:

```text
schemas/
```

folder.

The registry is keyed by:

```text
REQUEST-ID
```

Therefore, a collection can contain multiple requests while only some requests have schemas.

A separate schema file is not required for every request.

For example:

```text
schemas/
├── request-1.json
├── request-3.json
└── request-5.json
```

The exact stored filenames/registry structure are managed by ZeroAPI.

---

# Supported Test Input

ZeroAPI supports:

```text
JSON test files
.zero collections
curl commands
```

A `.zero` file is particularly useful when testing multiple APIs together.

A single test can be executed directly:

```powershell
zeroapi run <file-name>
```

A collection can execute multiple requests:

```powershell
zeroapi run <file-name>.zero
```

A specific collection request can be selected:

```powershell
zeroapi run <file-name>.zero --request <REQUEST-ID>
```

---

# Quick Start

After cloning/downloading and building the project:

```powershell
mvn package -DskipTests
```

Run through the launcher:

```powershell
.\zeroapi.cmd run <file-name>
```

Or use:

```powershell
zeroapi run <file-name>
```

If PATH is not configured, run directly with Java:

```powershell
java -jar .\target\zeroapi-1.0.0.jar run <file-name>
```

For a collection:

```powershell
zeroapi run <file-name>.zero
```

For schema generation:

```powershell
zeroapi schema <file-name>
```

For schema validation:

```powershell
zeroapi schema validate <file-name>.zero --all
```

---

# Troubleshooting

## `zeroapi` is not recognized

Make sure the directory containing `zeroapi.cmd` is on PATH.

Check:

```powershell
Get-Command zeroapi
```

If it cannot be found, either add the ZeroAPI folder to PATH or use:

```powershell
.\zeroapi.cmd
```

from the project directory.

## Test file not found

Check the files in the test directory:

```powershell
Get-ChildItem <test-folder>
```

Then provide the correct path:

```powershell
zeroapi run <file-name>
```

## JAR not found

Check:

```powershell
dir .\target
```

If the JAR does not exist, build the project:

```powershell
mvn package -DskipTests
```

## OAuth `Missing tokenUrl`

The OAuth configuration does not contain the required token endpoint.

## OAuth `Missing clientId`

The client ID or its environment variable is missing.

## OAuth `Missing refreshToken`

The `refresh_token` flow requires a refresh token.

## OAuth `Missing authorizationUrl`

The browser-based `authorization_code` flow requires an authorization URL.

## OAuth callback timeout

Check:

* Browser authorization
* Port `8080`
* Redirect URI
* Provider configuration

The redirect URI must match the configured callback.

## GitHub `/user` returns `401`

A valid user access token was not issued.

Client credentials alone do not authenticate a GitHub user-profile request.

---

# Security

Never commit real secrets or access tokens.

Use environment variables:

```powershell
$env:ACCESS_TOKEN = "replace-with-token"
```

or an environment file:

```text
ACCESS_TOKEN=replace-with-token
```

Reference them from the test:

```text
{{ACCESS_TOKEN}}
```

Keep secret values outside the test files and source repository.

---

# Project Requirements

ZeroAPI is designed as a **zero-dependency Java CLI**.

Requirements:

* Java 21+
* Standard Java runtime/library APIs
* Maven for building the project

The application itself does not require third-party runtime dependencies.

---

# Command Summary

```text
zeroapi

zeroapi run <file-name|curl-command> [OPTIONS]

zeroapi schema <file-name>

zeroapi schema add <file-name> [--request <REQUEST-ID>]

zeroapi schema generate <file-name> --request <REQUEST-ID>

zeroapi schema validate <file-name> [--request <REQUEST-ID> | --all]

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

### Supported formats

```text
Single JSON test
Single-request.zero
Multiple-request.zero 
Curl command
```

### Schema operations

```text
Generate
Add
Validate
Remove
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
     run <file>
          ↓
   Execute API tests
          ↓
Validate status / headers / body / schema
          ↓
       PASS / FAIL
```

For collections:

```text
<file-name>.zero
      ↓
Request 1
Request 2
Request 3
   ...
      ↓
Execute all
      ↓
PASS / FAIL
```

Or select one request:

```text
<file-name>.zero
      ↓
--request <REQUEST-ID>
      ↓
Execute selected request
```

ZeroAPI therefore supports both **single API tests and multi-request API collections** through the same CLI.
