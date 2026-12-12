# ORO Test Monitor

Android library for voluntary daily activity summaries and genuine application testing. It measures foreground interaction while internet connectivity is validated, and displays a local activity summary. It does not transmit analytics, simulate interactions, or guarantee Google Play testing eligibility.

## Design
- Daily random target: 120–420 seconds (2–7 minutes), in 5-second increments.
- Pause after 30 seconds without interaction, when backgrounded, screen off, or offline.
- Persist daily progress and freeze completion timestamp and function list.
- Movable translucent indicator; tap to reopen completed summary.
- No server, personal identifiers, sharing button, or mandatory function count.
- Host app explicitly reports meaningful function usage; never pass document contents.
- Include only in designated testing builds and disclose the module to testers.

## Purpose / Назначение

ORO Test Monitor помогает добровольным тестировщикам фиксировать ежедневную реальную работу с приложением. It is a local activity aid, not a Google Play certification or substitute for meaningful feedback.

Version 0.2 adds a count of unique completed days. Version 0.1 demo was tested on a physical Android device; version 0.2 still requires verification.

## Integration and release policy

- [AI coding agent instructions / Инструкция для ИИ](AGENTS.md)
- [Android integration guide / Руководство по подключению](docs/INTEGRATION.md)

Maintain separate personal test, Google Play tester, Google Play production and Aptoide branches in host repositories. The monitor belongs only in the two test variants. Production builds must omit it completely. The tester versionName and portable filenames use TK (Telegram channel).
