"""End-to-end test against the running Docker Compose stack (standard library only)."""
import base64
import html
import http.client
import json
import os
import re
import secrets
import subprocess
import time
import urllib.error
import urllib.parse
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


def create(amount, customer, **extra):
    body = {"cardHolderName": customer, "merchantName": customer + " Store", "amount": amount,
            "currency": "INR", **extra}
    status, text = call("POST", API + "/api/v1/transactions", ADMIN, body)
    assert status == 201, (status, text)
    url = API + "/api/v1/transactions/" + json.loads(text)["id"]

    def scored():
        current = json.loads(call("GET", url, ANALYST)[1])
        return current if current["status"] != "PENDING" else None

    return wait_for("fraud check for " + customer, scored, 90)


def rules_hit(transaction):
    return [rule["name"] for rule in json.loads(transaction["decisionDetails"])["rules"]]


def compose(*args, stdin=None):
    return subprocess.run(["docker", "compose", "exec", "-T", "kafka", *args], input=stdin,
                          capture_output=True, text=True, timeout=90, check=True).stdout


def sso_sign_in(username, password):
    """Walks through the sign-in like a browser. Returns the final dashboard address and verifier."""
    verifier = secrets.token_urlsafe(32)
    cookies = {}  # per server; the standard cookie jar would hold back Secure cookies on http
    url, form = API + "/sso/start?verifier=" + verifier, None
    for _ in range(12):
        if url.startswith(WEB):
            return url, verifier
        parts = urllib.parse.urlsplit(url)
        jar = cookies.setdefault(parts.netloc, {})
        headers = {"Cookie": "; ".join(f"{k}={v}" for k, v in jar.items())}
        if form:
            headers["Content-Type"] = "application/x-www-form-urlencoded"
        connection = http.client.HTTPConnection(parts.netloc, timeout=30)
        connection.request("POST" if form else "GET", parts.path + ("?" + parts.query if parts.query else ""),
                           form, headers)
        response = connection.getresponse()
        text = response.read().decode()
        for name, value in response.getheaders():
            if name.lower() == "set-cookie":
                key, _, rest = value.partition("=")
                jar[key] = rest.split(";")[0]
        connection.close()
        form = None
        if response.status in (302, 303):
            url = urllib.parse.urljoin(url, response.getheader("Location"))
        else:
            action = re.search(r'action="([^"]+)"', text)
            assert response.status == 200 and action, (url, response.status, text[:500])
            url = html.unescape(action.group(1))
            form = urllib.parse.urlencode({"username": username, "password": password})
    raise AssertionError("Too many redirects, last address " + url)


wait_for("API health", lambda: call("GET", API + "/actuator/health")[0] == 200)
wait_for("web app", lambda: call("GET", WEB)[0] == 200)

assert call("GET", API + "/api/v1/transactions")[0] == 401
assert call("POST", API + "/api/v1/transactions", ANALYST, {})[0] == 403
assert call("GET", API + "/v3/api-docs")[0] == 200
assert call("OPTIONS", API + "/api/v1/rules/HIGH_AMOUNT", headers={
    "Origin": WEB, "Access-Control-Request-Method": "PUT",
    "Access-Control-Request-Headers": "authorization,content-type"})[0] == 200
status, text = call("GET", API + "/api/v1/rules", ANALYST)
assert status == 200 and len(json.loads(text)) == 10, text

small = create(800, "Normal", merchantCategory="GROCERY", deviceId="phone-1")
assert small["status"] == "APPROVED" and small["decisionSource"] == "MODEL_AND_RULES", small

large = create(75000, "Large")
assert large["status"] == "FLAGGED_FOR_REVIEW" and "High amount" in rules_hit(large), large

# History: three approved payments, then a fourth quick one triggers the velocity rule.
for _ in range(2):
    create(800, "Normal", merchantCategory="GROCERY", deviceId="phone-1")
risky = create(30000, "Normal", merchantCategory="CRYPTO", deviceId="laptop-9", country="US")
assert {"Rapid payments", "Unusual amount", "New device", "Foreign payment",
        "Model risk score"} <= set(rules_hit(risky)), risky
assert risky["riskScore"] >= 0.5 and json.loads(risky["decisionDetails"])["factors"], risky

# A rule change applies to the next payment.
body = {"enabled": True, "threshold": 500}
assert call("PUT", API + "/api/v1/rules/HIGH_AMOUNT", ANALYST, body)[0] == 403
assert call("PUT", API + "/api/v1/rules/HIGH_AMOUNT", ADMIN, body)[0] == 200
assert create(900, "Changed")["status"] == "FLAGGED_FOR_REVIEW"
assert call("PUT", API + "/api/v1/rules/HIGH_AMOUNT", ADMIN, {"enabled": True, "threshold": 50000})[0] == 200

review = API + f"/api/v1/transactions/{large['id']}/review"
status, text = call("PATCH", review, ANALYST, {"decision": "APPROVED", "note": "Verified"})
assert status == 200 and json.loads(text)["reviewedBy"] == "analyst", (status, text)
assert call("PATCH", review, ANALYST, {"decision": "REJECTED"})[0] == 409

status, text = call("GET", API + "/api/v1/transactions/search?q=large", ANALYST)
assert status == 200 and json.loads(text)["totalElements"] == 1, text
assert call("GET", API + "/api/v1/transactions/stats", ANALYST)[0] == 200

# An unreadable message must land in the dead-letter topic without blocking later ones.
compose("kafka-console-producer", "--bootstrap-server", "localhost:9092",
        "--topic", "transaction-events", stdin="not-json\n")
dead = compose("kafka-console-consumer", "--bootstrap-server", "localhost:9092",
               "--topic", "transaction-events.DLT", "--from-beginning",
               "--max-messages", "1", "--timeout-ms", "60000")
assert "not-json" in dead, dead
assert create(100, "After Bad Message")["status"] == "APPROVED"

# User accounts: create, sign in, change password, disable. Everything is audited.
users = API + "/api/v1/users"
assert call("GET", users, ANALYST)[0] == 403
new_user = {"username": "priya", "password": "first-password", "role": "ANALYST"}
status, text = call("POST", users, ADMIN, new_user)
assert status == 201 and "password" not in text.lower(), (status, text)
assert call("POST", users, ADMIN, new_user)[0] == 409
me = API + "/api/v1/auth/me"
assert call("GET", me, ("priya", "first-password"))[0] == 200
assert call("PUT", API + "/api/v1/auth/password", ("priya", "first-password"),
            {"currentPassword": "first-password", "newPassword": "second-password"})[0] == 204
assert call("GET", me, ("priya", "first-password"))[0] == 401
assert call("GET", me, ("priya", "second-password"))[0] == 200
assert call("PATCH", users + "/priya", ADMIN, {"enabled": False})[0] == 200
assert call("GET", me, ("priya", "second-password"))[0] == 401
assert call("PATCH", users + "/admin", ADMIN, {"enabled": False})[0] == 409
assert call("GET", API + "/api/v1/audit", ANALYST)[0] == 403
status, text = call("GET", API + "/api/v1/audit?size=100", ADMIN)
actions = {entry["action"] for entry in json.loads(text)["items"]}
assert {"USER_CREATED", "USER_UPDATED", "PASSWORD_CHANGED", "LOGIN_FAILED", "RULE_UPDATED",
        "PAYMENT_CREATED", "PAYMENT_APPROVED"} <= actions, actions

# Block and allow lists decide before the rules do.
lists = API + "/api/v1/lists"
assert call("OPTIONS", lists + "/1", headers={
    "Origin": WEB, "Access-Control-Request-Method": "DELETE",
    "Access-Control-Request-Headers": "authorization"})[0] == 200
block = {"listType": "BLOCK", "subjectType": "DEVICE", "value": "Stolen-Phone", "reason": "Reported"}
assert call("POST", lists, ANALYST, block)[0] == 403
status, text = call("POST", lists, ADMIN, block)
assert status == 201, (status, text)
blocked_id = json.loads(text)["id"]
blocked = create(50, "Blocked", deviceId="stolen-phone")
assert blocked["status"] == "REJECTED" and blocked["decisionSource"] == "BLOCK_LIST", blocked
assert call("POST", lists, ADMIN, {"listType": "ALLOW", "subjectType": "CUSTOMER", "value": "Trusted"})[0] == 201
assert create(90000, "Trusted")["decisionSource"] == "ALLOW_LIST"
assert call("DELETE", f"{lists}/{blocked_id}", ADMIN)[0] == 204
assert create(50, "Unblocked", deviceId="stolen-phone")["status"] == "APPROVED"

notes = API + f"/api/v1/transactions/{blocked['id']}/notes"
assert call("POST", notes, ANALYST, {"note": "Customer confirmed the phone was stolen"})[0] == 201
status, text = call("GET", notes, ADMIN)
assert status == 200 and json.loads(text)[0]["author"] == "analyst", (status, text)

# Rule replay is read-only.
preview = API + "/api/v1/rules/HIGH_AMOUNT/preview?threshold=10"
status, text = call("GET", preview, ANALYST)
result = json.loads(text)
assert status == 200 and result["proposedFlagged"] > result["currentFlagged"], (status, text)
status, text = call("GET", API + "/api/v1/rules", ANALYST)
high = next(rule for rule in json.loads(text) if rule["code"] == "HIGH_AMOUNT")
assert high["threshold"] == 50000, high

# Custom rules, alerts and instant decisions.
custom = API + "/api/v1/custom-rules"
rule = {"name": "Forbidden shop", "action": "REJECT",
        "conditions": [{"field": "MERCHANT", "operator": "CONTAINS", "value": "forbidden"}]}
assert call("POST", custom, ANALYST, rule)[0] == 403
status, text = call("POST", custom, ADMIN, rule)
assert status == 201, (status, text)
rejected = create(10, "Forbidden")
assert rejected["status"] == "REJECTED" and "Custom: Forbidden shop" in rules_hit(rejected), rejected
assert call("DELETE", custom + f"/{json.loads(text)['id']}", ADMIN)[0] == 204

alerts = API + "/api/v1/alerts"
found = json.loads(call("GET", alerts, ANALYST)[1])
assert found["open"] > 0 and any(a["transactionId"] == rejected["id"] for a in found["items"]), found
assert call("POST", alerts + f"/{found['items'][0]['id']}/acknowledge", ANALYST)[0] == 204
assert json.loads(call("GET", alerts, ANALYST)[1])["open"] == found["open"] - 1
assert call("POST", alerts + "/acknowledge-all", ANALYST)[0] == 204
assert json.loads(call("GET", alerts, ANALYST)[1])["open"] == 0

status, text = call("POST", API + "/api/v1/decisions", ADMIN, {
    "cardHolderName": "Instant", "merchantName": "Instant Store", "amount": 99000, "currency": "INR"})
assert status == 201 and json.loads(text)["status"] == "FLAGGED_FOR_REVIEW", (status, text)
time.sleep(5)  # The queued event arrives too and must not create a second alert.
assert json.loads(call("GET", alerts, ANALYST)[1])["open"] == 1
assert call("POST", "http://localhost:8081/internal/decisions", body={})[0] == 401

# Sanctions screening and contact checks.
listed = create(10, "Ivan Example Petrov")
assert listed["status"] == "FLAGGED_FOR_REVIEW" and "Sanctions screening" in rules_hit(listed), listed
contact = create(2000, "Temp", email="Quick@Mailinator.com", phone="+919999999999")
assert {"Disposable email", "Suspicious phone number"} <= set(rules_hit(contact)), contact
for name in ["Share One", "Share Two", "Share Three"]:
    create(10, name, ipAddress="203.0.113.7")
shared = create(10, "Share Four", ipAddress="203.0.113.7")
assert "Shared contact details" in rules_hit(shared), shared
assert call("POST", lists, ADMIN, {"listType": "BLOCK", "subjectType": "EMAIL", "value": "bad@example.com"})[0] == 201
assert create(10, "Bad Email", email="bad@example.com")["status"] == "REJECTED"
sanctions = API + "/api/v1/sanctions"
assert call("POST", sanctions, ANALYST, {"names": ["x"], "source": "test"})[0] == 403
status, text = call("POST", sanctions, ADMIN, {"names": ["Test Person", "test  person"], "source": "test"})
assert status == 201 and json.loads(text)["added"] == 1, (status, text)

# Case assignment and evidence.
case = API + f"/api/v1/transactions/{listed['id']}"
assert call("PUT", case + "/assignee", ANALYST, {"username": "nobody"})[0] == 400
status, text = call("PUT", case + "/assignee", ANALYST, {"username": "analyst"})
assert status == 200 and json.loads(text)["assignedTo"] == "analyst", (status, text)
mine = API + "/api/v1/transactions/search?mine=true"
assert json.loads(call("GET", mine, ANALYST)[1])["totalElements"] == 1
assert json.loads(call("GET", mine, ADMIN)[1])["totalElements"] == 0
content = base64.b64encode(b"%PDF-1.4 evidence").decode()
status, text = call("POST", case + "/evidence", ANALYST, {"fileName": "../proof.pdf", "contentBase64": content})
assert status == 201 and json.loads(text)["fileName"] == "proof.pdf", (status, text)
status, found = call("GET", case + f"/evidence/{json.loads(text)['id']}", ADMIN)
assert status == 200 and json.loads(found)["contentBase64"] == content, (status, found)
assert len(json.loads(call("GET", case + "/evidence", ADMIN)[1])) == 1
assert call("POST", case + "/evidence", ANALYST, {"fileName": "run.exe", "contentBase64": content})[0] == 400

# The model learns from analyst decisions.
for i in range(20):
    status, text = call("POST", API + "/api/v1/decisions", ADMIN, {
        "cardHolderName": f"Review {i}", "merchantName": "Review Shop", "amount": 60000 + i,
        "currency": "INR"})
    assert status == 201 and json.loads(text)["status"] == "FLAGGED_FOR_REVIEW", (status, text)
    status, text = call("PATCH", API + f"/api/v1/transactions/{json.loads(text)['id']}/review", ANALYST,
                        {"decision": "REJECTED" if i % 2 else "APPROVED"})
    assert status == 200, (status, text)
model = API + "/api/v1/model"
status, text = call("GET", model, ANALYST)
info = json.loads(text)
assert status == 200 and info["fraudExamples"] >= 10 and info["model"]["source"] == "built-in", text
assert call("POST", model + "/retrain", ANALYST)[0] == 403
request = urllib.request.Request(model + "/retrain", method="POST", headers={
    "Authorization": "Basic " + base64.b64encode(":".join(ADMIN).encode()).decode()})
with urllib.request.urlopen(request, timeout=150) as response:
    report = json.loads(response.read())
assert report["examples"] >= 20 and isinstance(report["accepted"], bool), report
print("Retraining:", report["message"])
assert call("POST", model + "/reset", ADMIN)[0] == 200

# Single sign-on through the demo identity server.
wait_for("sign-in server", lambda: call(
    "GET", "http://localhost:8180/realms/fraud-desk/.well-known/openid-configuration")[0] == 200, 240)
assert json.loads(call("GET", API + "/api/v1/auth/sso")[1]) == {"enabled": True}
for name, role in [("sso-admin", "ADMIN"), ("sso-analyst", "ANALYST")]:
    landed, verifier = sso_sign_in(name, os.environ["SSO_DEMO_PASSWORD"])
    ticket = urllib.parse.parse_qs(urllib.parse.urlsplit(landed).query).get("sso")
    assert ticket, landed
    exchange = {"ticket": ticket[0], "verifier": verifier}
    status, text = call("POST", API + "/api/v1/auth/sso/session", body=exchange)
    assert status == 200 and json.loads(text)["username"] == name, (status, text)
    bearer = {"Authorization": "Bearer " + json.loads(text)["token"]}
    assert call("POST", API + "/api/v1/auth/sso/session", body=exchange)[0] == 401
    status, text = call("GET", me, headers=bearer)
    assert status == 200 and json.loads(text)["roles"] == [role], (status, text)
    expected = 200 if role == "ADMIN" else 403
    assert call("GET", users, headers=bearer)[0] == expected
    assert call("DELETE", API + "/api/v1/auth/sso/session", headers=bearer)[0] == 204
    assert call("GET", me, headers=bearer)[0] == 401
assert call("PATCH", users + "/sso-analyst", ADMIN, {"password": "a-new-password"})[0] == 409

print("End-to-end test passed")
