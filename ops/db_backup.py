#!/usr/bin/env python3
"""Create a PostgreSQL custom-format backup from the Compose database."""

import argparse
import subprocess
import sys
from datetime import datetime
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--output", type=Path,
                        default=Path("backups") / f"expense-tracker-{datetime.now():%Y%m%d-%H%M%S}.dump")
    args = parser.parse_args()
    output = args.output.resolve()
    output.parent.mkdir(parents=True, exist_ok=True)
    if output.exists():
        parser.error(f"backup already exists: {output}")
    created = False
    try:
        with output.open("xb") as stream:
            created = True
            output.chmod(0o600)
            result = subprocess.run(
                ["docker", "compose", "exec", "-T", "postgres", "sh", "-c",
                 'exec pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc'],
                stdout=stream, stderr=subprocess.PIPE, check=False, text=False)
        if result.returncode:
            output.unlink(missing_ok=True)
            print(result.stderr.decode(errors="replace"), file=sys.stderr)
            return result.returncode
    except (OSError, FileNotFoundError) as error:
        if created:
            output.unlink(missing_ok=True)
        print(f"Backup failed: {error}", file=sys.stderr)
        return 1
    print(f"Backup saved: {output} ({output.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
