# Dapr Workflows tracing demo (Java)

Demonstrates end-to-end distributed tracing across a Spring Boot 4 Dapr Workflow application using the OpenTelemetry Java agent. Traces can be exported either to a local OTLP collector (Dapr OSS) or to a Dash0 backend through a Diagrid project. Useful for developers who want to observe workflow and activity spans alongside Dapr sidecar telemetry.

## Prerequisites

- Java 21 or newer. Check with `java -version`. The build stops with a clear message on an older JDK.
- Maven (the project includes the Maven Wrapper, `./mvnw`)
- Docker, for the local-OTel path (the app starts its Dapr sidecar and a PostgreSQL state store in containers)
- Dapr CLI 1.19.2 for the local-OTel path. If you have an older Dapr, reinstall it:
  ```
  dapr uninstall --all
  dapr init --runtime-version 1.19.2
  dapr --version
  ```
  Or use the Diagrid CLI logged in to a Diagrid project for the Diagrid path.
- An OTLP-compatible backend (the included scripts target Dash0; substitute your own endpoint if needed)
- `OTEL_AUTH_TOKEN` exported as `Bearer <your-token>` before running either script

## Run locally

1. Build the project:
   ```
   ./mvnw package
   ```
2. Run against a local Dapr sidecar with OTel auto-instrumentation:
   ```
   export OTEL_AUTH_TOKEN="Bearer <your-token>"
   ./run-with-otel.sh
   ```
3. Or run against a Diagrid project:
   ```
   export OTEL_AUTH_TOKEN="Bearer <your-token>"
   ./run-with-otel-catalyst.sh
   ```
4. Trigger a workflow via the app's REST endpoint (it returns the workflow instance ID) and check your tracing backend (Dash0 by default) for the resulting spans:
   ```
   curl -X POST http://localhost:8080/start -H "Content-Type: application/json" -d '{"content":"hello"}'
   ```

## Inspect the workflows with the Dapr Dev Dashboard

The [Dapr Dev Dashboard](https://github.com/diagridio/dev-dashboard) is a local dev tool that shows the Dapr apps running on your machine. Look at the `SimpleWorkflow` you started in the last step, its activities and their inputs and outputs.

Install it on macOS or Linux:

```sh
curl -sSL https://raw.githubusercontent.com/diagridio/dev-dashboard/main/scripts/install.sh | sh
```

Or on Windows (PowerShell):

```powershell
iwr -useb https://raw.githubusercontent.com/diagridio/dev-dashboard/main/scripts/install.ps1 | iex
```

Start it while the app is running:

```sh
diagrid-dev-dashboard
```

It opens your browser at `http://localhost:9090`. If another process already uses port 9090 (the Dapr sidecar metrics port is 9090 when it runs on your machine, as in the Diagrid path), start it on another port with `diagrid-dev-dashboard --port <port>`.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-overview-dark.png">
  <img alt="Dapr Dev Dashboard: workflow overview" src="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-overview-light.png">
</picture>

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-detail-dark.png">
  <img alt="Dapr Dev Dashboard: workflow detail" src="https://raw.githubusercontent.com/diagridio/dev-dashboard/main/docs/images/workflow-detail-light.png">
</picture>

## Project structure

- `pom.xml`: Spring Boot 4.2.0 with `dapr-spring-boot-starter` 1.19.1 with the Spring Boot OpenTelemetry starter and the OTel Logback appender.
- `src/main/java/...` — workflow, activity, and controller sources.
- `src/main/resources/application.properties`, `logback-spring.xml` — Spring and logging configuration.
- `run-with-otel.sh` — runs locally via `./mvnw spring-boot:test-run` with the OpenTelemetry Java agent (v2.14.0) attached.
- `run-with-otel-catalyst.sh` — same, but wrapped in `diagrid dev run` so the app connects to a Diagrid project.

## Related

- [Dapr observability docs](https://docs.dapr.io/operations/observability/)
- [OpenTelemetry Java agent](https://github.com/open-telemetry/opentelemetry-java-instrumentation)

---

Join the [Dapr Discord](https://diagrid.ws/dapr-discord) for Q&A and chat with other community members!
