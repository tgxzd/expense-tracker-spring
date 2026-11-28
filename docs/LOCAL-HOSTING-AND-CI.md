# Local hosting and CI

## Local hosting

Docker Compose runs PostgreSQL, Kafka, Spring Boot and Angular/Nginx. The frontend is on `127.0.0.1:14200`, API on `127.0.0.1:18081`, PostgreSQL on `127.0.0.1:5433` and Kafka on `127.0.0.1:9092`. Only the frontend needs to be exposed through a tunnel. The laptop must remain awake and connected for a laptop-hosted demo.

The optional named Cloudflare Tunnel override is `ops/compose.tunnel.yaml`. It reads a private token from ignored `ops/tunnel.env`; the user must create the tunnel and hostname in their Cloudflare account. [Operations](RUNBOOK.md#cloudflare-tunnel) gives the commands. No remote deployment is configured.

## GitHub Actions

The workflow in `.github/workflows/ci.yml` runs on pushes and pull requests. It has three jobs:

1. **Backend:** start a PostgreSQL service and run Maven verification.
2. **Frontend:** install with Bun and make a production Angular build.
3. **Integration:** build the packaged Compose stack, compare OpenAPI, check docs, run Python API smoke with the Kafka alert, and run Playwright in Chromium at desktop and mobile sizes.

On failure, CI uploads browser results when present and prints recent service logs. It tears down its disposable stack afterward. A local commit alone does not trigger GitHub Actions, and the workflow does not deploy the app. Check the workflow result after pushing the branch.
