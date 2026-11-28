#!/usr/bin/env python3
"""Small, write-enabled API smoke test for a disposable Expense Tracker database."""

import argparse
import json
import sys
import time
import uuid
from datetime import date
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


def request(base, method, path, body=None, token=None):
    headers = {"Accept": "application/json"}
    if body is not None:
        headers["Content-Type"] = "application/json"
    if token:
        headers["Authorization"] = f"Bearer {token}"
    payload = None if body is None else json.dumps(body).encode()
    req = Request(base.rstrip("/") + path, data=payload, headers=headers, method=method)
    try:
        with urlopen(req, timeout=15) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None
    except HTTPError as error:
        raw = error.read()
        return error.code, json.loads(raw) if raw else None


def expect(condition, message):
    if not condition:
        raise AssertionError(message)
    print(f"PASS {message}")


def run(base, check_alerts=False):
    today = date.today()
    month = today.replace(day=1).isoformat()
    suffix = uuid.uuid4().hex
    status, auth = request(base, "POST", "/api/v1/auth/register", {
        "name": "Smoke Test", "email": f"smoke-{suffix}@example.test",
        "password": "example-password-123",
    })
    expect(status == 201 and bool(auth.get("token")), "register returns a token")
    token = auth["token"]
    status, categories = request(base, "GET", "/api/v1/categories", token=token)
    expect(status == 200 and len(categories) >= 1, "default categories are available")
    category_id = categories[0]["id"]
    expense = {"categoryId": category_id, "amount": 42.5,
               "description": "Smoke test expense", "expenseDate": today.isoformat()}
    status, created = request(base, "POST", "/api/v1/expenses", expense, token)
    expect(status == 201 and created["amount"] == 42.5, "expense is saved")
    status, page = request(base, "GET", "/api/v1/expenses?page=0&size=1&q=Smoke", token=token)
    expect(status == 200 and page["totalItems"] == 1
           and page["items"][0]["id"] == created["id"], "expense search and pagination work")
    status, _ = request(base, "POST", "/api/v1/expenses",
                        {**expense, "amount": -1}, token)
    expect(status == 400, "invalid expense is rejected")
    budget = {"categoryId": None, "month": month, "amount": 50}
    status, created_budget = request(base, "POST", "/api/v1/budgets", budget, token)
    expect(status == 201 and created_budget["spent"] == 42.5, "budget uses saved expenses")
    status, _ = request(base, "POST", "/api/v1/budgets", budget, token)
    expect(status == 409, "duplicate budget is rejected")
    status, dashboard = request(base, "GET", f"/api/v1/dashboard?month={month}", token=token)
    expect(status == 200 and dashboard["total"] == 42.5
           and len(dashboard["trend"]) == 6
           and len(dashboard["budgets"]) == 1, "dashboard totals and trend work")
    status, unread = request(base, "GET", "/api/v1/notifications/unread-count", token=token)
    expect(status == 200 and isinstance(unread["count"], int), "unread alert count works")
    if check_alerts:
        deadline = time.monotonic() + 35
        while time.monotonic() < deadline:
            status, alerts = request(base, "GET", "/api/v1/notifications", token=token)
            if status == 200 and any(item["threshold"] == 80 for item in alerts["items"]):
                break
            time.sleep(1)
        else:
            raise AssertionError("80% budget alert did not arrive within 35 seconds")
        expect(True, "Kafka delivered the 80% budget alert")
    status, other = request(base, "POST", "/api/v1/auth/register", {
        "name": "Other User", "email": f"other-{suffix}@example.test",
        "password": "example-password-123",
    })
    expect(status == 201, "second account is created")
    status, other_page = request(base, "GET", "/api/v1/expenses", token=other["token"])
    expect(status == 200 and other_page["totalItems"] == 0, "expenses remain private to their owner")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:14200")
    parser.add_argument("--allow-write", action="store_true",
                        help="Required: creates two isolated test users and data")
    parser.add_argument("--check-alerts", action="store_true",
                        help="Wait for the Kafka 80%% budget alert")
    args = parser.parse_args()
    if not args.allow_write:
        parser.error("--allow-write is required; run against a disposable database")
    try:
        run(args.base_url, args.check_alerts)
    except (AssertionError, AttributeError, KeyError, TypeError, URLError, ValueError) as error:
        print(f"FAIL {error}", file=sys.stderr)
        return 1
    print("API smoke checks passed")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
