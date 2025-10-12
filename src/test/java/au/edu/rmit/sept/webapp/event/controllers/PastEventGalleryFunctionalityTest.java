package au.edu.rmit.sept.webapp.event.controllers;

import au.edu.rmit.sept.webapp.event.models.GalleryComment;
import au.edu.rmit.sept.webapp.event.models.GalleryImage;
import au.edu.rmit.sept.webapp.event.repositories.FeedbackRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@DisplayName("Past Event Gallery functionality")
class PastEventGalleryFunctionalityTest {

    @Nested
    @DisplayName("GalleryImage model")
    class GalleryImageModelTest {
        @Test
        @DisplayName("stores URL and ignores caption (constructor signature)")
        void galleryImage_storesUrl() {
            String url = "/images/events/1/photo-01.jpg";
            GalleryImage img = new GalleryImage(url, "ignored caption");
            assertThat(img.getUrl()).isEqualTo(url);
        }
    }

    @Nested
    @DisplayName("GalleryComment model")
    class GalleryCommentModelTest {
        @Test
        @DisplayName("stores avatar, author, content, rating")
        void galleryComment_storesFields() {
            GalleryComment c = new GalleryComment(
                    "/avatars/u1.png",
                    "Alya Neem",
                    "Great event, awesome vibes!",
                    5
            );
            assertThat(c.getAvatar()).isEqualTo("/avatars/u1.png");
            assertThat(c.getAuthor()).isEqualTo("Alya Neem");
            assertThat(c.getContent()).isEqualTo("Great event, awesome vibes!");
            assertThat(c.getRating()).isEqualTo(5);
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    @DisplayName("FeedbackRepository.addFeedback rating clamp")
    class FeedbackRepositoryClampTest {

        @Mock
        JdbcTemplate jdbc;

        @Test
        @DisplayName("rating < 1 is clamped to 1")
        void addFeedback_clampsLowToOne() {
            FeedbackRepository repo = new FeedbackRepository(jdbc);
            repo.addFeedback(101, 7L, 0, "too low");

            verify(jdbc).update(
                    ArgumentMatchers.eq("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?, ?, ?, ?)"),
                    ArgumentMatchers.eq(101),
                    ArgumentMatchers.eq(7L),
                    ArgumentMatchers.eq(1),      // clamped
                    ArgumentMatchers.eq("too low")
            );
        }

        @Test
        @DisplayName("rating > 5 is clamped to 5")
        void addFeedback_clampsHighToFive() {
            FeedbackRepository repo = new FeedbackRepository(jdbc);
            repo.addFeedback(102, 8L, 10, "too high");

            verify(jdbc).update(
                    ArgumentMatchers.eq("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?, ?, ?, ?)"),
                    ArgumentMatchers.eq(102),
                    ArgumentMatchers.eq(8L),
                    ArgumentMatchers.eq(5),      // clamped
                    ArgumentMatchers.eq("too high")
            );
        }

        @Test
        @DisplayName("rating inside [1..5] is unchanged")
        void addFeedback_keepsValidRating() {
            FeedbackRepository repo = new FeedbackRepository(jdbc);
            repo.addFeedback(103, 9L, 3, "ok");

            verify(jdbc).update(
                    ArgumentMatchers.eq("INSERT INTO feedback (EventID, UserID, Rating, Comment) VALUES (?, ?, ?, ?)"),
                    ArgumentMatchers.eq(103),
                    ArgumentMatchers.eq(9L),
                    ArgumentMatchers.eq(3),      // unchanged
                    ArgumentMatchers.eq("ok")
            );
        }
    }
}