package au.edu.rmit.sept.webapp.event.models;

public class GalleryImage {
    private String url;

    public GalleryImage(String url, String caption) {
        this.url = url;
    }

    public String getUrl() { return url; }
}
