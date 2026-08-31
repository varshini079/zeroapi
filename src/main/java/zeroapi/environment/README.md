# Environment Values

`EnvFileLoader` reads `NAME=value` or JSON environment files. `VariableResolver` combines those values with optional process variables and resolves `{{NAME}}` and `${NAME}` placeholders in strings and nested values.

