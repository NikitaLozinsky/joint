#!/usr/bin/env python3
"""Check a Git snapshot before publishing it. Report paths/categories, never private values."""
import argparse
import ipaddress
import json
import re
import subprocess
from pathlib import Path

IPV4 = re.compile(r"(?<![\w.])(?:\d{1,3}\.){3}\d{1,3}(?![\w.])")
HOME = re.compile(r"/home/[\w.-]+|[A-Za-z]:[\\/]+Users[\\/]+(?!USER\b)[\w.-]+", re.I)
MAC = re.compile(r"\b(?:[0-9a-f]{2}:){5}[0-9a-f]{2}\b", re.I)
KEY = re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |ENCRYPTED )?PRIVATE KEY-----")
DOCUMENTATION = [ipaddress.ip_network(x) for x in ("192.0.2.0/24", "198.51.100.0/24", "203.0.113.0/24")]
LAB = [ipaddress.ip_network(x) for x in ("10.77.0.0/24", "10.78.0.0/24")]
PRIVATE_SUFFIXES = {".key", ".p12", ".pfx", ".jks", ".keystore", ".db", ".pcap", ".pcapng", ".etl", ".pyc", ".db-wal", ".db-shm", ".sqlite", ".sqlite3"}

def issues(path, data, mode="dev", private_values=()):
    result = []
    if path.startswith(".idea/") or path == "AGENT_SYNC.md": result.append("machine/session file")
    if Path(path).suffix.lower() in PRIVATE_SUFFIXES or Path(path).name in {"accounts.json", "session.json", "server-id", "tls.properties", "joint.pass", ".env"} or Path(path).name.startswith(".env."):
        result.append("private runtime material")
    if mode == "master" and (path.startswith(("docs/", "tasks/", "graphify-out/", "scripts/")) or "/src/test" in path or path in {"AGENTS.md", "qodana.yaml"} or path.startswith(("STAGE", "CARD", "REVIEW", "План_"))):
        result.append("development-only file in master")
    if b"\0" in data[:4096]: return result
    try: text = data.decode("utf-8")
    except UnicodeDecodeError: return result
    # JSON escaping must not hide a Windows home directory from the check.
    if path.endswith(".json"):
        try: text += "\n" + json.dumps(json.loads(text), ensure_ascii=False).replace("\\\\", "\\")
        except ValueError: pass
    if HOME.search(text): result.append("personal home directory")
    if MAC.search(text): result.append("hardware address")
    if KEY.search(text): result.append("private key")
    if any(value and value in text for value in private_values): result.append("operator-supplied private value")
    fixture = "/src/test/" in path or "/src/testFixtures/" in path
    for match in IPV4.finditer(text):
        value = match.group()
        try: ip = ipaddress.ip_address(value)
        except ValueError: continue
        if fixture or ip.is_loopback or ip.is_multicast or value in {"0.0.0.0", "255.255.255.255", "10.0.2.2"}: continue
        if any(ip in network for network in DOCUMENTATION + LAB): continue
        # Standard protocol range definitions are not a machine's assigned address.
        if value in {"10.0.0.0", "172.16.0.0", "192.168.0.0", "100.64.0.0"}: continue
        if ip.is_private or ip in ipaddress.ip_network("100.64.0.0/10"):
            result.append("non-documentation host address"); break
    return sorted(set(result))

def check(ref, mode, private_values):
    findings = {}
    entries = subprocess.check_output(["git", "ls-tree", "-r", "-z", ref]).split(b"\0")
    for entry in filter(None, entries):
        header, raw_path = entry.split(b"\t", 1); oid = header.split()[2].decode(); path = raw_path.decode()
        data = subprocess.check_output(["git", "cat-file", "blob", oid])
        found = issues(path, data, mode, private_values)
        if found: findings[path] = found
    return findings

def self_test():
    private_ip = ".".join(map(str, (172, 20, 42, 9)))
    assert issues("docs/example.md", private_ip.encode())
    assert not issues("docs/example.md", b"https://192.0.2.10:27346")
    assert not issues("scripts/lan-sim.sh", b"10.77.0.1/24")
    assert not issues("module/src/test/java/Fixture.java", private_ip.encode())
    assert issues("module/src/test/java/Fixture.java", private_ip.encode(), private_values=[private_ip])
    home = "C:" + chr(92) + "Users" + chr(92) + "sample"
    assert "personal home directory" in issues("graphify-out/graph.json", json.dumps({"label":home}).encode())
    assert issues("docs/test.md", b"test", "master")
    assert issues("tasks/10/10.1.md", b"test", "master")
    assert issues("server.p12", b"\0binary")
    assert issues("data/tls/joint.pass", b"secret")
    assert issues(".env.production", b"TOKEN=example")
    assert issues("joint.db-wal", b"\0binary")
    assert issues("secret.pem", ("-----BEGIN " + "ENCRYPTED PRIVATE KEY-----").encode())
    assert not issues("server/src/main/java/Server.java", b"class Server {}", "master")
    print("publication guard self-test PASS")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--ref", default="HEAD")
    parser.add_argument("--mode", choices=("dev", "master"), default="dev")
    parser.add_argument("--private-values-file", type=Path, help="Local JSON array, kept outside Git")
    parser.add_argument("--self-test", action="store_true")
    args = parser.parse_args()
    if args.self_test: self_test()
    else:
        values = json.loads(args.private_values_file.read_text()) if args.private_values_file else []
        findings = check(args.ref, args.mode, values)
        for path, categories in findings.items(): print(path + ": " + ", ".join(categories))
        print("publication check " + ("FAIL" if findings else "PASS"))
        raise SystemExit(bool(findings))
