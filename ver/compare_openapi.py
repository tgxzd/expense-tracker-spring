#!/usr/bin/env python3
"""Compare the committed OpenAPI document with the running Spring API."""

import argparse
import difflib
import json
import re
import sys
from pathlib import Path
from urllib.error import URLError
from urllib.request import urlopen


def normalized(document):
    document = dict(document)
    document["servers"] = [{"url": "/"}]
    return document


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:18081")
    parser.add_argument("--contract", type=Path, default=Path("api/openapi.json"))
    parser.add_argument("--examples", type=Path, default=Path("api/examples.md"))
    args = parser.parse_args()
    try:
        expected = normalized(json.loads(args.contract.read_text()))
        with urlopen(args.base_url.rstrip("/") + "/v3/api-docs", timeout=15) as response:
            actual = normalized(json.load(response))
    except (OSError, URLError, ValueError) as error:
        print(f"FAIL could not read OpenAPI: {error}", file=sys.stderr)
        return 1
    if expected != actual:
        left = json.dumps(expected, indent=2, sort_keys=True).splitlines()
        right = json.dumps(actual, indent=2, sort_keys=True).splitlines()
        for line in list(difflib.unified_diff(left, right, fromfile="committed", tofile="running"))[:80]:
            print(line, file=sys.stderr)
        print("FAIL OpenAPI contract differs from the running API", file=sys.stderr)
        return 1
    operations = {
        (method.upper(), path): operation
        for path, methods in actual.get("paths", {}).items()
        for method, operation in methods.items()
        if method.upper() in {"GET", "POST", "PUT", "PATCH", "DELETE"}
    }
    documented = {}
    for method, path, description in re.findall(
        r"^\| `(GET|POST|PUT|PATCH|DELETE)` \| `([^\`]+)` \| [^\n]*? \| ([^\n]+) \|$",
        args.examples.read_text(), re.MULTILINE):
        documented[(method, path)] = description
    if set(documented) != set(operations):
        print(f"FAIL examples endpoint map differs: missing={set(operations) - set(documented)}, "
              f"extra={set(documented) - set(operations)}", file=sys.stderr)
        return 1
    public = {("GET", "/health"), ("POST", "/api/v1/auth/register"),
              ("POST", "/api/v1/auth/login")}
    for key, operation in operations.items():
        status = re.search(r"`(\d{3})`", documented[key])
        if not status or status.group(1) not in operation.get("responses", {}):
            print(f"FAIL example status does not match OpenAPI: {key}", file=sys.stderr)
            return 1
        if key not in public and not operation.get("security"):
            print(f"FAIL missing bearer security in OpenAPI: {key}", file=sys.stderr)
            return 1
    print(f"PASS OpenAPI contract: {len(actual.get('paths', {}))} paths and "
          f"{len(operations)} documented operations match")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
