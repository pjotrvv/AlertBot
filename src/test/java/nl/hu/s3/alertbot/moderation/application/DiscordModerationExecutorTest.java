package nl.hu.s3.alertbot.moderation.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.channel.concrete.PrivateChannel;
import net.dv8tion.jda.api.requests.restaction.AuditableRestAction;
import net.dv8tion.jda.api.requests.restaction.CacheRestAction;
import net.dv8tion.jda.api.requests.RestAction;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.discord.application.LogChannelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@DisplayName("DiscordModerationExecutor")
class DiscordModerationExecutorTest extends BaseUnitTest {

    private static final long GUILD_ID = 12345L;
    private static final long USER_ID = 67890L;

    @Mock
    private JDA jda;

    @Mock
    private Guild guild;

    @Mock
    private User user;

    @Mock
    private Member selfMember;

    @Mock
    private Member targetMember;

    @Mock
    private PrivateChannel privateChannel;

    @Mock
    private CacheRestAction<PrivateChannel> channelAction;

    @Mock
    private RestAction<Object> messageAction;

    @Mock
    private AuditableRestAction<Void> timeoutAction;

    @Mock
    private AuditableRestAction<Void> kickAction;

    @Mock
    private AuditableRestAction<Void> banAction;

    @Mock
    private CacheRestAction<Member> memberAction;

    @Mock
    private LogChannelService logChannelService;

    private DiscordModerationExecutor executor;

    @BeforeEach
    void setUp() {
        lenient().when(jda.getGuildById(GUILD_ID)).thenReturn(guild);
        lenient().when(jda.getUserById(USER_ID)).thenReturn(user);
        lenient().when(guild.getSelfMember()).thenReturn(selfMember);
        lenient().when(selfMember.hasPermission(any(Permission.class))).thenReturn(true);

        lenient().when(guild.retrieveMemberById(USER_ID)).thenReturn(memberAction);
        lenient().when(memberAction.submit()).thenReturn(CompletableFuture.completedFuture(targetMember));

        lenient().when(targetMember.getUser()).thenReturn(user);

        lenient().when(user.openPrivateChannel()).thenReturn(channelAction);
        lenient().when(channelAction.flatMap(any())).thenReturn(messageAction);
        lenient().when(messageAction.submit()).thenReturn(CompletableFuture.completedFuture(null));

        lenient().doNothing().when(logChannelService).logEmbed(anyString(), any());
        executor = new DiscordModerationExecutor(Optional.of(jda), logChannelService);
    }

    @Nested
    @DisplayName("warn")
    class Warn {

        @Test
        @DisplayName("sends warning DM to user")
        void sendsDm() {
            var result = executor.warn(GUILD_ID, USER_ID, "test warn", "bad content").join();

            assertNull(result);
            verify(user).openPrivateChannel();
        }

        @Test
        @DisplayName("handles DM failure gracefully")
        void handlesDmFailure() {
            when(messageAction.submit()).thenReturn(CompletableFuture.failedFuture(new RuntimeException("DM closed")));

            var result = executor.warn(GUILD_ID, USER_ID, "test", "content").join();

            assertNull(result);
        }
    }

    @Nested
    @DisplayName("mute")
    class Mute {

        @Test
        @DisplayName("timeouts user for specified duration")
        void timeoutsUser() {
            when(targetMember.timeoutFor(any(Duration.class))).thenReturn(timeoutAction);
            when(timeoutAction.reason(anyString())).thenReturn(timeoutAction);
            when(timeoutAction.submit()).thenReturn(CompletableFuture.completedFuture(null));

            var result = executor.mute(GUILD_ID, USER_ID, Duration.ofHours(1), "profanity", "bad content").join();

            assertNull(result);
            verify(targetMember).timeoutFor(Duration.ofHours(1));
            verify(user).openPrivateChannel();
        }

        @Test
        @DisplayName("skips when bot lacks MODERATE_MEMBERS permission")
        void skipsWithoutPermission() {
            when(selfMember.hasPermission(Permission.MODERATE_MEMBERS)).thenReturn(false);

            var result = executor.mute(GUILD_ID, USER_ID, Duration.ofHours(1), "test", "content").join();

            assertNull(result);
            verify(targetMember, never()).timeoutFor(any());
        }
    }

    @Nested
    @DisplayName("kick")
    class Kick {

        @Test
        @DisplayName("kicks user from guild")
        void kicksUser() {
            when(guild.kick(targetMember)).thenReturn(kickAction);
            when(kickAction.reason(anyString())).thenReturn(kickAction);
            when(kickAction.submit()).thenReturn(CompletableFuture.completedFuture(null));

            var result = executor.kick(GUILD_ID, USER_ID, "profanity", "bad content").join();

            assertNull(result);
            verify(guild).kick(targetMember);
            verify(user).openPrivateChannel();
        }

        @Test
        @DisplayName("skips when bot lacks KICK_MEMBERS permission")
        void skipsWithoutPermission() {
            when(selfMember.hasPermission(Permission.KICK_MEMBERS)).thenReturn(false);

            var result = executor.kick(GUILD_ID, USER_ID, "test", "content").join();

            assertNull(result);
            verify(guild, never()).kick(any());
        }
    }

    @Nested
    @DisplayName("ban")
    class Ban {

        @Test
        @DisplayName("bans user from guild")
        void bansUser() {
            when(guild.ban(targetMember, 1, TimeUnit.DAYS)).thenReturn(banAction);
            when(banAction.reason(anyString())).thenReturn(banAction);
            when(banAction.submit()).thenReturn(CompletableFuture.completedFuture(null));

            var result = executor.ban(GUILD_ID, USER_ID, "profanity", "bad content").join();

            assertNull(result);
            verify(guild).ban(targetMember, 1, TimeUnit.DAYS);
            verify(user).openPrivateChannel();
        }

        @Test
        @DisplayName("skips when bot lacks BAN_MEMBERS permission")
        void skipsWithoutPermission() {
            when(selfMember.hasPermission(Permission.BAN_MEMBERS)).thenReturn(false);

            var result = executor.ban(GUILD_ID, USER_ID, "test", "content").join();

            assertNull(result);
            verify(guild, never()).ban(any(Member.class), anyInt(), any());
        }
    }

    @Nested
    @DisplayName("availability")
    class Availability {

        @Test
        @DisplayName("available when JDA is present")
        void availableWithJda() {
            assertTrue(executor.isAvailable());
        }

        @Test
        @DisplayName("not available when JDA is absent")
        void notAvailableWithoutJda() {
            var ex = new DiscordModerationExecutor(Optional.empty(), logChannelService);
            assertFalse(ex.isAvailable());
        }

        @Test
        @DisplayName("handles missing guild gracefully")
        void handlesMissingGuild() {
            when(jda.getGuildById(GUILD_ID)).thenReturn(null);

            var result = executor.warn(GUILD_ID, USER_ID, "test", "content").join();

            assertNull(result);
        }
    }
}
