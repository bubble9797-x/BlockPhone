# Security

Use [private vulnerability reporting](https://github.com/bubble9797-x/BlockPhone/security/advisories/new) for sensitive findings. If the form is unavailable, open a public issue requesting a private contact channel without identifying a server, account or private data.

BlockPhone assumes trusted server administrators, installed mods and an authenticated game connection. Message history is private to chat participants in the client protocol, but operators with filesystem access can read server storage. There is no end-to-end encryption. Backups and player devices require the same care as the live world. Use a private test world for evaluation.

The client sends small typed requests. The server takes the sender UUID from the connection, checks membership, role, limits and privacy, and returns per-player views. Reports go to local server staff. They do not submit a Mojang report. App Store never retrieves code. Links supplied by the server are displayed as plain text. Only local phone camera files are listed for deletion.

Before deployment review configuration, restore a test backup, exercise the moderation commands and test coexistence with permissions, proxy and vanish mods. Protect the production environment in GitHub Actions. Only set MODRINTH_TOKEN as an environment secret. Do not paste access tokens in issues, chat, source code or workflow inputs.
