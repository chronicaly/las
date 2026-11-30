package me.xchro.liveswitcher.session;

import com.google.common.net.HostAndPort;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

public final class ServerInput {
    private ServerInput() {}
    public static ServerAddress parse(String text) {
        String address = text.strip();
        if (address.isEmpty() || address.chars().anyMatch(Character::isWhitespace)
                || address.contains("/") || address.contains("@") || address.endsWith(":") && !address.endsWith("::")
                || !ServerAddress.isValidAddress(address)) throw new IllegalArgumentException("Enter a Minecraft server address.");
        var parts = HostAndPort.fromString(address);
        if (parts.getPortOrDefault(25565) == 0) throw new IllegalArgumentException("Server ports must be between 1 and 65535.");
        return ServerAddress.parseString(address);
    }
}
