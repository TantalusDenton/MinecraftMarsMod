# Repository privacy and publication checks

The source repository contains game code, public material references, generated
game assets, documentation and intentional tutorial screenshots.

## Cleanup

- Removed the template Gradle line that automatically printed JVM vendor,
  version and machine architecture.
- Ignore local launcher/runtime state, logs, crash and heap dumps, editor
  settings, environment files, local properties, private-key and keystore files.
- Keep development saves, screenshot-runner state, downloaded audit tools,
  reports and build output under ignored runtime/build directories.
- Tutorial screenshots contain Minecraft's framebuffer only. They do not include
  the desktop, F3 diagnostics, account screens, server lists or existing saves.
  The PNG publication check rejects textual/EXIF metadata.
- The screenshot runner is opt-in, uses an isolated development directory and
  is excluded from the release jar. Normal client runs are unaffected.

Ignored private files remain local; these rules are not a request to delete
credentials or personal game saves from a developer's computer.

## Audit scope and results

Gitleaks 8.30.1 was obtained from its
[official release](https://github.com/gitleaks/gitleaks/releases/tag/v8.30.1),
with the download checked against the release checksum list.

Checks cover:

1. Gitleaks scans of reachable Git history and an export of exactly the
   publishable tracked/nonignored candidate files.
2. `scripts/check-repository.py --history` for absolute machine paths,
   common credential markers, accidentally tracked runtime/private files and
   tutorial PNG metadata.
3. Visual inspection of the captured tutorial frames.
4. Review of staged files before committing and pushing.

No credentials or machine-path disclosures were found in the scanned published
history. The initial broad development-directory scan found examples in the
downloaded scanner's own documentation and private-key-related identifiers in
unpacked upstream Minecraft build sources. Those are ignored build files, not
project credentials, and are excluded from publication. No secret values or
unredacted scanner findings are included in this repository.

The final pre-publication scan covered **245 publishable files** with **zero
Gitleaks findings** and **zero path/private-runtime/PNG-metadata findings**.
The history check covered all eight pre-existing reachable commits, including
commit-message and local-machine-email checks. All eleven referenced tutorial
images were validated as 1280×720 PNGs and visually reviewed. The development
capture helper was confirmed absent from the release jar.

Publication validation also completed successfully: the full build and all
**35 required Forge GameTests passed**; the isolated screenshot runner completed
successfully and closed its own client. No runtime logs, audit tool downloads,
credentials, world saves or workstation diagnostics are part of the commit.
This is a bounded source/publication audit; it is not a scan of a developer's
credential store or unrelated computer files.

## Repeat the checks

With Python 3 and Gitleaks available:

```text
python scripts/check-repository.py --history
gitleaks git . --redact --no-banner --log-opts=--all
git diff --check
git status --short
```

For directory scanning, use a clean checkout or an export from
`git ls-files --cached --others --exclude-standard`, rather than scanning
ignored runtime/build trees. Never publish audit logs that might contain values:
use Gitleaks' `--redact` flag and review only rule names, locations and counts.

Use public GitHub noreply commit metadata when publishing from a private
workstation. Inspect staged additions before pushing; `.gitignore` does not
remove files already tracked in older history. If a real credential is ever
found, revoke/rotate it and plan any necessary history cleanup before publication.
