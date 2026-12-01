# Security Policy

## Reporting a vulnerability

Please report suspected vulnerabilities privately through GitHub's private vulnerability reporting for this repository:

https://github.com/sinlavi/cadence/security/advisories/new

Include affected component, reproduction steps, impact, and suggested remediation if available. Please do not disclose the issue publicly or create a public issue before it has been triaged.

## Sensitive files

Signing credentials, keystores, API keys, and Firebase configuration must never be committed. The repository intentionally ignores common key, environment, APK, and service-account file patterns. Repository maintainers should rotate any secret immediately if it is exposed.
