# Live Account Switcher

Keep multiple Minecraft accounts connected and switch between them with one key. Each account keeps its own player, world and connection. The pause menu shows the names of connected accounts so you can jump straight to the one you want.

## Playing

1. Install Fabric Loader, Fabric API, In-Game Account Switcher (IAS), and the Live Account Switcher JAR for your exact Minecraft version.
2. Join a world and open **Pause → Accounts**. Choose **Manage IAS accounts** to add or remove a saved account in IAS.
3. Enter a Minecraft server address, such as `play.example.net`, and choose **Connect**. A hostname uses the usual default port. An explicit port and bracketed IPv6 addresses also work.
4. Click a connected player's name on the pause screen, or press **]** for the next account and **[** for the previous one. Rebind either under **Options → Controls → Key Binds → Live Account Switcher**.

With Attack held in gameplay, switching by hotkey leaves that account breaking blocks in its original direction. This also works with a mining hold established during an F3+T resource reload. The account you switch to has independent input. Switch back to the miner and click and release Attack to stop. A held block-breaking input never targets entities.

Up to eight live sessions share the client. The **×** beside an account disconnects that session. Removing a saved account through IAS changes the IAS library. Leaving the world through Minecraft's normal disconnect button ends the group. Servers requiring their own resource pack must be joined as the main account.

## Downloads and dependencies

Select the JAR whose filename matches your game version on the [GitHub Releases page](https://github.com/chronicaly/las/releases). Install the matching releases of [Fabric API](https://modrinth.com/mod/fabric-api) and [In-Game Account Switcher](https://modrinth.com/mod/in-game-account-switcher) alongside it. The mod uses IAS for account storage, Microsoft sign-in and password prompts.

| Minecraft | In-Game Account Switcher | Java |
| --- | --- | --- |
| 1.21 | 9.0.1 | 21+ |
| 1.21.1, 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11 | 9.0.8 | 21+ |
| 1.21.6, 1.21.7 | 9.0.4 | 21+ |
| 26.1.2, 26.2, 26.3 | 9.0.8 | 25+ |

Version 0.1.1 uses Fabric Loader 0.20.1 or later. Minecraft 1.21.2, 1.21.9, 26.1 and 26.1.1 lack matching Fabric releases of IAS. [IAS version history](https://modrinth.com/mod/in-game-account-switcher/versions)

## Server controls

Servers can disable multi-account use by advertising the incoming plugin-message channel `liveswitcher:disable` to joining clients using Minecraft's standard `minecraft:register` message. On a Bukkit or Paper server an existing plugin can register it in `onEnable()`:

```java
getServer().getMessenger().registerIncomingPluginChannel(this, "liveswitcher:disable",
        (channel, player, message) -> {});
```

The client closes an extra session when its server advertises the channel. If the main account's server opts out, the main account stays connected and the client closes its extra sessions. Administrators can advertise the channel after login as well.

## Building

Use JDK 25. For the 26.3 build, run `./gradlew build`. For another release, use `./gradlew -p ports -Ptarget=1.21.4 build`, substituting a version in `ports/targets.json`. Port builds also use Python 3. Pass `-Ppython=/path/to/python` if needed. On Windows use `gradlew.bat`. The distributable port artifacts are under `build/ports/<version>/libs/`.

Run `./gradlew -p ports -Ptarget=1.21.4 -PverifyPort portSmoke` to launch a separate test client. It creates a local world under `build/verification/`, connects a second fixture account through IAS, switches players in midair and checks both landing positions against the server.

## License and credits

Live Account Switcher is available under the **PolyForm Noncommercial License 1.0.0**. The mod and its verification tools were developed with AI assistance. IAS and Fabric are separate projects with their own licenses. See [LICENSE](LICENSE) and [NOTICE](NOTICE).
