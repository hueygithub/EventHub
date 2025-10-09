package au.edu.rmit.sept.webapp.club.repositories;

import au.edu.rmit.sept.webapp.club.models.PastEventGallery;
import au.edu.rmit.sept.webapp.club.models.PastEventImage;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class PastEventGalleryRepository {

    private final JdbcTemplate jdbc;

    public PastEventGalleryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PastEventGallery> findByClubId(int clubId) {
        String sql = """
            SELECT GalleryID, ClubID, Title, CoverImageUrl, CreatedAt
            FROM pasteventgallery
            WHERE ClubID = ?
            ORDER BY CreatedAt DESC
        """;
        var galleries = jdbc.query(sql, (rs, i) -> {
            PastEventGallery g = new PastEventGallery();
            g.setId(rs.getLong("GalleryID"));
            g.setClubId(rs.getInt("ClubID"));
            g.setTitle(rs.getString("Title"));
            g.setCoverImageUrl(rs.getString("CoverImageUrl"));
            g.setCreatedAt(rs.getTimestamp("CreatedAt").toLocalDateTime());
            return g;
        }, clubId);

        if (!galleries.isEmpty()) {
            String in = galleries.stream().map(g -> "?").reduce((a,b)->a+","+b).orElse("0");
            String imgSql = "SELECT ImageID, GalleryID, ImageUrl, SortOrder FROM pasteventimage WHERE GalleryID IN ("+in+") ORDER BY SortOrder ASC";
            Object[] ids = galleries.stream().map(PastEventGallery::getId).toArray();
            var images = jdbc.query(imgSql, (rs,i)->{
                PastEventImage img = new PastEventImage();
                img.setId(rs.getLong("ImageID"));
                img.setGalleryId(rs.getLong("GalleryID"));
                img.setImageUrl(rs.getString("ImageUrl"));
                img.setSortOrder(rs.getInt("SortOrder"));
                return img;
            }, ids);
            var grouped = images.stream().collect(java.util.stream.Collectors.groupingBy(PastEventImage::getGalleryId));
            for (var g : galleries) {
                g.setImages(grouped.getOrDefault(g.getId(), List.of()));
            }
        }
        return galleries;
    }

    public Long insertGallery(int clubId, String title, String coverUrl) {
        String sql = "INSERT INTO pasteventgallery (ClubID, Title, CoverImageUrl, CreatedAt) VALUES (?,?,?,?)";
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setInt(1, clubId);
            ps.setString(2, title);
            ps.setString(3, coverUrl);
            ps.setTimestamp(4, java.sql.Timestamp.valueOf(LocalDateTime.now()));
            return ps;
        }, kh);
        return kh.getKey() == null ? null : kh.getKey().longValue();
    }

    public void insertImages(Long galleryId, List<PastEventImage> images) {
        if (images == null || images.isEmpty()) return;
        jdbc.batchUpdate(
            "INSERT INTO pasteventimage (GalleryID, ImageUrl, SortOrder) VALUES (?,?,?)",
            images, images.size(),
            (ps, img) -> {
                ps.setLong(1, galleryId);
                ps.setString(2, img.getImageUrl());
                ps.setInt(3, img.getSortOrder() == null ? 0 : img.getSortOrder());
            });
    }

    public int updateCover(Long galleryId, String coverUrl) {
        return jdbc.update("UPDATE pasteventgallery SET CoverImageUrl=? WHERE GalleryID=?", coverUrl, galleryId);
    }
}