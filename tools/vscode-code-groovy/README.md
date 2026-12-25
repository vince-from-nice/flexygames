# Code Groovy patches for FlexyGames

VS Code debug for this Grails app currently depends on local patches to the
**Code Groovy** extension (`marlon407.code-groovy`). Those files live under
`~/.vscode/extensions/` and **are overwritten when the extension updates**.

This directory keeps unified diffs against Code Groovy 0.4.0, plus a script
to reinstall them. The script applies those diffs; it does not overwrite the
upstream files wholesale. If a later extension version changes the same lines,
the script stops and leaves the upstream file untouched.

## What the patches fix

- JDWP attach with Java debug protocol v2
- Groovy breakpoints (including controller closures)
- Expanding GORM objects such as `User` and `Session` in the Variables view
- Opening `grails-app/...` sources when the debugger reports `bin/main/...`
- Outline fields and methods that declare `throws`

Project-side debug setup that already belongs in Git:

- `build.gradle`: JDWP on `bootRun` when Code Groovy starts the app
- `tools/vscode-code-groovy/launch.json`: launch/attach on port 5005

`.vscode/` is gitignored; `apply.sh` restores `launch.json` if it is missing.

## Reapply after an extension update

```bash
tools/vscode-code-groovy/apply.sh
```

Then reload the VS Code window: `Ctrl+Shift+P` → **Developer: Reload Window**.

If Code Groovy jumps to a new version and a patch no longer applies, refresh
the diffs against that version instead of copying the old files over it.
