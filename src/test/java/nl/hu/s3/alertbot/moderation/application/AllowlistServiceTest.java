package nl.hu.s3.alertbot.moderation.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import nl.hu.s3.alertbot.common.BaseUnitTest;
import nl.hu.s3.alertbot.moderation.data.AllowlistRepository;
import nl.hu.s3.alertbot.moderation.domain.AllowlistEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@DisplayName("AllowlistService")
class AllowlistServiceTest extends BaseUnitTest {

    @Mock
    private AllowlistRepository repository;

    private AllowlistService service;
    private final UUID guildId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new AllowlistService(repository);
    }

    @Nested
    @DisplayName("add")
    class Add {

        @Test
        @DisplayName("saves new entry")
        void savesNewEntry() {
            when(repository.existsByGuildIdAndWord(guildId, "testword")).thenReturn(false);
            var entry = new AllowlistEntry(guildId, "testword");
            when(repository.save(any())).thenReturn(entry);

            var result = service.add(guildId, "TestWord");

            assertEquals("testword", result.getWord());
            verify(repository).save(any());
        }

        @Test
        @DisplayName("throws when word already exists")
        void throwsWhenDuplicate() {
            when(repository.existsByGuildIdAndWord(guildId, "testword")).thenReturn(true);

            assertThrows(IllegalArgumentException.class, () -> service.add(guildId, "testword"));
            verify(repository, never()).save(any());
        }

        @Test
        @DisplayName("normalises to lowercase")
        void normalisesToLowercase() {
            when(repository.existsByGuildIdAndWord(guildId, "testword")).thenReturn(false);
            when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));

            var result = service.add(guildId, "TESTWORD");

            assertEquals("testword", result.getWord());
        }
    }

    @Nested
    @DisplayName("remove")
    class Remove {

        @Test
        @DisplayName("deletes entry by guild and word")
        void deletesEntry() {
            service.remove(guildId, "TestWord");

            verify(repository).deleteByGuildIdAndWord(guildId, "testword");
        }
    }

    @Nested
    @DisplayName("list")
    class List_ {

        @Test
        @DisplayName("returns all entries for guild")
        void returnsEntries() {
            var entries = List.of(new AllowlistEntry(guildId, "foo"), new AllowlistEntry(guildId, "bar"));
            when(repository.findByGuildId(guildId)).thenReturn(entries);

            var result = service.list(guildId);

            assertEquals(2, result.size());
        }
    }

    @Nested
    @DisplayName("containsAny")
    class ContainsAny {

        @Test
        @DisplayName("returns true when text contains allowlisted word")
        void returnsTrueForMatch() {
            when(repository.findByGuildId(guildId)).thenReturn(
                List.of(new AllowlistEntry(guildId, "free")));

            assertTrue(service.containsAny(guildId, "this is free speech"));
        }

        @Test
        @DisplayName("returns false when no allowlisted word matches")
        void returnsFalseForNoMatch() {
            when(repository.findByGuildId(guildId)).thenReturn(
                List.of(new AllowlistEntry(guildId, "free")));

            assertFalse(service.containsAny(guildId, "this is clean text"));
        }

        @Test
        @DisplayName("returns false for null or empty text")
        void returnsFalseForNull() {
            assertFalse(service.containsAny(guildId, null));
            assertFalse(service.containsAny(guildId, ""));
            assertFalse(service.containsAny(guildId, "   "));
        }
    }
}
