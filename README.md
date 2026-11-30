# Live Account Switcher

**Keep mining on one account while you play on another.** Live Account Switcher keeps up to eight accounts connected in one Minecraft Java client. Press a key to take control of the next player, or click a name in the pause menu to go straight to that account.

**[Download for Minecraft 26.3][mc-26.3]** · [Choose another Minecraft version](#downloads-and-dependencies)

![The in-game account manager shows CopperFinch mining in the background while MossRunner is the active player.](docs/images/live-accounts.png)

## Your first switch

1. Install the three mods listed [under Downloads](#downloads-and-dependencies), then join a world.
2. Open **Pause → Accounts → Manage IAS accounts**. Add your second account in In-Game Account Switcher (IAS), then return to the account list.
3. Enter your server address and click **Connect** beside the second account. A hostname like `play.example.net` works on its own. You can also enter a port or a bracketed IPv6 address.
4. Back in the world, press <kbd>]</kbd> for the next connected player or <kbd>[</kbd> for the previous one. To pick someone by name, open the pause menu. Both keys are remappable under **Options → Controls → Key Binds → Live Account Switcher**.

<details>
<summary>See the account buttons in the pause menu</summary>

![The Minecraft pause menu with a button for each connected player above the menu title.](docs/images/pause-switcher.png)

</details>

### Leave one account at a cobblestone generator

Face the cobblestone and hold Attack. While the block is breaking, press the account-switch key. Your miner keeps swinging at blocks within reach as they regenerate, and your other player has independent controls. This also works with a mining hold established during an **F3+T** resource reload. To stop, switch back to the miner and click and release Attack. Background mining only targets blocks.

Each player keeps its own position and movement. If you switch halfway through a fall, that player keeps falling. For v0.1.1, two local accounts switched in midair on **all 13 supported releases**. Both players landed at the same height on the client and server.

## Downloads and dependencies

Install **Fabric Loader 0.20.1+**, then place **Fabric API**, **In-Game Account Switcher** and **Live Account Switcher** in your instance’s `mods` folder. Choose your exact Minecraft version below to download the Live Account Switcher JAR. [Fabric Loader](https://fabricmc.net/use/installer/) · [Fabric API](https://modrinth.com/mod/fabric-api/versions) · [IAS downloads](https://modrinth.com/mod/in-game-account-switcher/versions)

| Minecraft version · download JAR | Required IAS | Java |
| --- | --- | --- |
| [26.3][mc-26.3] · [26.2][mc-26.2] · [26.1.2][mc-26.1.2] | 9.0.8 | 25+ |
| [1.21.11][mc-1.21.11] · [1.21.10][mc-1.21.10] · [1.21.8][mc-1.21.8] | 9.0.8 | 21+ |
| [1.21.7][mc-1.21.7] · [1.21.6][mc-1.21.6] | 9.0.4 | 21+ |
| [1.21.5][mc-1.21.5] · [1.21.4][mc-1.21.4] · [1.21.3][mc-1.21.3] · [1.21.1][mc-1.21.1] | 9.0.8 | 21+ |
| [1.21][mc-1.21] | 9.0.1 | 21+ |

Minecraft 1.21.2, 1.21.9, 26.1 and 26.1.1 lack matching Fabric builds of IAS. Checksums for every published JAR are on the [release page](https://github.com/chronicaly/las/releases/tag/v0.1.1).

## Managing connections

- Click **×** beside a player to disconnect that session. To remove an account from your saved library, use **Manage IAS accounts**. IAS handles storage, Microsoft sign-in and password prompts.
- Minecraft’s normal **Disconnect** button ends the whole group.
- Join servers that require a server resource pack with your main account.

## Server controls

Servers can disable multi-account use by advertising the incoming plugin-message channel `liveswitcher:disable` to joining clients using Minecraft's standard `minecraft:register` message. On a Bukkit or Paper server an existing plugin can register it in `onEnable()`.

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

[mc-26.3]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B26.3.jar
[mc-26.2]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B26.2.jar
[mc-26.1.2]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B26.1.2.jar
[mc-1.21.11]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.11.jar
[mc-1.21.10]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.10.jar
[mc-1.21.8]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.8.jar
[mc-1.21.7]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.7.jar
[mc-1.21.6]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.6.jar
[mc-1.21.5]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.5.jar
[mc-1.21.4]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.4.jar
[mc-1.21.3]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.3.jar
[mc-1.21.1]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.1.jar
[mc-1.21]: https://github.com/chronicaly/las/releases/download/v0.1.1/live-account-switcher-0.1.1%2B1.21.jar
