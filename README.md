# NewEconomy 6.0.0

NewEconomy is an advanced Minecraft economy plugin with transaction history, a bank and loan system, lotteries, bounties, checks, coinflips, fines, daily rewards, Vault compatibility and Discord integration.

This repository contains the decompiled source of `NewEconomy-5.1.0.jar`, modernized for **Paper 26.3** and **Java 25**.

## Requirements

- Paper 26.3 server (api-version `26.3`)
- Java 25 or newer at runtime
- JDK 25 to build

Optional at runtime: Vault (economy provider registration) and DiscordSRV/JDA-based Discord features.

## Building

```bash
mvn -B clean package
```

The shaded plugin jar is written to `target/NewEconomy-6.0.0.jar`. Copy it into your server's `plugins` folder.

GitHub Actions builds the project on every push and attaches the jar to releases tagged `v*`.

## What changed from 5.1.0

- Upgraded the build from Paper 1.21.4 / Java 21 to Paper 26.3 (build 263) / Java 25.
- Bumped the plugin version to `6.0.0` and set `api-version` to `26.3`.
- Replaced deprecated Bungee Chat clickable components with Paper's native Adventure API in `/request`.
- Restored decompiler artifacts (duplicate switch labels, enum syntax and generic types) so all 49 plugin classes compile cleanly.
- Added a reproducible Maven build and GitHub Actions release workflow.

The original 5.1.0 jar bundled its own `pom.xml`, which was used as the source of truth for dependency versions (Vault 1.7.1, JDA 5.0.0-beta.20, org.json 20220924).
