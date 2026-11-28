# Expense Tracker runbook

Run commands from the repository root. Keep `.env` and any tunnel token out of Git.

## Start and inspect

```bash
cp .env.example .env             # first run only; edit passwords and JWT secret
./dev.sh rebuild                 # build and start all four services
./dev.sh status
./dev.sh check
./dev.sh logs backend
./dev.sh down                    # stops containers; preserves database volume
```

The frontend is at <http://localhost:14200>, the backend health endpoint at <http://localhost:18081/health>, and Swagger UI at <http://localhost:18081/swagger-ui/index.html>. PostgreSQL is bound to `127.0.0.1:5433`; Kafka is bound to `127.0.0.1:9092`.

## Database backup and restore

The backup script writes a custom-format PostgreSQL dump to the ignored `backups/` folder with owner-only permissions:

```bash
python3 ops/db_backup.py
```

Test a backup by restoring it into a separate, empty database. Replace the filename with the one printed by the backup command:

```bash
docker compose exec postgres sh -c 'createdb -U "$POSTGRES_USER" expense_tracker_restore_check'
python3 ops/db_restore.py backups/expense-tracker-YYYYMMDD-HHMMSS.dump \
  --database expense_tracker_restore_check \
  --confirm-database expense_tracker_restore_check
docker compose exec postgres sh -c 'psql -U "$POSTGRES_USER" -d expense_tracker_restore_check -c "SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;"'
```

The restore script requires an existing empty database and applies the dump in one transaction. To test a newer migration on a restored copy, point a backend instance at that database; Flyway applies unapplied versions at startup. Do not restore over the working database while the app is running.

## Cloudflare Tunnel

For a temporary demo, run `docker run --rm --network host cloudflare/cloudflared:latest tunnel --url http://127.0.0.1:14200`. The printed `trycloudflare.com` URL works while the command and laptop remain running.

For a stable hostname, create a named tunnel in Cloudflare and set its published application service URL to `http://frontend:80`. Copy `ops/tunnel.env.example` to `ops/tunnel.env`, set `TUNNEL_TOKEN`, and keep that file private:

```bash
cp ops/tunnel.env.example ops/tunnel.env
chmod 600 ops/tunnel.env
docker compose -f compose.yaml -f ops/compose.tunnel.yaml up -d --build --wait
```

The tunnel container joins the Compose network and reaches Nginx through the `frontend` service name. No public route is needed for PostgreSQL, Kafka or the backend port. A laptop-hosted demo is unavailable when the laptop is off or asleep. Use Cloudflare Access if the demo should be private.

See [hosting and CI](LOCAL-HOSTING-AND-CI.md) for workflow gates and hosting limits.
