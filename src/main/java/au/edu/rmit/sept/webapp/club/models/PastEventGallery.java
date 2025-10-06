package au.edu.rmit.sept.webapp.club.models;

import java.time.LocalDateTime;

public class PastEventGallery {
    private Long id;
    private Integer clubId;
    private String title;
    private String coverImageUrl;
    private LocalDateTime createdAt;
    private java.util.List<PastEventImage> images;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getClubId() { return clubId; }
    public void setClubId(Integer clubId) { this.clubId = clubId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCoverImageUrl() { return coverImageUrl; }
    public void setCoverImageUrl(String coverImageUrl) { this.coverImageUrl = coverImageUrl; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public java.util.List<PastEventImage> getImages() { return images; }
    public void setImages(java.util.List<PastEventImage> images) { this.images = images; }
}