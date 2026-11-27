#!/usr/bin/env python3
"""Seed sample school data into the local Docker development stack."""

import json
import os
import sys
from datetime import date, timedelta
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen


ROOT = Path(__file__).resolve().parents[2]
API_BASE = os.environ.get("API_BASE_URL", "http://localhost:8080").rstrip("/")
SCHOOLS = (
    {
        "schoolName": "Riverdale Academy",
        "schoolCode": "DEMO101",
        "city": "Bengaluru",
        "adminName": "Ananya Rao",
        "adminEmail": "admin.riverdale@example.test",
        "teachers": (
            ("Mira Iyer", "mira.iyer@example.test", "Mathematics", "Grade 8"),
            ("Arjun Nair", "arjun.nair@example.test", "Science", "Grade 9"),
        ),
        "students": (
            ("Aarav Sharma", "Grade 8", "A", "Neha Sharma", "9876501001"),
            ("Diya Patel", "Grade 8", "B", "Rakesh Patel", "9876501002"),
            ("Kabir Rao", "Grade 9", "A", "Meera Rao", "9876501003"),
        ),
    },
    {
        "schoolName": "Hillcrest Public School",
        "schoolCode": "DEMO102",
        "city": "Mysuru",
        "adminName": "Vikram Shah",
        "adminEmail": "admin.hillcrest@example.test",
        "teachers": (
            ("Sana Kapoor", "sana.kapoor@example.test", "English", "Grade 6"),
            ("Rohan Das", "rohan.das@example.test", "Social Studies", "Grade 7"),
        ),
        "students": (
            ("Ishita Shah", "Grade 6", "A", "Kunal Shah", "9876502001"),
            ("Vihaan Joshi", "Grade 6", "B", "Priya Joshi", "9876502002"),
            ("Anaya Menon", "Grade 7", "A", "Sanjay Menon", "9876502003"),
        ),
    },
)


def load_dotenv(path):
    values = {}
    if not path.is_file():
        return values
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#") or "=" not in stripped:
            continue
        key, value = stripped.split("=", 1)
        value = value.strip()
        if len(value) >= 2 and value[0] == value[-1] and value[0] in ("'", '"'):
            value = value[1:-1]
        values[key.strip()] = value
    return values


def api_request(path, method="GET", token=None, body=None):
    headers = {"Accept": "application/json"}
    data = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        data = json.dumps(body).encode("utf-8")
    if token:
        headers["Authorization"] = f"Bearer {token}"

    request = Request(f"{API_BASE}{path}", data=data, headers=headers, method=method)
    try:
        with urlopen(request, timeout=15) as response:
            content = response.read()
            return json.loads(content) if content else None
    except HTTPError as error:
        print(f"API request failed: {method} {path} returned HTTP {error.code}.", file=sys.stderr)
        raise SystemExit(1) from error
    except URLError as error:
        print(f"Cannot reach the API at {API_BASE}: {error.reason}", file=sys.stderr)
        raise SystemExit(1) from error


def login(username, password):
    response = api_request(
        "/api/v1/auth/login",
        method="POST",
        body={"identifier": username, "password": password},
    )
    return response["accessToken"]


def seed_school(seed, password):
    created = api_request(
        "/api/v1/super-admin/schools",
        method="POST",
        body={
            "schoolName": seed["schoolName"],
            "schoolCode": seed["schoolCode"],
            "city": seed["city"],
            "adminName": seed["adminName"],
            "adminEmail": seed["adminEmail"],
            "adminPassword": password,
        },
        token=SUPER_ADMIN_TOKEN,
    )
    admin_token = login(seed["adminEmail"], password)

    for name, email, subject, class_name in seed["teachers"]:
        api_request(
            "/api/v1/admin/members",
            method="POST",
            token=admin_token,
            body={
                "name": name,
                "email": email,
                "password": password,
                "role": "TEACHER",
                "phone": "9876503000",
                "subject": subject,
                "className": class_name,
            },
        )

    for name, class_name, section, parent_name, parent_phone in seed["students"]:
        api_request(
            "/api/v1/admin/members",
            method="POST",
            token=admin_token,
            body={
                "name": name,
                "email": f"{name.lower().replace(' ', '.')}@students.example.test",
                "password": password,
                "role": "STUDENT",
                "className": class_name,
                "section": section,
                "parentName": parent_name,
                "parentPhone": parent_phone,
            },
        )

    students = api_request("/api/students", token=admin_token)
    students_by_name = {student["name"]: student for student in students}
    today = date.today()
    for index, (name, *_rest) in enumerate(seed["students"]):
        student = students_by_name.get(name)
        if student is None:
            raise RuntimeError(f"Created demo student was not returned by the API: {name}")
        for fee_type, amount, status in (
            ("Term fee", 48000, ("PAID", "PENDING", "OVERDUE")[index]),
            ("Transport", 8500, "PENDING"),
        ):
            api_request(
                "/api/fees",
                method="POST",
                token=admin_token,
                body={
                    "studentId": student["id"],
                    "feeType": fee_type,
                    "amount": amount,
                    "dueDate": (today - timedelta(days=12)
                                if status == "OVERDUE"
                                else today + timedelta(days=21)).isoformat(),
                    "paymentStatus": status,
                    "paymentDate": (today - timedelta(days=5)).isoformat()
                    if status == "PAID" else None,
                },
            )

    return created


environment = load_dotenv(ROOT / ".env")
super_admin_username = os.environ.get("APP_BOOTSTRAP_SUPER_ADMIN_USERNAME") or environment.get(
    "APP_BOOTSTRAP_SUPER_ADMIN_USERNAME", ""
)
super_admin_password = os.environ.get("APP_BOOTSTRAP_SUPER_ADMIN_PASSWORD") or environment.get(
    "APP_BOOTSTRAP_SUPER_ADMIN_PASSWORD", ""
)
if not super_admin_username or not super_admin_password:
    print("Set the bootstrap super-admin username and password in .env first.", file=sys.stderr)
    raise SystemExit(1)
if len(super_admin_password) < 12:
    print("The configured bootstrap password must be at least 12 characters.", file=sys.stderr)
    raise SystemExit(1)

try:
    SUPER_ADMIN_TOKEN = login(super_admin_username, super_admin_password)
    existing_schools = api_request("/api/v1/super-admin/schools", token=SUPER_ADMIN_TOKEN)
    existing_codes = {school["schoolCode"].upper() for school in existing_schools}

    added_schools = 0
    for school_seed in SCHOOLS:
        if school_seed["schoolCode"] in existing_codes:
            print(f"Skipped {school_seed['schoolName']}; demo code already exists.")
            continue
        seed_school(school_seed, super_admin_password)
        added_schools += 1
        print(f"Added {school_seed['schoolName']}: 1 admin, 2 teachers, 3 students, 6 fee records.")

    if added_schools == 0:
        print("Demo schools already exist; no records were changed.")
except RuntimeError as error:
    print(error, file=sys.stderr)
    raise SystemExit(1) from error
