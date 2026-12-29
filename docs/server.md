# Server administration

BlockPhone creates `config/blockphone.json` at startup. Copy [the example](../examples/blockphone.json) for deployment. Keep a private backup of your world and configuration. Use an authenticated server with a trusted staff team.

## Policy

| Field | Meaning |
| --- | --- |
| crafting | Enables the five bundled shaped recipes. Run /blockphone reload and then /reload. Override ingredients with a server data pack using the same recipe IDs. |
| disabledApps | Array of exact app names from the README. Settings and App Store are intended to remain accessible. Client-local restrictions are a user interface preference, not an anti-cheat mechanism. |
| messaging, contactsOnly | Enable chat and optionally restrict recipients to contacts. Private inboxes can apply a stricter personal limit. |
| cooldownMillis, actionsPerSecond | Minimum interval between posts and a per-connection budget for phone requests. |
| maxMessages, retentionDays | Limit per-player mail copies and message/report age. Trimming runs periodically, at load and on reload. |
| teamLimit, groupLimit | Member caps including the creator. Only the owner grants officer status, removes players or disbands a team. Officers can invite and post announcements. |
| teamSharing, dimensions | Sharing defaults off. Live position additionally requires an explicit opt-in, same team, tracking, visibility and allowed dimension. Logout or leaving the team clears the opt-in. A chat pin deliberately sends your current coordinates to the team and remains in chat history. |
| standaloneStrength, strengthStart, strengthMax, gain, loss | Optional server scoreboard progression. It awards points on player kills and subtracts them on death, with a floor of zero. It never changes combat attributes or potion effects. An external provider takes priority. |
| leaderboard | Allows a top 20 for opted-in users. Players opt in via Strength or Settings. |
| battery, batteryMinutes | Disabled by default. The server drains open sessions and recharges idle phones by one percent every five seconds. The battery is a convenience mechanic. |
| notifications | Controls incoming social notifications. Local timers and volume use the client's settings. |
| maxProfiles, maxReports | World limits. New profiles require available capacity. Report history discards the oldest first. |
| name, announcement, rules, staff, events, links, serverStats | Plain text for Server. Links are inert. A command announcement takes priority over the configured text. Never put secrets in this configuration because clients receive policy fields. |

## Commands

The root requires the vanilla gamemaster permission (normally operator level 2 or above). Use player names for connected targets. Use /help blockphone or /blockphone help for syntax.

| Command | Result |
| --- | --- |
| /blockphone give <player> [colour] | Adds an item if inventory space is available. Black is the default. |
| /blockphone reload | Reloads the JSON policy and prunes stored messages. |
| /blockphone announce <text> | Replaces the persisted bulletin and alerts connected phones. |
| /blockphone mute <player> | Stops the player sending messages and new invitations. |
| /blockphone unmute <player> | Restores posting. |
| /blockphone reset <player> | Destructively resets the player's server profile, including owner groups and teams. The moderation mute remains. Other players keep their own message copies. |
| /blockphone debug | Reports schema version and profile, team and report counts. |
| /blockphone reports | Lists the latest ten user reports for staff. |

## Data and operations

The world stores `blockphone/data.json`. Profiles are keyed by the player UUID, independent of inventory and respawn. Schema 1 is backed up and migrated to schema 2. Unknown versions stop loading. The server replaces the snapshot with a temporary file on the same filesystem every five seconds when dirty, on player disconnect and at shutdown. A process crash can lose the last few seconds. The store runs on the server thread. Measure save latency and disk growth before increasing limits.

The client stores settings, notes, trail samples and favourite metadata in `blockphone/<scope>/local.json` under the game directory, with image files under `photos/`. Scope is derived from player UUID plus the server address or local world path. Renaming the world or changing its address changes the scope. No photo, note or trail upload is implemented. The server stores messages in readable form. Anyone with access to world files and backups can read them. See [Security](../SECURITY.md).
