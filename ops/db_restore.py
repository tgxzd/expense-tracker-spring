#!/usr/bin/env python3
"""Restore a custom-format backup into an existing, empty Compose PostgreSQL database."""

import argparse
import re
import subprocess
import sys
from pathlib import Path


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("backup", type=Path)
    parser.add_argument("--database", required=True,
                        help="Existing empty database to restore into")
    parser.add_argument("--confirm-database", required=True,
                        help="Repeat the database name to confirm the target")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z][a-z0-9_]*", args.database):
        parser.error("database name must use lowercase letters, digits and underscores")
    if args.database != args.confirm_database:
        parser.error("--confirm-database must match --database")
    if not args.backup.is_file():
        parser.error(f"backup not found: {args.backup}")
    try:
        with args.backup.open("rb") as stream:
            result = subprocess.run(
                ["docker", "compose", "exec", "-T", "postgres", "sh", "-c",
                 'exec pg_restore -U "$POSTGRES_USER" -d "$1" --no-owner --no-acl --single-transaction --exit-on-error',
                 "sh", args.database],
                stdin=stream, stderr=subprocess.PIPE, check=False)
    except OSError as error:
        print(f"Restore failed: {error}", file=sys.stderr)
        return 1
    if result.returncode:
        print(result.stderr.decode(errors="replace"), file=sys.stderr)
        return result.returncode
    print(f"Restored {args.backup} into {args.database}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
