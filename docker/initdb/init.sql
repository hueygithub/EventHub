-- ======= INIT: eventhub =======

-- Create database
CREATE DATABASE IF NOT EXISTS eventhub DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Use database
USE eventhub;

-- ----------------------
-- User-related tables
-- ----------------------
CREATE TABLE Users (
    UserID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(512) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

CREATE TABLE Admins (
    AdminID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE Badge (
    BadgeID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Description TEXT,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

CREATE TABLE UserBadge (
    UserID INT,
    BadgeID INT,
    PRIMARY KEY (UserID, BadgeID),
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (BadgeID) REFERENCES Badge(BadgeID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE Club (
    ClubID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(150) NOT NULL,
    Description TEXT,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

CREATE TABLE UserClub (
    UserID INT,
    ClubID INT,
    Status ENUM('member','organiser') DEFAULT 'member',
    PRIMARY KEY (UserID, ClubID),
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES Club(ClubID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Event-related tables
-- ----------------------
CREATE TABLE Event (
    EventID INT AUTO_INCREMENT PRIMARY KEY,
    Organiser INT NOT NULL,
    Name VARCHAR(200) NOT NULL,
    Description TEXT,
    Date DATETIME NOT NULL,
    Location VARCHAR(200),
    Capacity INT,
    Price DECIMAL(10,2) DEFAULT 0.00,
    Status ENUM('active','cancelled','deleted') DEFAULT 'active',
    ImageURL VARCHAR(512) NULL,
    FOREIGN KEY (Organiser) REFERENCES Users(UserID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE ClubEvent (
    ClubID INT,
    EventID INT,
    PRIMARY KEY (ClubID, EventID),
    FOREIGN KEY (ClubID) REFERENCES Club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE RSVP (
    RSVPID INT AUTO_INCREMENT PRIMARY KEY,
    UserID INT,
    EventID INT,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    CONSTRAINT unique_user_event UNIQUE (UserID, EventID)
) ENGINE=InnoDB;

-- ----------------------
-- Tag system
-- ----------------------
CREATE TABLE Tag (
    TagID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE EventTag (
    EventID INT,
    TagID INT,
    PRIMARY KEY (EventID, TagID),
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES Tag(TagID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE UserTag (
    UserID INT,
    TagID INT,
    PRIMARY KEY (UserID, TagID),
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES Tag(TagID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE Feedback (
    FeedbackID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT,
    UserID INT,
    Rating INT CHECK (Rating BETWEEN 1 AND 5),
    Comment TEXT,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Image (
    ImageID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT,
    Image LONGBLOB,
    Status ENUM('visible','hidden','removed') DEFAULT 'visible',
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE Report (
    ReportID INT AUTO_INCREMENT PRIMARY KEY,
    UserID INT,
    AdminID INT,
    EventID INT,
    ClubID INT,
    CommentID INT,
    ImageID INT,
    Reason TEXT,
    Status ENUM('pending','approved','rejected') DEFAULT 'pending',
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES Club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (AdminID) REFERENCES Admins(AdminID) ON DELETE SET NULL,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (CommentID) REFERENCES Feedback(FeedbackID) ON DELETE CASCADE,
    FOREIGN KEY (ImageID) REFERENCES Image(ImageID) ON DELETE CASCADE
) ENGINE=InnoDB;

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE Notification (
    NotificationID INT AUTO_INCREMENT PRIMARY KEY,
    Type VARCHAR(50),
    Message TEXT,
    UserID INT,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE
) ENGINE=InnoDB;
