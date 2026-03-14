# Complete Guide: Spectral API Linting + Spring Boot PetStore + GitHub Actions

---

## Table of Contents

1. [Install Spectral on macOS](#1-install-spectral-on-macos)
2. [Run Spectral Against the PetStore API](#2-run-spectral-against-the-petstore-api)
3. [Understanding the Spectral Ruleset File](#3-understanding-the-spectral-ruleset-file)
4. [Building the Spring Boot Application](#4-building-the-spring-boot-application)
5. [GitHub Repository Structure](#5-github-repository-structure)
6. [GitHub Actions Workflow Explained](#6-github-actions-workflow-explained)
7. [Running the Full Pipeline](#7-running-the-full-pipeline)
8. [Troubleshooting](#8-troubleshooting)

---

## 1. Install Spectral on macOS

### Prerequisites

You need Node.js (v18+) installed. Check with:

```bash
node --version
npm --version
```

If you don't have Node.js, install it via Homebrew:

```bash
brew install node
```

### Install Spectral CLI globally

```bash
npm install -g @stoplight/spectral-cli
```

Verify the installation:

```bash
spectral --version
# Expected: 6.x.x
```

### Install the OAS ruleset (used in extends)

Spectral's built-in `spectral:oas` ruleset is bundled with the CLI — no separate install needed.

---

## 2. Run Spectral Against the PetStore API

### Option A — Lint the official PetStore URL directly

You can point Spectral at the live PetStore OpenAPI spec without downloading it:

```bash
# Lint using Spectral's default OAS rules (no custom ruleset)
spectral lint https://petstore3.swagger.io/api/v3/openapi.json

# Lint with your custom ruleset file
spectral lint https://petstore3.swagger.io/api/v3/openapi.json \
  --ruleset spectral/.spectral.yml
```

### Option B — Download the spec first (recommended for CI)

```bash
# Download the PetStore spec
curl -o openapi.json https://petstore3.swagger.io/api/v3/openapi.json

# Lint with default rules
spectral lint openapi.json

# Lint with your custom ruleset
spectral lint openapi.json --ruleset spectral/.spectral.yml
```

### Spectral output format options

```bash
# Human-readable pretty output (default)
spectral lint openapi.json --ruleset spectral/.spectral.yml --format pretty

# Compact (one violation per line)
spectral lint openapi.json --ruleset spectral/.spectral.yml --format compact

# JUnit XML (for CI reporting tools)
spectral lint openapi.json --ruleset spectral/.spectral.yml --format junit \
  --output spectral-results.xml

# JSON output
spectral lint openapi.json --ruleset spectral/.spectral.yml --format json
```

### Controlling exit codes (important for CI)

```bash
# Fail on errors only (default)
spectral lint openapi.json --fail-severity error

# Fail on warnings too
spectral lint openapi.json --fail-severity warn

# Never fail (useful in early adoption phase)
spectral lint openapi.json --fail-severity hint
```

---

## 3. Understanding the Spectral Ruleset File

The file `spectral/.spectral.yml` is your custom rule configuration. Here is a breakdown of how it works.

### File location

```
your-repo/
└── spectral/
    └── .spectral.yml   ← your custom ruleset
```

### Basic structure

```yaml
extends:
  - "spectral:oas"      # Inherit all built-in OpenAPI rules

rules:
  my-custom-rule:
    description: "Human-readable description."
    message: "Error shown to the developer: {{value}}"
    severity: error     # error | warn | info | hint
    given: "$.info"     # JSONPath: WHERE in the spec to check
    then:
      field: contact    # WHAT property to check
      function: truthy  # WHICH built-in function to apply
```

### Severity levels

| Level   | CI fails? (default) | Use case                          |
|---------|---------------------|-----------------------------------|
| `error` | ✅ Yes              | Must-fix: broken contract         |
| `warn`  | ❌ No               | Should-fix: missing descriptions  |
| `info`  | ❌ No               | Nice-to-have improvements         |
| `hint`  | ❌ No               | Stylistic suggestions             |

Control what fails CI with `--fail-severity error|warn|info|hint`.

### Built-in Spectral functions

| Function      | What it does                                    |
|---------------|-------------------------------------------------|
| `truthy`      | Field must exist and be non-empty/non-null      |
| `falsy`       | Field must be absent, null, or false            |
| `defined`     | Field must exist (can be null/false)            |
| `undefined`   | Field must NOT exist                            |
| `pattern`     | Value must match a regex (`match` or `notMatch`)|
| `enumeration` | Value must be one of a list of values           |
| `length`      | String/array length constraints (min/max)       |
| `schema`      | Value must conform to a JSON Schema             |
| `casing`      | Value must be camelCase, kebab-case, etc.       |

### JSONPath `given` examples

```yaml
"$.info"                          # The info object
"$.paths"                         # All paths
"$.paths[*]~"                     # Path keys (e.g. /pets, /pets/{id})
"$.paths[*][*]"                   # All operations
"$.paths[*][get,post,put,delete]" # Specific HTTP methods only
"$.components.schemas[*]"         # All component schemas
"$.paths[*][*].parameters[*]"     # All parameters in all operations
"$.paths[*][*].responses[*]"      # All responses
```

### How to feed the ruleset to Spectral

**Local file (most common):**

```bash
spectral lint api/openapi.yml --ruleset spectral/.spectral.yml
```

**Remote ruleset URL:**

```bash
spectral lint api/openapi.yml \
  --ruleset https://raw.githubusercontent.com/your-org/your-repo/main/spectral/.spectral.yml
```

**Inside the spec itself** (auto-discovery): If you place `.spectral.yml` or `.spectral.yaml` in the same directory as the spec, Spectral will pick it up automatically:

```bash
# If openapi.yml and .spectral.yml are in the same folder:
spectral lint openapi.yml   # Ruleset is auto-discovered
```

**Extend multiple rulesets:**

```yaml
extends:
  - "spectral:oas"
  - "https://unpkg.com/@stoplight/spectral-owasp-ruleset@1/dist/ruleset.mjs"
```

---

## 4. Building the Spring Boot Application

### Project structure

```
spring-boot-app/
├── pom.xml
└── src/
    └── main/
        ├── java/com/example/petstore/
        │   ├── PetstoreClientApplication.java   ← Main entry point
        │   ├── config/
        │   │   └── WebClientConfig.java          ← HTTP client config
        │   ├── controller/
        │   │   └── PetController.java            ← REST endpoints
        │   ├── model/
        │   │   └── Pet.java                      ← Pet data model
        │   └── service/
        │       └── PetService.java               ← Business logic
        └── resources/
            └── application.yml                   ← App configuration
```

### Build and run locally

```bash
cd spring-boot-app

# Build
mvn clean package

# Run
mvn spring-boot:run

# Or run the JAR directly
java -jar target/petstore-client-1.0.0.jar
```

### Test the endpoints

```bash
# Health check
curl http://localhost:8080/api/health

# All available pets
curl http://localhost:8080/api/pets

# Filter by status
curl "http://localhost:8080/api/pets?status=sold"

# Get pet by ID
curl http://localhost:8080/api/pets/1

# Find by tags
curl "http://localhost:8080/api/pets/find-by-tags?tags=tag1&tags=tag2"
```

---

## 5. GitHub Repository Structure

```
your-repo/
├── .github/
│   └── workflows/
│       └── api-pipeline.yml        ← CI/CD pipeline
├── api/
│   └── openapi.yml                 ← Your OpenAPI spec
├── spectral/
│   └── .spectral.yml               ← Spectral ruleset
├── spring-boot-app/
│   ├── pom.xml
│   └── src/
│       └── main/...
└── README.md
```

### Push to GitHub

```bash
git init
git add .
git commit -m "feat: initial petstore api + spectral linting + spring boot"

# Create the repo on GitHub first, then:
git remote add origin https://github.com/YOUR_USERNAME/YOUR_REPO_NAME.git
git branch -M main
git push -u origin main
```

The workflow triggers automatically on push to `main` or `develop`.

---

## 6. GitHub Actions Workflow Explained

The workflow file at `.github/workflows/api-pipeline.yml` defines three sequential jobs.

### Job 1 — Swagger Validator

Uses `swagger-cli` (the official Swagger tooling) to validate your OpenAPI spec structurally — checking for valid YAML/JSON syntax and correct OpenAPI 3.x schema compliance.

```yaml
- name: Install swagger-cli
  run: npm install -g @apidevtools/swagger-cli

- name: Validate OpenAPI spec
  run: swagger-cli validate api/openapi.yml
```

**What swagger-cli catches:**
- Broken YAML/JSON syntax
- Missing required OpenAPI fields (`info`, `paths`, etc.)
- Invalid `$ref` references pointing to non-existent components
- Circular references

### Job 2 — Spectral Lint

Runs after Job 1 passes (`needs: swagger-validate`). Uses your custom ruleset.

```yaml
- name: Run Spectral lint
  run: |
    spectral lint api/openapi.yml \
      --ruleset spectral/.spectral.yml \
      --format pretty \
      --fail-severity error
```

The `--ruleset spectral/.spectral.yml` flag tells Spectral exactly where to find your rules file. The path is relative to the repository root.

A JUnit XML report is also generated and published via `mikepenz/action-junit-report`, making lint results visible in the GitHub Actions UI as a test report.

### Job 3 — Build Spring Boot

Runs after both lint jobs pass. Uses Maven to build and test the Spring Boot application.

### Dependency chain

```
swagger-validate ──→ spectral-lint ──→ build
```

If Swagger validation fails, Spectral lint is skipped. If either fails, the Spring Boot build is skipped.

---

## 7. Running the Full Pipeline

### Trigger the workflow

**On push:**
```bash
git add api/openapi.yml
git commit -m "fix: add missing operationId to /pets endpoint"
git push
```

**Manually via GitHub UI:**
1. Go to your repository on GitHub
2. Click **Actions** tab
3. Select **API Validation & Linting Pipeline**
4. Click **Run workflow**

### View results

1. Go to your repo → **Actions** tab
2. Click on the running or completed workflow
3. Expand each job to see step-by-step logs
4. Spectral violations appear in the **Spectral Lint Results** check (JUnit report)

### Interpreting Spectral output

```
/api/openapi.yml
  34:5  error  operation-operationId-required  Operation must define an operationId.
  34:5  warn   operation-description-required  Operation is missing a description.
  12:3  warn   info-license                    Info object must contain a license field.

3 problems (1 error, 2 warnings)
```

- The number before the colon is the **line** in your OpenAPI file
- `error` violations cause the pipeline to fail
- `warn` violations are reported but do not fail (by default)

---

## 8. Troubleshooting

### "Cannot find ruleset" error

```
Error: Could not parse ruleset at spectral/.spectral.yml
```

**Fix:** Ensure the `--ruleset` path is relative to where you run the command, or use an absolute path.

### Spectral extends fails

```
Error: Unable to load spectral:oas
```

**Fix:** Re-install the CLI: `npm install -g @stoplight/spectral-cli`

### Spring Boot: WebClient connection refused

The upstream PetStore at `https://petstore3.swagger.io` can be flaky. If you see connection errors:

```bash
# Override the base URL via environment variable
PETSTORE_BASE_URL=https://petstore3.swagger.io/api/v3 mvn spring-boot:run
```

### GitHub Actions: workflow not triggering

Ensure the `on.push.paths` filter in the workflow matches files you're actually changing:

```yaml
on:
  push:
    branches: ["main"]
    paths:
      - "api/**"
      - "spectral/**"
```

If you push a change to `spring-boot-app/` only, the workflow won't trigger because it doesn't match any of the listed paths. Add `"spring-boot-app/**"` to the paths list if needed.
