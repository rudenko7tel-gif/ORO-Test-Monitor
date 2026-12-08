# ORO Test Monitor

Android library for voluntary daily activity summaries and genuine application testing. It measures foreground interaction while internet connectivity is validated, and displays a local activity summary. It does not transmit analytics, simulate interactions, or guarantee Google Play testing eligibility.

## Design
- Daily random target: 120–180 seconds, in 5-second increments.
- Pause after 30 seconds without interaction, when backgrounded, screen off, or offline.
- Persist daily progress and freeze completion timestamp and function list.
- Movable translucent indicator; tap to reopen completed summary.
- No server, personal identifiers, sharing button, or mandatory function count.
- Host app explicitly reports meaningful function usage; never pass document contents.
- Include only in designated testing builds and disclose the module to testers.

Status: initial development; not yet validated on Android devices.
