# Terms of Service — AlertBot

**Last updated:** 2026-06-10

## 1. Acceptance of Terms

By inviting AlertBot ("the Bot") to your Discord server or using any of its features, you agree to be bound by these Terms of Service. If you do not agree, do not invite or use the Bot.

## 2. Description of Service

AlertBot is an AI-powered Discord moderation bot that:
- Scans messages, usernames, and nicknames for profanity and toxicity
- Takes automated moderation actions (warn, mute, kick, ban) based on configurable thresholds
- Provides slash commands for server management (/alert warn, quiet, infractions, scan-names, etc.)
- Logs detections and actions for audit purposes
- Collects user feedback via the /alert feedback command

## 3. Eligibility

To use the Bot, you must:
- Be at least 13 years old (or the age of digital consent in your country)
- Have the authority to add the Bot to any server you manage
- Comply with Discord's Terms of Service and Community Guidelines

## 4. Server Owner Responsibilities

As a server owner or moderator using AlertBot:

- **You control the configuration.** All moderation thresholds, allowlists, and settings are managed by you.
- **You are responsible for informing your members** that an AI moderation bot is active on the server.
- **You must have a legitimate interest** in moderating your server's content (e.g., keeping your community safe).
- **False positives may occur.** You should review automated actions and adjust thresholds accordingly.
- **You should provide your members** with a way to appeal moderation actions (e.g., a support channel).

## 5. Acceptable Use

You agree **not** to:

- Use the Bot to harass, stalk, or bully individuals
- Configure the Bot in a way that violates Discord's Terms of Service
- Attempt to reverse-engineer, decompile, or abuse the Bot's systems
- Use the Bot for any illegal purpose or in violation of any applicable laws
- Interfere with the Bot's operation (e.g., spam commands, attempt to crash)

## 6. Data Collection & Privacy

The Bot collects and stores data as described in our [Privacy Policy](./PRIVACY.md). By using the Bot, you consent to this data collection.

Key points:
- Message content, usernames, and nicknames are analyzed by an AI engine
- All detection results and moderation actions are stored in a database
- Data is retained indefinitely unless manually deleted
- You can request data deletion via `/alert privacy delete` (server moderators) or by email

## 7. Limitation of Liability

AlertBot is provided **"as is"** without warranty of any kind, express or implied.

The Bot operators shall not be liable for:
- Any damages arising from the use or inability to use the Bot
- Incorrect moderation actions (false positives/negatives)
- Data loss or corruption
- Service interruptions, downtime, or API changes by Discord

**You use the Bot at your own risk.**

## 8. Moderation Actions

The Bot may take automated actions including:
- Warning users via direct message
- Timing out / muting users
- Kicking users from the server
- Banning users from the server
- Flagging content for manual review

These actions are triggered by:
- AI toxicity classification scores exceeding configurable thresholds
- Manual moderator commands
- Escalation rules (e.g., 3 warnings in 24 hours → mute)

Server owners are responsible for reviewing and adjusting these settings to suit their community.

## 9. Feedback

Feedback submitted via the `/alert feedback` command may be used to improve the Bot. We do not share feedback with third parties.

## 10. Termination

We reserve the right to:
- Discontinue the Bot at any time, with or without notice
- Block access to the Bot for any server or user that violates these terms
- Change features, pricing (if introduced), or system requirements

## 11. Changes to These Terms

We may update these Terms at any time. Continued use of the Bot after changes constitutes acceptance of the new terms. We will notify users of material changes via:
- The support Discord server
- An update to the "Last updated" date

## 12. Governing Law

These Terms shall be governed by the laws of [Your Country/State]. Any disputes shall be resolved in the courts of [Your Venue].

## 13. Contact

For questions about these Terms:

- **Email:** `legal@alertbot.dev`
- **Support Server:** [Link to your Discord support server]
- **GitHub Issues:** [Link to your GitHub repo]

---

## Discord API Terms

This bot complies with Discord's Developer Terms of Service and Developer Policy. Specifically:

- **Data minimization:** We only request intents and permissions required for our core functionality.
- **Security:** Tokens and credentials are stored securely via environment variables.
- **Privacy:** See our [Privacy Policy](./PRIVACY.md) for full details.
- **No spam:** The bot does not send unsolicited direct messages.
- **No account modification:** The bot does not modify user accounts without explicit permission.
