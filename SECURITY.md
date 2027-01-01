# Security Policy

## Reporting a Vulnerability

Please do **not** post API keys, tokens, or exploitable security vulnerabilities in public Issues or Pull Requests.

If you discover a security issue in **Abimux AI (`TermuxAI`)** (for example, destructive command filter bypasses in safe voice auto-run, local server defaults, or credential exposure):

1. Open a private security advisory via this repository's **Security** tab (**Report a vulnerability**), if enabled.
2. Otherwise, open a minimal issue asking the maintainer for a private contact channel without sharing exploit details publicly.

## Signing Key & Secret Hygiene Advisory

- `app/dev_keystore.jks` and its development passwords are checked into `app/build.gradle` for reproducible local debug builds (inherited from Termux conventions).
- **Important for public release APKs:** Because that keystore is publicly accessible in the repository, anyone could sign an APK with the same signature. For production releases distributed to users, generate a **private release keystore**, store it and its credentials in **GitHub Actions Secrets**, and never commit it to git.
- Note: switching signing keys requires users to uninstall the previous APK once before installing the newly signed build (due to Android's signature check).
