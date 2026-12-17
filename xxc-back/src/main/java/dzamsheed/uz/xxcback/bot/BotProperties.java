package dzamsheed.uz.xxcback.bot;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Set;

@ConfigurationProperties("bot")
public record BotProperties(String token, Set<Long> adminChatIds) {

    public BotProperties {
        token = token == null ? "" : token.trim();
        adminChatIds = adminChatIds == null ? Set.of() : Set.copyOf(adminChatIds);
    }

    public boolean enabled() { return !token.isBlank(); }

    /** Token logga tushmasin. */
    @Override
    public String toString() { return "BotProperties[enabled=" + enabled() + ", admins=" + adminChatIds.size() + "]"; }
}
