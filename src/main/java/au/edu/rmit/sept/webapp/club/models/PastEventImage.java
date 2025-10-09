package au.edu.rmit.sept.webapp.club.models;

public class PastEventImage {
    private Long id;
    private Long galleryId;
    private String imageUrl;
    private Integer sortOrder;

    public PastEventImage() {}
    public PastEventImage(Long galleryId, String imageUrl, Integer sortOrder) {
        this.galleryId = galleryId; this.imageUrl = imageUrl; this.sortOrder = sortOrder;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getGalleryId() { return galleryId; }
    public void setGalleryId(Long galleryId) { this.galleryId = galleryId; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public Integer getSortOrder() { return sortOrder; }
    public void setSortOrder(Integer sortOrder) { this.sortOrder = sortOrder; }
}