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
DEMO_ADMIN_EMAIL = "admin.riverdale@example.test"
DEMO_ADMIN_PASSWORD = "SkoolversaDemo2026!"
DEMO_DEPARTMENTS = (
    ("Mathematics", "Mira Iyer", "mira.iyer@example.test"),
    ("Science", "Arjun Nair", "arjun.nair@example.test"),
    ("English", "Asha Menon", "asha.menon@riverdale-demo.example.test"),
    ("Social Studies", "Kiran Rao", "kiran.rao@riverdale-demo.example.test"),
    ("Computer Science", "Nisha Patel", "nisha.patel@riverdale-demo.example.test"),
    ("Hindi", "Dev Shah", "dev.shah@riverdale-demo.example.test"),
    ("Sanskrit", "Leela Joshi", "leela.joshi@riverdale-demo.example.test"),
    ("Art and Design", "Rohan Das", "rohan.das@riverdale-demo.example.test"),
    ("Music", "Sana Kapoor", "sana.kapoor@riverdale-demo.example.test"),
    ("Physical Education", "Vikram Nair", "vikram.nair@riverdale-demo.example.test"),
    ("Commerce", "Meera Iyer", "meera.iyer@riverdale-demo.example.test"),
    ("Economics", "Kabir Verma", "kabir.verma@riverdale-demo.example.test"),
    ("Environmental Studies", "Tara Singh", "tara.singh@riverdale-demo.example.test"),
    ("Library", "Ishaan Gupta", "ishaan.gupta@riverdale-demo.example.test"),
    ("Student Support", "Anika Reddy", "anika.reddy@riverdale-demo.example.test"),
)
SCHOOLS = (
    {
        "schoolName": "Riverdale Academy",
        "schoolCode": "DEMO101",
        "subdomain": "demo101",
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
        "subdomain": "demo102",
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


def ensure_demo_school(schools):
    school = next((item for item in schools if item["schoolCode"].upper() == "DEMO101"), None)
    if school is None:
        seed_school(SCHOOLS[0], DEMO_ADMIN_PASSWORD)
        schools = api_request("/api/v1/super-admin/schools", token=SUPER_ADMIN_TOKEN)
        school = next(item for item in schools if item["schoolCode"].upper() == "DEMO101")
    else:
        api_request(
            f"/api/v1/super-admin/schools/{school['schoolId']}/admin-password",
            method="PUT",
            token=SUPER_ADMIN_TOKEN,
            body={"password": DEMO_ADMIN_PASSWORD},
        )

    admin_token = api_request(
        "/api/v1/auth/login",
        method="POST",
        body={
            "identifier": DEMO_ADMIN_EMAIL,
            "password": DEMO_ADMIN_PASSWORD,
            "tenantSlug": "demo101",
        },
    )["accessToken"]

    ensure_departments(admin_token, [department for department, *_ in DEMO_DEPARTMENTS])
    students = api_request("/api/students", token=admin_token)
    first_names = ("Aanya", "Aarav", "Aditi", "Advait", "Anaya", "Arjun", "Diya", "Ishaan", "Kabir", "Meera")
    surnames = ("Sharma", "Patel", "Rao", "Iyer", "Nair", "Das", "Joshi", "Reddy", "Kapoor", "Menon")
    for index in range(1, 101):
        if len(students) >= 100:
            break
        email = f"student{index:03d}@riverdale-demo.example.test"
        if any(student.get("email", "").lower() == email for student in students):
            continue
        name = f"{first_names[(index - 1) % len(first_names)]} {surnames[(index - 1) // len(first_names)]}"
        api_request(
            "/api/v1/admin/members",
            method="POST",
            token=admin_token,
            body={
                "name": name,
                "email": email,
                "password": DEMO_ADMIN_PASSWORD,
                "role": "STUDENT",
                "className": f"Grade {((index - 1) % 10) + 1}",
                "section": "ABCDE"[(index - 1) % 5],
                "parentName": f"Parent of {name}",
                "parentPhone": str(9000000000 + index),
            },
        )
        students.append({"email": email})

    teachers = api_request("/api/teachers", token=admin_token)
    for index, (department, name, email) in enumerate(DEMO_DEPARTMENTS):
        if index < len(teachers):
            teacher = teachers[index]
            if teacher.get("department") != department:
                api_request(
                    f"/api/teachers/{teacher['id']}",
                    method="PUT",
                    token=admin_token,
                    body={
                        "employeeId": teacher["employeeId"],
                        "name": teacher["name"],
                        "email": teacher.get("email"),
                        "phone": teacher.get("phone"),
                        "subject": teacher.get("subject") or department,
                        "department": department,
                        "className": teacher.get("className"),
                        "status": teacher.get("status", "ACTIVE"),
                    },
                )
            continue
        api_request(
            "/api/v1/admin/members",
            method="POST",
            token=admin_token,
            body={
                "name": name,
                "email": email,
                "password": DEMO_ADMIN_PASSWORD,
                "role": "TEACHER",
                "phone": str(9100000000 + index),
                "subject": department,
                "department": department,
                "className": f"Grade {(index % 10) + 1}",
            },
        )
        teachers.append({"department": department, "subject": department})

    all_students = api_request("/api/students", token=admin_token)
    existing_fees = api_request("/api/fees", token=admin_token)
    students_with_fees = {fee.get("studentId") for fee in existing_fees}
    today = date.today()
    for index, student in enumerate(all_students):
        student_id = student.get("id")
        if student_id is None or student_id in students_with_fees:
            continue
        status = ("PAID", "PENDING", "OVERDUE")[index % 3]
        api_request(
            "/api/fees",
            method="POST",
            token=admin_token,
            body={
                "studentId": student_id,
                "feeType": "Annual tuition",
                "amount": 48000,
                "dueDate": (today - timedelta(days=12)
                            if status == "OVERDUE"
                            else today + timedelta(days=21)).isoformat(),
                "paymentStatus": status,
                "paymentDate": (today - timedelta(days=5)).isoformat()
                if status == "PAID" else None,
            },
        )

    print(
        f"Riverdale Academy demo ready: {len(all_students)} students, "
        f"{len(teachers)} teachers, {min(len(teachers), len(DEMO_DEPARTMENTS))} departments."
    )
    return school


def seed_school(seed, password):
    created = api_request(
        "/api/v1/super-admin/schools",
        method="POST",
        body={
            "schoolName": seed["schoolName"],
            "schoolCode": seed["schoolCode"],
            "subdomain": seed["subdomain"],
            "city": seed["city"],
            "adminName": seed["adminName"],
            "adminEmail": seed["adminEmail"],
            "adminPassword": password,
        },
        token=SUPER_ADMIN_TOKEN,
    )
    admin_token = login(seed["adminEmail"], password)
    ensure_departments(admin_token, [teacher[2] for teacher in seed["teachers"]])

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
                "department": subject,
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


def ensure_departments(token, names):
    existing = api_request("/api/v1/admin/departments", token=token)
    existing_names = {department["name"].strip().casefold() for department in existing}
    for name in names:
        if name.strip().casefold() in existing_names:
            continue
        api_request(
            "/api/v1/admin/departments",
            method="POST",
            token=token,
            body={"name": name, "description": ""},
        )
        existing_names.add(name.strip().casefold())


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
    ensure_demo_school(existing_schools)
    existing_codes = {school["schoolCode"].upper() for school in existing_schools}
    hillcrest = next((item for item in SCHOOLS if item["schoolCode"] == "DEMO102"), None)
    if hillcrest and "DEMO102" not in existing_codes:
        seed_school(hillcrest, super_admin_password)
        print("Added Hillcrest Public School: 1 admin, 2 teachers, 3 students, 6 fee records.")
    else:
        print("Hillcrest Public School already exists; no records were changed.")
except RuntimeError as error:
    print(error, file=sys.stderr)
    raise SystemExit(1) from error
