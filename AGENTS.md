# Instructions for AI coding agents / Инструкция для ИИ

Read README.md and docs/INTEGRATION.md before integrating this library into an ORO application.

## Required branch and build separation

Create a dedicated Google Play tester branch named `google-play-test` from the verified Google Play baseline. Never overwrite an existing branch. Inspect existing branches, build flavors, billing adapters, signing and version codes first. Preserve existing work. The proposed branch matrix for each ORO host repository is:

| Branch | Display suffix | Monitor | Billing |
|---|---|---|---|
| test | test | enabled | no store billing; local development adapter only |
| google-play-test | * | enabled | genuine Google Play Billing |
| google-play | Google Play | absent | genuine Google Play Billing |
| aptoide | Aptoide | absent | Aptoide billing |

Use Git-safe branch names. The literal asterisk is a display/versionName marker, not a filesystem name or Git ref. Use STAR in actual artifact names, e.g. PDF Annotator ORO v1.3113 STAR.aab. Do not silently rename existing branches; report existing mappings and conflicts.

Only use real entitlement state in Google Play test builds; do not grant fake purchases or simulate engagement. Personal test adapters must never be shipped to a store. Inform testers about the voluntary monitor, and accurately describe its purpose to reviewers when relevant. The local summary does not certify Google Play eligibility or consecutive testing days.

## Integration workflow

1. Inspect the host repository and report exact build variants, minSdk, UI architecture, supported locales and billing implementation. Pin the monitor source to an audited commit rather than tracking main.
2. Integrate on test first; then integrate on google-play-test with genuine billing. Keep production and Aptoide free of monitor code, dependencies, resources and monitor-only permissions.
3. Follow docs/INTEGRATION.md; register actual user interactions and successfully used functions only. Never log document contents, text entered by users, identifiers or payment details.
4. Preserve app ID and authorized signing configuration for Google Play test and production; assign strictly increasing versionCode values. Personal builds should use a distinct applicationId suffix where feasible to avoid overwriting the store installation.
5. Run compilation, unit tests, lint and device checks. Inspect final APK/AAB contents and merged manifest for correct billing and monitor separation. Do not upload to stores, merge branches, publish releases or change signing credentials without explicit authorization.
6. Report branch, pinned revision, versionName, versionCode, build outputs, test results and outstanding limitations. Do not claim successful compilation or device tests without evidence.
