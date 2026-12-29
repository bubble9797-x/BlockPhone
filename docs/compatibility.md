# Release inputs · 29 December 2026

[Java Edition release manifest](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json), [Fabric Loader metadata](https://meta.fabricmc.net/v2/versions/loader), [Fabric API Maven index](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/maven-metadata.xml), [Loom index](https://maven.fabricmc.net/net/fabricmc/fabric-loom/maven-metadata.xml).

| Game | Runtime | Fabric API |
| --- | --- | --- |
| 1.21.11 | 21 | 0.141.7+1.21.11 |
| 26.1 | 25 | 0.145.1+26.1 |
| 26.1.1 | 25 | 0.145.4+26.1.1 |
| 26.1.2 | 25 | 0.155.5+26.1.2 |
| 26.2 | 25 | 0.161.2+26.2 |
| 26.3 | 25 | 0.170.0+26.3 |
| 26.4 | 25 | 0.169.4+26.4 |

Fabric Meta resolved Loader 0.20.1 for each row. This project pins it alongside Loom 1.19.7 and Gradle 9.8.0. The upper bound is exactly 26.4. 26.4.1 falls outside it. Mojang ships mapping files for 1.21.11 (also [Yarn build 6](https://meta.fabricmc.net/v2/versions/yarn/1.21.11) is available). We use official names, then remap to intermediary for that release only. See [the 26.1 transition](https://fabricmc.net/2026/03/14/261.html) and [26.4 release notes](https://fabricmc.net/2026/12/08/264.html).

## Design references

[Apple's WWDC26 platform session](https://developer.apple.com/videos/play/wwdc2026/102/) describes improved diffusion behind controls, edge definition, specular highlights and tint adjustment. [PhoneLink](https://phonemod.net/) describes Strength SMP's messaging and in-world camera. BlockPhone uses original artwork and keeps multiplayer traffic within each game server. It has no phone relay, voice or video calls.
