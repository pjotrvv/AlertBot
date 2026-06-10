# Marketing & Monetization Plan — AlertBot

## Phase 1: Foundation (Before Going Public)

### 1.1 Bot Verification (Required before 100 servers)

1. **Publish Privacy Policy and Terms of Service** ✅ (PRIVACY.md, TERMS_OF_SERVICE.md)
2. **Create a Bot Support Server** — a Discord server with channels:
   - `#welcome` — invite link, quick setup guide
   - `#setup-guide` — pinned step-by-step
   - `#commands` — full command list with examples
   - `#faq` — common questions
   - `#changelog` — release notes
   - `#feedback` — user suggestions (also via `/alert feedback`)
   - `#support` — bug reports and help
3. **Create a landing page** (GitHub Pages or Vercel — free):
   - Domain: `alertbot.dev` (or similar, ~$10/yr)
   - Hero: "AI-Powered Discord Moderation — Catch What Word Filters Miss"
   - Features section with screenshots of embeds
   - One-click invite button
   - Link to Privacy Policy + Terms
4. **Create a bot avatar/logo** — use Canva, Midjourney, or hire on Fiverr (~$20-50)
5. **Set up a status page** — use `stats.uptimerobot.com` (free) so users can check bot uptime

### 1.2 Discord Developer Portal Setup

- Apply for verification at `https://discord.com/developers/applications`
- Ensure bot description clearly states: "AI moderation bot that detects profanity, hate speech, and toxicity in messages and usernames"
- Link Privacy Policy + Terms in the app description
- Bot tag: `Moderation` + `Utility`

---

## Phase 2: Listings & Discovery

### 2.1 Bot Listing Sites

| Site | URL | Priority | Action |
|---|---|---|---|
| **top.gg** | https://top.gg | **High** | Largest directory. Create listing with description, screenshots, tags (Moderation, AI, Utility). Encourage users to vote. |
| **Discord Bot List** | https://discordbots.org | High | Same as above |
| **discord.bots.gg** | https://discord.bots.gg | Medium | Official Discord listing |
| **Discordify** | https://discordify.net | Medium | Growing SEO presence |
| **Discord Bot Studio** | https://discordbotstudio.com | Low | Smaller but active community |

#### Listing Best Practices

**Title:** AlertBot — AI Moderation That Actually Works
**Short description (one line):** Uses AI to catch profanity, hate speech, and toxicity that word filters miss — including leetspeak and misspellings.
**Long description:**
```
AlertBot uses real AI (not just keyword matching) to detect toxic content in your Discord server.

Features:
- 🧠 AI-powered profanity detection — catches leetspeak, misspellings, and contextual toxicity
- 🚫 Auto-delete + auto-moderation (warn / mute / kick / ban)
- 📋 Audit logging — every detection and action logged
- 🔇 Quiet mode — suppress moderation temporarily
- 📝 Username & nickname scanning on join + scan-all command
- ⚙️ Configurable thresholds per severity level
- 📊 Sentiment analysis — detects harassment beyond just profanity
- ✅ Allowlist — bypass AI for specific words (e.g., "free speech")
- 🔒 Privacy-first — local AI via Ollama, no data sent to cloud

Supports: /alert status, warn, quiet, infractions, scan-names, allowlist, feedback, privacy

Setup takes 2 minutes. 100% free. No data sold.
```

**Screenshots to include:**
1. Welcome embed showing Auto-moderation in action
2. DM warn message
3. `/alert status` response
4. `/alert infractions` response
5. Dashboard-style embed showing detection results

### 2.2 SEO Content Marketing

Create blog posts / guides that rank for search terms:

| Target Keyword | Article Title | Estimated Traffic |
|---|---|---|
| "Discord moderation bot" | "Best Discord Moderation Bots 2026: AI Edition" | High |
| "AI profanity filter Discord" | "How to Set Up AI Profanity Detection on Discord" | Medium |
| "auto moderate Discord server" | "The Complete Guide to Auto-Moderating Your Discord Server" | Medium |
| "Discord toxicity detector" | "Stop Toxicity in Your Discord with AI Detection" | Low |
| "catch leetspeak Discord" | "Why Word Filters Fail (And How AI Fixes It)" | Low |

**Publishing platforms:** Medium, Dev.to, your own landing page blog

### 2.3 Video Content

| Platform | Content | Frequency |
|---|---|---|
| **YouTube** | Setup tutorial (3-5 min), feature showcase, comparison vs MEE6/Dyno | 1-2 videos |
| **TikTok/Shorts** | 15-30 sec clips: "Watch AI catch a slur in real-time" | Weekly |

---

## Phase 3: Community Growth

### 3.1 Reddit Strategy

| Subreddit | Strategy |
|---|---|
| r/discordbots | Participate genuinely. Offer help. Post a "Showcase" when feature-complete. |
| r/discordapp | Answer moderation questions. Mention AlertBot only when relevant. |
| r/modguide | Share tips on AI moderation. Link to AlertBot as an example. |
| r/artificial | Post about the AI/ML aspect when relevant. |

**Golden rule:** Never spam. Be a helpful community member first. 90% value, 10% promotion.

### 3.2 Cross-Promotion

Partner with complementary bots and services:
- **MEE6 / Carl-bot / Dyno** — not direct competitors if you position as "AI addon" or "enhanced detection layer"
- **Statbot** — analytics + moderation = natural pairing
- **Discord server templates** — embed AlertBot in "perfect server setup" guides

**Tactic:** Offer a "AlertBot Recommended" badge to servers that use AlertBot alongside other popular tools. Reciprocal promotion.

### 3.3 Viral Loops

- **Referral system:** "Invite AlertBot to a server → get a thank-you role in the support server"
- **Vote-to-unlock:** On top.gg, users vote to temporarily unlock premium features
- **Shareable detection screenshots:** Auto-generated images of "AlertBot caught X toxic messages today" that server owners can post

### 3.4 Community Engagement

| Activity | Description |
|---|---|
| **Feature request contest** | "Suggest a feature — the most upvoted gets built next" |
| **Bug bounty** | Find a bug → get a shoutout / early access to premium |
| **Monthly stats** | Share anonymized stats: "AlertBot caught 50K toxic messages this month" |
| **Open-source contributions** | Accept PRs, acknowledge contributors in README |

---

## Phase 4: Monetization

### 4.1 Recommended: Discord Premium Apps (Native Monetization)

Discord's built-in monetization with 85% payout.

**Tier Structure:**

| Tier | Price | Features |
|---|---|---|
| **Free** | $0 | Core AI detection, auto-warn/mute, basic audit log, 1 server, configurable thresholds |
| **Premium** | $4.99/mo per guild | Image OCR scanning, spam/raid detection, sentiment dashboard, 5 servers, priority support |
| **Enterprise** | $14.99/mo per guild | Unlimited servers, custom AI model tuning, webhook integrations, API access, dedicated support |

**Implementation Steps:**
1. Create SKUs in Discord Developer Portal
2. Add entitlement checks in code (`if user.hasEntitlement(SKU_ID) { /* premium feature */ }`)
3. Gate premium features in `MessageBatcher`, `AutoModerationService`, etc.
4. Add `/alert premium` command to show status/upgrade link

**Features to gate by tier:**

| Feature | Free | Premium | Enterprise |
|---|---|---|---|
| Message scanning | ✅ | ✅ | ✅ |
| Username/nickname scanning | ✅ | ✅ | ✅ |
| Auto-warn/mute/kick/ban | ✅ | ✅ | ✅ |
| Basic audit log | ✅ | ✅ | ✅ |
| Allowlist | ✅ | ✅ | ✅ |
| Quiet mode | ✅ | ✅ | ✅ |
| Feedback command | ✅ | ✅ | ✅ |
| **Image OCR** | ❌ | ✅ | ✅ |
| **Spam/raid detection** | ❌ | ✅ | ✅ |
| **Sentiment dashboard** | ❌ | ✅ | ✅ |
| **Server limit** | 1 server | 5 servers | Unlimited |
| **Custom AI tuning** | ❌ | ❌ | ✅ |
| **Webhook integrations** | ❌ | ❌ | ✅ |
| **Priority support** | ❌ | ✅ | ✅ |
| **SLA** | ❌ | ❌ | ✅ |

### 4.2 Alternative: License Key Model (Stripe / Dodo Payments)

If Discord Premium Apps is not suitable, use a third-party payment processor:
- Stripe (2.9% + $0.30 per transaction)
- Dodo Payments (for license key generation)
- Users purchase license key → enter in `/alert license <key>` command

**Pros:** Full control, instant payouts, cross-platform
**Cons:** User leaves Discord to pay, more dev work

### 4.3 Donation Model (Patreon / Ko-fi)

For the early phase, offer a Patreon with tiers:
- **$3/mo "Supporter"** — special role in support server
- **$10/mo "Patron"** — early access to features
- **$25/mo "Sponsor"** — logo on landing page + direct line to devs

### 4.4 Revenue Projections

| Scenario | Free Servers | Premium (5% conv) | Enterprise (1% conv) | Monthly Revenue |
|---|---|---|---|---|
| Launch (Month 1) | 50 | 2 × $4.99 | 0 | ~$10 |
| Growth (Month 3) | 500 | 25 × $4.99 | 5 × $14.99 | ~$200 |
| Moderate (Month 6) | 2,000 | 100 × $4.99 | 20 × $14.99 | ~$800 |
| Strong (Year 1) | 10,000 | 500 × $4.99 | 100 × $14.99 | ~$4,000 |

### 4.5 Scaling Costs

| Resource | Cost per 1,000 servers (est.) |
|---|---|
| Ollama AI (self-hosted VPS) | $20-50/mo (GPU not needed for llama3.2 8B) |
| PostgreSQL hosting | $15-30/mo |
| Bot hosting (VPS) | $10-20/mo |
| **Total** | **$45-100/mo** |

At 2,000 servers with ~5% premium conversion = ~$800/mo revenue — profitable from Month 3-4.

---

## Phase 5: Additional Marketing Ideas

### 5.1 Unique Selling Points (USPs)

Differentiate from competitors (MEE6, Dyno, Carl-bot):

| Competitor | Weakness | AlertBot Advantage |
|---|---|---|
| **MEE6** | Keyword-only, no AI | AI catches leetspeak, misspellings, context |
| **Dyno** | Rule-based, config-heavy | Plug-and-play AI with sensible defaults |
| **Carl-bot** | No automated moderation | Full auto-moderation pipeline |
| **Sapphire** | Requires coding knowledge | No-code setup, 2-minute install |

### 5.2 Content Hooks

- **"Your word filter misses 60% of toxic messages — here's the proof"** — blog post showing AI vs keyword comparison
- **"I built a Discord bot that catches slurs in leetspeak"** — Reddit / Hacker News post
- **"How we reduced Discord moderation time by 90% with AI"** — case study with fictional server
- **"Open-source AI moderation bot hits 100 servers in 2 weeks"** — launch post-mortem

### 5.3 Partnership Program

- **Discord Server Template Creators:** Partner with popular template creators (e.g., Disboard templates) to include AlertBot in their "recommended bots" section
- **YouTube Influencers:** Offer early access / free premium to Discord-focused YouTubers (10K-100K subs) for a review video
- **Moderation Communities:** Present AlertBot at Discord moderation meetups / communities

### 5.4 Gamification

- **"Server of the Month"** award for servers with the best moderation setup — shoutout on social media + free premium month
- **Detection leaderboard** — "Top 10 Most Toxic Words Caught This Week" (anonymized, shareable)

### 5.5 Open-Source Growth Hacks

- Add a `#built-with-alertbot` badge to server descriptions
- GitHub README:
  - Star history widget
  - "Built with ❤️ and Java 21" — attracts contributors
  - "First-time contributors welcome" label on issues
- Public roadmap via GitHub Projects
- "Powered by AlertBot" footer in bot messages (subtle)

### 5.6 Enterprise / B2B

- **Educational servers** (schools, universities) — need strict chat filtering
- **Gaming communities** (large esports servers) — need harassment prevention
- **Brand servers** (official Discord servers for companies) — need reputation protection
- **Crypto / NFT communities** — high toxicity, need heavy moderation

**B2B pitch:** "Protect your brand's Discord server with AI-powered moderation. Catch hate speech, harassment, and toxic behavior before it escalates."

---

## Phase 6: Metrics to Track

| Metric | Target | Tool |
|---|---|---|
| Server count | 100 in Month 1, 10K in Year 1 | JDA event logging |
| Daily active users | 20% of total servers | Custom analytics |
| Premium conversion rate | 5% | Discord entitlements |
| Free → Premium trial rate | 15% | Discord entitlements |
| Churn rate | <5% monthly | Payment processor |
| top.gg votes | 500+ | top.gg API |
| GitHub stars | 100+ | GitHub API |
| Support server members | 10% of total servers | Discord widget |

---

## Quick-Start Timeline

| Week | Tasks |
|---|---|
| **1** | ✅ Privacy Policy, Terms of Service, `/alert feedback`, `/alert privacy` |
| **2** | Create support server, landing page, bot logo |
| **3** | List on top.gg + other directories |
| **4** | Write 2 blog posts (setup guide + AI vs keyword comparison) |
| **5** | Record YouTube setup tutorial (3-5 min) |
| **6** | Begin Reddit engagement (r/discordbots, r/modguide) |
| **7** | Implement Discord Premium Apps SKUs + entitlement gates |
| **8** | Launch on Product Hunt / Hacker News |
| **9-12** | Iterate on feedback, grow organic traffic |
| **Month 4+** | Partnerships, B2B outreach, scaling |
