#!/usr/bin/env python3
"""Check publishable paths/content without ever printing matched private values."""
import argparse
import json
import re
import struct
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RULES = {
    "absolute-host-path": re.compile(r"(?i)(?:\b[A-Z]:[\\/]|/(?:Users|home|Volumes)/)"),
    "private-key": re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----"),
    "github-token": re.compile(r"(?:gh[pousr]_[A-Za-z0-9_]{20,}|github_pat_[A-Za-z0-9_]{20,})"),
    "aws-access-key": re.compile(r"(?:AKIA|ASIA)[A-Z0-9]{16}"),
}
RISKY_DIRS = {".gradle", ".idea", ".vscode", "build", "run", "run-data", "logs", "crash-reports"}
RISKY_SUFFIXES = {".log", ".hprof", ".jks", ".keystore", ".p12", ".pfx", ".pem", ".key"}
def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT)
def inspect_text(raw, path, revision="worktree"):
    if b"\0" in raw:
        return []
    issues = []
    for number, line in enumerate(raw.decode("utf-8", errors="replace").splitlines(), 1):
        for name, pattern in RULES.items():
            if pattern.search(line):
                issues.append({"revision": revision, "file": path, "line": number, "rule": name})
    return issues
def png_metadata(raw, path):
    if not raw.startswith(b"\x89PNG\r\n\x1a\n"):
        return [{"file": path, "rule": "invalid-screenshot-png"}]
    offset = 8
    while offset + 12 <= len(raw):
        length = struct.unpack(">I", raw[offset:offset+4])[0]
        kind = raw[offset+4:offset+8]
        if kind in {b"tEXt", b"iTXt", b"zTXt", b"eXIf"}:
            return [{"file": path, "rule": "screenshot-metadata"}]
        offset += length + 12
        if kind == b"IEND":
            return []
    return [{"file": path, "rule": "truncated-screenshot-png"}]
def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--history", action="store_true")
    args = parser.parse_args()
    paths = sorted(set(git("ls-files", "--cached", "--others", "--exclude-standard", "-z").decode().split("\0")) - {""})
    issues = []
    for name in paths:
        path = Path(name)
        if any(part in RISKY_DIRS for part in path.parts) or path.suffix.lower() in RISKY_SUFFIXES or (path.name.startswith(".env") and path.name != ".env.example"):
            issues.append({"file": name, "rule": "private-runtime-file"})
        file = ROOT / path
        if not file.is_file():
            continue
        raw = file.read_bytes()
        issues += inspect_text(raw, name)
        if name.startswith("docs/images/tutorial/") and path.suffix == ".png":
            issues += png_metadata(raw, name)
    commits = 0
    if args.history:
        seen = set()
        for revision in git("rev-list", "--all").decode().splitlines():
            commits += 1
            metadata = git("show", "-s", "--format=%ae%x00%ce%x00%B", revision).split(b"\0", 2)
            for label, value in zip(("author", "committer"), metadata[:2]):
                if re.search(rb"(?i)@(?:desktop[-.]|laptop[-.]|localhost|.*\.local$)", value):
                    issues.append({"revision": revision[:12], "rule": "local-machine-email", "metadata": label})
            issues += inspect_text(metadata[2], "(commit-message)", revision[:12])
            for entry in git("ls-tree", "-rz", revision).split(b"\0"):
                if not entry:
                    continue
                meta, name = entry.split(b"\t", 1)
                blob = meta.split()[2].decode()
                if blob in seen:
                    continue
                seen.add(blob)
                issues += inspect_text(git("cat-file", "blob", blob), name.decode(), revision[:12])
    print(json.dumps({"publishableFiles": len(paths), "historyCommits": commits, "issues": issues}, indent=2))
    return bool(issues)
if __name__ == "__main__":
    raise SystemExit(main())
