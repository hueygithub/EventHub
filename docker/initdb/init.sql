-- ======= INIT: eventhub =======

-- Create database
CREATE DATABASE IF NOT EXISTS eventhub DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Use database
USE eventhub;

-- ----------------------
-- User-related tables
-- ----------------------
CREATE TABLE users (
    UserID BIGINT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(512) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

CREATE TABLE admin (
    AdminID BIGINT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE badge (
    BadgeID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Description TEXT,
    ImageURL VARCHAR(512) NOT NULL DEFAULT '/images/badges/default-badge.png'
) ENGINE=InnoDB;

CREATE TABLE userbadge (
    UserID BIGINT,
    BadgeID INT,
    PRIMARY KEY (UserID, BadgeID),
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (BadgeID) REFERENCES badge(BadgeID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE club (
    ClubID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(150) NOT NULL,
    Description TEXT,
    -- Single stored image (optional)
    ImageData LONGBLOB NULL,
    ImageContentType VARCHAR(100) NULL,
    ImageFilename VARCHAR(255) NULL,
    Status ENUM('active','pending','deleted') DEFAULT 'active'
) ENGINE=InnoDB;

CREATE TABLE userclub (
    UserID BIGINT,
    ClubID INT,
    Status ENUM('member','organiser','pendingorganiser') DEFAULT 'member',
    PRIMARY KEY (UserID, ClubID),
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Event-related tables
-- ----------------------
CREATE TABLE event (
    EventID INT AUTO_INCREMENT PRIMARY KEY,
    Organiser BIGINT NOT NULL,
    Name VARCHAR(200) NOT NULL,
    Description TEXT,
    Date DATETIME NOT NULL,
    Location VARCHAR(200),
    Capacity INT,
    Price DECIMAL(10,2) DEFAULT 0.00,
    Status ENUM('active','cancelled','deleted') DEFAULT 'active',
    ImageData LONGBLOB NULL,
    ImageContentType VARCHAR(100) NULL,
    ImageFilename VARCHAR(255) NULL,
    FOREIGN KEY (Organiser) REFERENCES users(UserID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE clubevent (
    ClubID INT,
    EventID INT,
    PRIMARY KEY (ClubID, EventID),
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE rsvp (
    RSVPID INT AUTO_INCREMENT PRIMARY KEY,
    UserID BIGINT,
    EventID INT,
    Quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- ----------------------
CREATE TABLE tag (
    TagID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE eventtag (
    EventID INT,
    TagID INT,
    PRIMARY KEY (EventID, TagID),
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES tag(TagID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE usertag (
    UserID BIGINT,
    TagID INT,
    PRIMARY KEY (UserID, TagID),
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES tag(TagID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE IF NOT EXISTS feedback (
    FeedbackID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT NOT NULL,
    UserID BIGINT,
    Rating INT NOT NULL CHECK (Rating BETWEEN 1 AND 5),
    Comment VARCHAR(2000) NOT NULL,
    CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE SET NULL,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS image (
    ImageID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT NOT NULL,
    Image LONGBLOB NOT NULL,
    Status ENUM('visible','deleted') DEFAULT 'visible',
    CreatedAt TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE report (
    ReportID INT AUTO_INCREMENT PRIMARY KEY,
    UserID BIGINT,
    AdminID BIGINT,
    EventID INT,
    ClubID INT,
    CommentID INT,
    ImageID INT,
    Reason TEXT,
    Status ENUM('pending','approved','rejected') DEFAULT 'pending',
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (AdminID) REFERENCES admin(AdminID) ON DELETE SET NULL,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (CommentID) REFERENCES feedback(FeedbackID) ON DELETE CASCADE,
    FOREIGN KEY (ImageID) REFERENCES image(ImageID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE notification (
    NotificationID INT AUTO_INCREMENT PRIMARY KEY,
    Type VARCHAR(50),
    Status ENUM('visible','acknowledged','revoked') DEFAULT 'visible',
    Message TEXT,
    UserID BIGINT,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE pasteventgallery (
    GalleryID BIGINT AUTO_INCREMENT PRIMARY KEY,
    ClubID INT NOT NULL,
    Title VARCHAR(150) NOT NULL,
    CoverImageUrl VARCHAR(512) NOT NULL,
    CreatedAt DATETIME NOT NULL,
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE pasteventimage (
    ImageID BIGINT AUTO_INCREMENT PRIMARY KEY,
    GalleryID BIGINT NOT NULL,
    ImageUrl VARCHAR(512) NOT NULL,
    SortOrder INT DEFAULT 0,
    FOREIGN KEY (GalleryID) REFERENCES pasteventgallery(GalleryID) ON DELETE CASCADE
) ENGINE=InnoDB;
