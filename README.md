# ZeroAPI

ZeroAPI is a zero-dependency Java CLI for running API tests and validating API contracts.

It runs on Java 21+ and supports two top-level commands:

- `run` to execute a test file, a `.zero` collection, a curl command, or a JSON test file
- `schema` to add, generate, validate, or remove schemas

---

## Quick start

### Prerequisites

- Java 21 or newer installed
- A terminal such as PowerShell, Command Prompt, VS Code terminal, or Git Bash

Check Java:

```powershell
java -version
```

Build the project:

```powershell
cd D:\java\javayt\zeroapi
mvn package -DskipTests
```

Verify the jar exists:

```powershell
dir .\target
```

You should see a file like:

```text
target\zeroapi-1.0.0.jar
```

---

## Run the app without installing it

From the project root, run the jar directly:

```powershell
cd /d D:\java\javayt\zeroapi
java -jar .\target\zeroapi-1.0.0.jar run .\tests\rfres1.zero
```

If you are in a different folder, use the full path:

```powershell
java -jar "D:\java\javayt\zeroapi\target\zeroapi-1.0.0.jar" run "D:\java\javayt\zeroapi\tests\refres.zero"
```

This is the safest method if you do not want to change your system PATH.

---

## Windows installation options

### Option 1: Install as a local command using PATH

Create a folder for the tool, for example:

```powershell
New-Item -ItemType Directory -Force -Path "C:\tools\zeroapi" | Out-Null
```

Copy the built jar and launcher into that folder:

```powershell
Copy-Item "D:\java\javayt\zeroapi\target\zeroapi-1.0.0.jar" "C:\tools\zeroapi\zeroapi.jar"
Copy-Item "D:\java\javayt\zeroapi\zeroapi.cmd" "C:\tools\zeroapi\zeroapi.cmd"
```

Add the folder to your user PATH:

```powershell
$env:Path = "$env:Path;C:\tools\zeroapi"
[Environment]::SetEnvironmentVariable(
  "Path",
  [Environment]::GetEnvironmentVariable("Path", "User") + ";C:\tools\zeroapi",
  "User"
)
```

Then open a new terminal and verify:

```powershell
zeroapi
Get-Command zeroapi
```

Important:

- The file must be named exactly `zeroapi.cmd`
- It must live in the same directory that is on your PATH
- The jar must also be in that same folder, named `zeroapi.jar`

Example layout:

```text
C:\tools\zeroapi\
├── zeroapi.cmd
├── zeroapi.jar
└── README.md
```

The launcher file should look like this:

```bat
@echo off
java -jar "%~dp0zeroapi.jar" %*
```

That line is correct only if `zeroapi.jar` is in the same folder as `zeroapi.cmd`.

---

### Option 2: Add the project folder to PATH directly

If you want to run ZeroAPI from the source folder without copying files:

```powershell
$env:Path = "$env:Path;D:\java\javayt\zeroapi"
[Environment]::SetEnvironmentVariable(
  "Path",
  [Environment]::GetEnvironmentVariable("Path", "User") + ";D:\java\javayt\zeroapi",
  "User"
)
```

Then start a new terminal and call:

```powershell
cd /d D:\java\javayt\zeroapi
zeroapi run .\tests\rfres1.zero
```

This works only if the project folder contains a runnable launcher file such as `zeroapi.cmd`.

---

### Option 3: Run with Java directly (no PATH changes)

This is the simplest install for quick local use:

```powershell
cd /d D:\java\javayt\zeroapi
java -jar .\target\zeroapi-1.0.0.jar run .\tests\rfres1.zero
```

If the jar is missing, build it first:

```powershell
mvn package -DskipTests
```

---

## All available commands

### `run`

```text
Usage: run <file|curl-command> [OPTIONS]

Options:
  --env <file>             : Load environment variables from a file
  --request REQUEST-ID     : Run only a specific request by ID or name
  --timeout <ms|30s|2m>    : Set timeout
  --fail-fast              : Stop on first failure
  --quiet / --silent        : Suppress verbose output
  --verbose                : Show detailed output
```

Examples:

```powershell
zeroapi run .\tests\rfres1.zero
zeroapi run .\tests\rfres1.zero --verbose
zeroapi run .\tests\rfres1.zero --request req-1
zeroapi run "curl -X GET https://api.example.com/users"
zeroapi run .\tests\users.json --env .\environments\dev.env
```

Equivalent direct Java usage:

```powershell
java -jar .\target\zeroapi-1.0.0.jar run .\tests\rfres1.zero
```

---

### `schema`

```text
Usage: schema <subcommand> [OPTIONS]

Subcommands:
  schema <test-file>
  schema add <schema-file> [--request REQUEST-ID]
  schema generate <collection.zero> --request REQUEST-ID
  schema validate <collection.zero> [--request REQUEST-ID | --all]
  schema remove --request REQUEST-ID
```

Examples:

```powershell
zeroapi schema .\tests\user-test.json
zeroapi schema add .\schemas\schemas.json
zeroapi schema generate .\tests\user.zero --request request-3
zeroapi schema validate .\tests\user.zero --request req-1
zeroapi schema validate .\tests\user.zero --all
zeroapi schema remove --request req-1
```

Equivalent direct Java usage:

```powershell
java -jar .\target\zeroapi-1.0.0.jar schema .\tests\user-test.json
```

---

## Common Windows usage patterns

### Run from project root

```powershell
cd /d D:\java\javayt\zeroapi
zeroapi run .\tests\rfres1.zero
```

### Run from any folder after install

```powershell
zeroapi run "D:\java\javayt\zeroapi\tests\refres.zero"
```

### Run without a global launcher

```powershell
cd /d D:\java\javayt\zeroapi
java -jar .\target\zeroapi-1.0.0.jar run .\tests\rfres1.zero
```

---

## Create files in VS Code, Notepad, and Notepad++

### VS Code

```powershell
code .\tests\my-api.zero
```

Or open the folder in VS Code and create a new file manually.

### Notepad

```powershell
notepad .\tests\my-api.zero
```

### Notepad++

```powershell
"C:\Program Files\Notepad++\notepad++.exe" .\tests\my-api.zero
```

If Notepad++ is installed in a different folder, adjust the path accordingly.

---

## Troubleshooting

### Error: Test file not found

This usually means the file path is wrong or the requested file does not exist.

Check the exact path:

```powershell
Get-ChildItem .\tests
```

Then run:

```powershell
zeroapi run .\tests\rfres1.zero
```

### `zeroapi` is not recognized

Make sure the folder containing `zeroapi.cmd` is on your PATH, then open a new terminal and run:

```powershell
Get-Command zeroapi
```

### `java -jar ...` says file not found

Make sure the jar exists:

```powershell
dir .\target
```

If it is missing, build it again:

```powershell
mvn package -DskipTests
```

---

## Example project flow

```powershell
cd /d D:\java\javayt\zeroapi
mvn package -DskipTests
zeroapi run .\tests\rfres1.zero
zeroapi schema .\tests\user-test.json
```

This is the shortest path for users who want to install ZeroAPI quickly on Windows and start running tests immediately.


```

The generated contracts and shared schemas live under the project `schemas/` folder. The registry is keyed by `REQUEST-ID`, so a collection can mix request files with and without schemas without needing a separate file for each request.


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