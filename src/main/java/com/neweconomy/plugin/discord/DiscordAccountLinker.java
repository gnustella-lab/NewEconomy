/*
 * Decompiled with CFR 0.152.
 */
package com.neweconomy.plugin.discord;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Timer;
import java.util.TimerTask;
import java.util.UUID;
import java.util.logging.Logger;
import org.json.JSONArray;
import org.json.JSONObject;

public class DiscordAccountLinker {
    private final Logger logger;
    private final File linkFile;
    private final Map<UUID, String> minecraftToDiscord;
    private final Map<String, UUID> discordToMinecraft;
    private final Map<String, UUID> pendingLinks;
    private static final String CODE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    public DiscordAccountLinker(File dataFolder, Logger logger) {
        this.logger = logger;
        this.linkFile = new File(dataFolder, "discord-links.json");
        this.minecraftToDiscord = new HashMap<UUID, String>();
        this.discordToMinecraft = new HashMap<String, UUID>();
        this.pendingLinks = new HashMap<String, UUID>();
        this.loadLinks();
    }

    public String generateLinkCode(UUID minecraftUUID) {
        StringBuilder sb;
        String code;
        do {
            sb = new StringBuilder();
            Random random = new Random();
            for (int i = 0; i < 6; ++i) {
                if (i == 3) {
                    sb.append("-");
                }
                sb.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
            }
        } while (this.pendingLinks.containsKey(code = sb.toString()));
        this.pendingLinks.put(code, minecraftUUID);
        this.scheduleCodeExpiration(code);
        return code;
    }

    private void scheduleCodeExpiration(final String code) {
        new Timer().schedule(new TimerTask(){

            @Override
            public void run() {
                if (DiscordAccountLinker.this.pendingLinks.containsKey(code)) {
                    DiscordAccountLinker.this.pendingLinks.remove(code);
                    DiscordAccountLinker.this.logger.info("[NewEconomy] Linking code expired: " + code);
                }
            }
        }, 300000L);
    }

    public UUID consumeLinkCode(String code) {
        code = code.toUpperCase().trim();
        UUID uuid = this.pendingLinks.remove(code);
        return uuid;
    }

    public void linkAccounts(UUID minecraftUUID, String discordID, String playerName) {
        this.minecraftToDiscord.put(minecraftUUID, discordID);
        this.discordToMinecraft.put(discordID, minecraftUUID);
        this.saveLinks();
        this.logger.info(String.format("[NewEconomy] Linked %s (UUID: %s) with Discord: %s", playerName, minecraftUUID, discordID));
    }

    public void unlinkAccounts(UUID minecraftUUID) {
        String discordID = this.minecraftToDiscord.get(minecraftUUID);
        if (discordID != null) {
            this.minecraftToDiscord.remove(minecraftUUID);
            this.discordToMinecraft.remove(discordID);
            this.saveLinks();
            this.logger.info(String.format("[NewEconomy] Unlinked UUID: %s from Discord: %s", minecraftUUID, discordID));
        }
    }

    public String getDiscordID(UUID minecraftUUID) {
        return this.minecraftToDiscord.get(minecraftUUID);
    }

    public UUID getMinecraftUUID(String discordID) {
        return this.discordToMinecraft.get(discordID);
    }

    public boolean isLinked(UUID minecraftUUID) {
        return this.minecraftToDiscord.containsKey(minecraftUUID);
    }

    public boolean isDiscordLinked(String discordID) {
        return this.discordToMinecraft.containsKey(discordID);
    }

    private void saveLinks() {
        try {
            JSONObject data = new JSONObject();
            JSONArray linksArray = new JSONArray();
            for (Map.Entry<UUID, String> entry : this.minecraftToDiscord.entrySet()) {
                JSONObject linkObject = new JSONObject();
                linkObject.put("minecraftUUID", (Object)entry.getKey().toString());
                linkObject.put("discordID", (Object)entry.getValue());
                linksArray.put((Object)linkObject);
            }
            data.put("links", (Object)linksArray);
            data.put("version", (Object)"1.0");
            data.put("lastSaved", System.currentTimeMillis());
            FileWriter writer = new FileWriter(this.linkFile);
            writer.write(data.toString(2));
            writer.close();
        }
        catch (IOException var6) {
            this.logger.severe("[NewEconomy] Error saving Discord links: " + var6.getMessage());
            var6.printStackTrace();
        }
    }

    private void loadLinks() {
        if (!this.linkFile.exists()) {
            this.logger.info("[NewEconomy] Discord links file not found, creating a new one...");
            this.saveLinks();
        } else {
            try {
                String content = new String(Files.readAllBytes(this.linkFile.toPath()));
                JSONObject data = new JSONObject(content);
                if (data.has("links")) {
                    JSONArray linksArray = data.getJSONArray("links");
                    for (int i = 0; i < linksArray.length(); ++i) {
                        JSONObject linkObject = linksArray.getJSONObject(i);
                        UUID minecraftUUID = UUID.fromString(linkObject.getString("minecraftUUID"));
                        String discordID = linkObject.getString("discordID");
                        this.minecraftToDiscord.put(minecraftUUID, discordID);
                        this.discordToMinecraft.put(discordID, minecraftUUID);
                    }
                    this.logger.info(String.format("[NewEconomy] Loaded %d Discord-Minecraft links", this.minecraftToDiscord.size()));
                }
            }
            catch (Exception var8) {
                this.logger.severe("[NewEconomy] Error loading Discord links: " + var8.getMessage());
                var8.printStackTrace();
            }
        }
    }

    public int getTotalLinks() {
        return this.minecraftToDiscord.size();
    }
}
