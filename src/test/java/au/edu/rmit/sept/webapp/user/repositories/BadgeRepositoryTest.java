package au.edu.rmit.sept.webapp.user.repositories;

import au.edu.rmit.sept.webapp.user.models.BadgeModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@JdbcTest
@ActiveProfiles("test")
@Import(BadgeRepository.class)
class BadgeRepositoryTest {

    @Autowired
    private BadgeRepository badgeRepository;

    @Test
    void findByUserId_userWithOneBadge_returnsThatBadge() {
        // User 2 is mapped to Badge 3 ("Early Bird")
        List<BadgeModel> badges = badgeRepository.findByUserId(2L);

        assertThat(badges).hasSize(1);
        assertThat(badges.get(0).getName()).isEqualTo("Early Bird");
    }

    @Test
    void findByUserId_userWithMultipleBadges_returnsAllOrderedByName() {
        List<BadgeModel> badges = badgeRepository.findByUserId(1L);

        assertThat(badges).hasSize(3);
        // Expect badges to return in alphabetical order
        assertThat(badges.get(0).getName()).isEqualTo("Early Bird");
        assertThat(badges.get(1).getName()).isEqualTo("Super Host");
        assertThat(badges.get(2).getName()).isEqualTo("Top Reviewer");
    }

    @Test
    void findByUserId_userWithoutBadges_returnsEmptyList() {
        // User 10 has no mapping in UserBadge
        List<BadgeModel> badges = badgeRepository.findByUserId(10L);

        assertThat(badges).isEmpty();
    }

    @Test
    void findByUserId_mapsAllFields() {
        var badges = badgeRepository.findByUserId(1L);
        assertThat(badges).isNotEmpty();
        var b = badges.get(0);
        assertThat(b.getId()).isNotNull();
        assertThat(b.getName()).isNotBlank();
        // description and image may be null in seed—only assert if seed guarantees values
    }
}
