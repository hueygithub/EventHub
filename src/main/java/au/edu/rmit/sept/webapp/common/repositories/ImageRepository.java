package au.edu.rmit.sept.webapp.common.repositories;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ImageRepository {
    private final JdbcTemplate jdbc;

    public ImageRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Long> findVisibleImageIdsByEvent(int eventId) {
        String sql = "SELECT ImageID FROM image WHERE EventID = ? AND Status = 'visible' ORDER BY ImageID ASC";
        return jdbc.query(sql, ps -> ps.setInt(1, eventId), (rs, i) -> rs.getLong(1));
    }

    public boolean imageBelongsToEvent(long imageId, int eventId) {
        Integer n = jdbc.queryForObject(
            "SELECT COUNT(*) FROM image WHERE ImageID = ? AND EventID = ? AND Status = 'visible'",
            Integer.class, imageId, eventId
        );
        return n != null && n > 0;
    }

    public byte[] fetchImageBytes(long imageId) {
        return jdbc.queryForObject(
            "SELECT Image FROM image WHERE ImageID = ? AND Status = 'visible'",
            (rs, i) -> rs.getBytes(1),
            imageId
        );
    }

    public void batchInsertEventImages(int eventId, List<byte[]> images) {
        if (images == null || images.isEmpty()) return;
        jdbc.batchUpdate(
            "INSERT INTO image (EventID, Image, Status) VALUES (?, ?, 'visible')",
            images,
            images.size(),
            (ps, bytes) -> {
                ps.setInt(1, eventId);
                ps.setBytes(2, bytes);
            }
        );
    }

    public void deleteImageForEvent(long imageId, int eventId) {
        jdbc.update(
            "DELETE FROM image WHERE ImageID = ? AND EventID = ?",
            imageId, eventId
        );
    }

    public int deleteImage(long imageId, int eventId) {
        try {
            return jdbc.update("UPDATE image SET Status=? WHERE ImageID=? AND EventID=? AND (Status IS NULL OR Status <> ?)", "deleted", imageId, eventId, "deleted");
        } catch (Exception ex) {
            try {
                return jdbc.update("DELETE FROM image WHERE ImageID=? AND EventID=?", imageId, eventId);
            } catch (Exception e) {
                return 0;
            }
        }
    }
}