# Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| Current `master` | ✅ |
| Older releases | ❌ |

## Reporting a Vulnerability

Please do not open public issues for security vulnerabilities. Open a private advisory via GitHub Security Advisories on this repository instead, and include:

- A description of the issue and affected component(s)
- Steps to reproduce
- Suggested fix or mitigation, if you have one

## Configuration Security

- FarePay is a prototype/MVP: ride matching, fare negotiation, and ride status are simulated locally. There is no backend, no accounts, and no telemetry.
- No real user data is collected or transmitted. If a real backend, accounts, or a release keystore are added later, keep signing credentials out of the repository (CI secrets / environment variables only) and back up the keystore securely.
