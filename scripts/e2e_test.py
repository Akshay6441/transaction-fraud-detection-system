"""End-to-end test against the running Docker Compose stack (standard library only)."""
import base64
import json
import os
import re
import subprocess
import time
import urllib.error
import urllib.request

API = "http://localhost:8080"
WEB = "http://localhost:5000"
ADMIN = ("admin", os.environ["APP_ADMIN_PASSWORD"])
ANALYST = ("analyst", os.environ["APP_ANALYST_PASSWORD"])


def call(method, url, user=None, body=None, headers=None):
    headers = dict(headers or {})
    if user:
        headers["Authorization"] = "Basic " + base64.b64encode(":".join(user).encode()).decode()
    data = None
    if body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    request = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(request, timeout=10) as response:
            return response.status, response.read().decode()
    except urllib.error.HTTPError as error:
        return error.code, error.read().decode()


def wait_for(description, check, seconds=180):
    deadline = time.time() + seconds
    while time.time() < deadline:
        try:
            result = check()
            if result:
                return result
        except OSError:
            pass
        time.sleep(2)
    raise AssertionError("Timed out waiting for " + description)


def create(amount, merchant, features=None):
    body = {"cardHolderName": "Akshay", "merchantName": merchant, "amount": amount, "currency": "INR"}
    if features:
        body["features"] = features
    status, text = call("POST", API + "/api/v1/transactions", ADMIN, body)
    assert status == 201, (status, text)
    url = API + "/api/v1/transactions/" + json.loads(text)["id"]

    def scored():
        current = json.loads(call("GET", url, ANALYST)[1])
        return current if current["status"] != "PENDING" else None

    return wait_for("fraud check of " + merchant, scored, 90)


def fraud_sample():
    source = open("fraud_dashboard/lib/models/case_transaction.dart").read()
    block = source.split("caseId: 'CF-1002'")[1]
    time_value = float(re.search(r"time: ([\d.]+)", block).group(1))
    values = re.findall(r"-?\d+\.\d+", block.split("_v([")[1].split("])")[0])
    assert len(values) == 28
    return {"Time": time_value, **{f"V{i}": float(v) for i, v in enumerate(values, 1)}}


def compose(*args, stdin=None):
    return subprocess.run(["docker", "compose", "exec", "-T", "kafka", *args], input=stdin,
                          capture_output=True, text=True, timeout=90, check=True).stdout


wait_for("API health", lambda: call("GET", API + "/actuator/health")[0] == 200)
wait_for("web app", lambda: call("GET", WEB)[0] == 200)

assert call("GET", API + "/api/v1/transactions")[0] == 401
assert call("POST", API + "/api/v1/transactions", ANALYST, {})[0] == 403
assert call("GET", API + "/v3/api-docs")[0] == 200
assert call("OPTIONS", API + "/api/v1/transactions", headers={
    "Origin": WEB, "Access-Control-Request-Method": "PATCH",
    "Access-Control-Request-Headers": "authorization,content-type"})[0] == 200

small = create(2500, "Small Store")
assert small["status"] == "APPROVED", small

large = create(75000, "Large Store")
assert large["status"] == "FLAGGED_FOR_REVIEW" and large["decisionSource"] == "RULE", large

risky = create(1, "Model Case", fraud_sample())
assert risky["status"] == "FLAGGED_FOR_REVIEW", risky
assert risky["decisionSource"] == "ML_AND_RULE" and risky["riskScore"] >= 0.5, risky

review = API + f"/api/v1/transactions/{large['id']}/review"
status, text = call("PATCH", review, ANALYST, {"decision": "APPROVED", "note": "Verified"})
assert status == 200 and json.loads(text)["reviewedBy"] == "analyst", (status, text)
assert call("PATCH", review, ANALYST, {"decision": "REJECTED"})[0] == 409

status, text = call("GET", API + "/api/v1/transactions/search?q=model&status=FLAGGED_FOR_REVIEW", ANALYST)
assert status == 200 and json.loads(text)["totalElements"] == 1, text
status, text = call("GET", API + "/api/v1/transactions/stats", ANALYST)
assert status == 200 and json.loads(text)["total"] >= 3, text

# An unreadable message must land in the dead-letter topic without blocking later ones.
compose("kafka-console-producer", "--bootstrap-server", "localhost:9092",
        "--topic", "transaction-events", stdin="not-json\n")
dead = compose("kafka-console-consumer", "--bootstrap-server", "localhost:9092",
               "--topic", "transaction-events.DLT", "--from-beginning",
               "--max-messages", "1", "--timeout-ms", "60000")
assert "not-json" in dead, dead
assert create(100, "After Bad Message")["status"] == "APPROVED"

print("End-to-end test passed")
