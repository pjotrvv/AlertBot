# Privacy Policy — AlertBot

**Last updated:** 2026-06-10

## 1. Who Operates This Bot

AlertBot is operated as an open-source Discord moderation tool.  
Contact: `privacy@alertbot.dev` (replace with your actual email)

## 2. What Data We Collect

AlertBot collects and stores the following data when it is invited to a Discord server:

| Data | Purpose | Stored? | Retention |
|---|---|---|---|
| **Discord User ID** (snowflake, hashed to UUID) | Identifying users for moderation actions | Yes | Indefinite |
| **Discord Guild/Server ID** | Per-guild configuration and moderation scoping | Yes | Indefinite |
| **Message content** (full raw text) | AI profanity/toxicity analysis | Yes | Indefinite |
| **Usernames** | Profanity scan on join | Yes | Indefinite |
| **Nicknames** | Profanity scan on change | Yes | Indefinite |
| **AI analysis results** (toxicity score, sentiment, label scores) | Moderation decision-making | Yes | Indefinite |
| **Moderation actions** (warns, mutes, kicks, bans) | Audit trail and escalation logic | Yes | Indefinite |
| **Audit logs** of all detections and moderation actions | Server moderation review | Yes | Indefinite |
| **Allowlist words** (per guild) | Bypass AI detection for specified terms | Yes | Until manually removed |
| **Feedback messages** (via `/alert feedback`) | Improving the bot | Yes | Indefinite |
| **IP addresses** | **Not collected** | — | — |
| **Email addresses** | **Not collected** | — | — |
| **Discord access tokens** | **Not collected** | — | — |

## 3. How We Collect Data

Data is collected automatically through Discord's Gateway API when the bot is present in a server:

- **Messages:** Every message sent in channels the bot can read is analyzed via the bot's `MESSAGE_CONTENT` privileged intent.
- **Member join/update:** Usernames and nickname changes are analyzed via the `GUILD_MEMBERS` privileged intent.
- **Slash commands:** Commands like `/alert feedback`, `/alert privacy`, and moderation commands collect the data explicitly provided by the user.

## 4. How We Use Data

- **Profanity detection:** Message content, usernames, and nicknames are sent to an AI engine (default: local Ollama LLM) for toxicity classification.
- **Moderation:** Detection results trigger automated actions (warn, mute, kick, ban) as configured by server moderators.
- **Audit logging:** All detections and actions are logged for server moderation review.
- **Escalation:** Warning counts are tracked across configurable time windows to apply escalating punishments.
- **Feedback:** Submitted feedback is used to improve the bot. It is not shared with third parties.

## 5. Third-Party Data Sharing

### 5a. Ollama AI (Default Detection Engine)

Message content, usernames, and nicknames are sent to an Ollama LLM endpoint for toxicity classification.

- **Default endpoint:** `http://localhost:11434` (local machine — no external transmission)
- **If configured for remote:** Data is transmitted to the specified remote server
- **Model:** `llama3.2` by default (configurable)
- **What is sent:** Full raw text content + system prompt requesting toxicity analysis

### 5b. Discord API

The bot communicates with Discord's API for all operations:
- Receiving messages and member events via Gateway
- Sending messages (DMs, log embeds, command responses)
- Executing moderation actions (message deletion, timeout, kick, ban)

### 5c. No Data Sold

AlertBot **does not sell, rent, or trade** any user data to third parties. There are no analytics SDKs, tracking pixels, or advertising networks embedded in the bot.

### 5d. No OpenAI API Calls

The `AI_API_KEY` environment variable may be checked at startup but is not currently used by any active code path.

## 6. Data Storage & Security

| Environment | Database | Data Persistence |
|---|---|---|
| Development (default profile) | H2 in-memory | Data lost on restart |
| Production (prod profile) | PostgreSQL | Data persists indefinitely |

- All Discord snowflakes are hashed to UUIDs before storage.
- Database credentials are provided via environment variables only — never hardcoded.
- Production deployments should use PostgreSQL with encryption at rest.
- The bot token and API keys are injected via environment variables and never logged.

## 7. Data Retention

- **No automatic data purging exists.** Records accumulate indefinitely unless manually cleaned.
- The `/alert privacy delete` command allows server moderators to delete all data for a specific user.
- The `/alert debug` command (requires `app.debug=true`) can wipe all records.

## 8. Your Rights (GDPR / CCPA)

If you are a user in the EU, UK, California, or other jurisdictions with privacy laws, you have the following rights:

| Right | Description | How to Exercise |
|---|---|---|
| **Access** | Know what data we hold about you | Use `/alert privacy export` (moderator) or email `privacy@alertbot.dev` |
| **Rectification** | Correct inaccurate data | Contact server moderators or email us |
| **Erasure** ("Right to be Forgotten") | Delete your data | Use `/alert privacy delete` (moderator) or email `privacy@alertbot.dev` |
| **Data Portability** | Receive your data in a readable format | Request via `/alert privacy export` |
| **Object to Processing** | Stop processing your data | Remove the bot from your server or contact us |
| **Withdraw Consent** | Withdraw consent for data collection | Kick the bot from your server |

**To exercise any of these rights**, contact the server moderators where the bot is installed, or email `privacy@alertbot.dev`. We will respond within 30 days.

## 9. Children's Privacy (COPPA)

AlertBot is not directed at children under 13 years of age. We do not knowingly collect personal information from children under 13. If you believe a child under 13 has provided us with data, please contact us immediately.

## 10. Data Deletion Requests

To request deletion of all data associated with your Discord user:

1. **Via bot command (recommended):** A server moderator with `MODERATE_MEMBERS` permission can run:
   - `/alert privacy delete user:<your-user>` — deletes all profanity checks, moderation actions, and audit logs for you
2. **Via email:** Send a request to `privacy@alertbot.dev` with your Discord User ID

## 11. Changes to This Policy

If this privacy policy changes materially, we will:
- Update the "Last updated" date at the top of this document
- Post a notice in the bot's support server
- If required by law, notify server owners directly

## 12. Contact

For privacy-related inquiries:

- **Email:** `privacy@alertbot.dev`
- **Support Server:** [Link to your Discord support server]
- **GitHub Issues:** [Link to your GitHub repo issues]

---

## Discord-Specific Disclosures

This bot uses the following privileged Gateway Intents:

| Intent | Reason |
|---|---|
| `MESSAGE_CONTENT` | Required to read message text for AI profanity detection. Messages are not stored beyond the detection pipeline. |
| `GUILD_MEMBERS` | Required to scan usernames and nicknames for profanity when members join or change names. |

As required by Discord's Developer Policy and Message Content Intent Review Policy, this bot:
- Only accesses message content necessary for its core moderation functionality
- Does not sell or share message content data
- Provides a privacy policy (this document) accessible at all times
- Allows users to request data deletion via `/alert privacy delete`
