package au.edu.rmit.sept.webapp.event.models;

public class GalleryComment {
    private String avatar;
    private String author;
    private String content;
    private int rating;

    public GalleryComment(String avatar, String author, String content, int rating) {
        this.avatar = avatar;
        this.author = author;
        this.content = content;
        this.rating = rating;
    }

    public String getAvatar() {return avatar; }
    public String getAuthor() { return author; }
    public String getContent() { return content; }
    public int getRating() { return rating; }
}
