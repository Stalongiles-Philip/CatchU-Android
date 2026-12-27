## [Module] Title

### Scope
<!-- What this PR does, and which part of its module in plan.md it covers. -->

### API / contract changes
<!-- Changes to docs/api/openapi.yaml, or "None". -->

### Screenshots
<!-- UI work only: before/after, light and dark. -->

### How to test
- [ ] `./gradlew ktlintCheck detekt lintMockDebug testMockDebugUnitTest testProdDebugUnitTest`
- [ ] Manual steps:

### Checklist
<!-- Into `main`: merge with "Create a merge commit" and keep the module branch. -->
- [ ] Branch named `<module>/<what-it-does>` (no `feat/`), cut from the current module branch, not from `main`
- [ ] PR targets `module/<name>`, or `main` when it merges a finished module
- [ ] Tests added or updated
- [ ] CI green
