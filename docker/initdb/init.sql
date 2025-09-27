-- ======= INIT: eventhub =======

-- Create database
CREATE DATABASE IF NOT EXISTS eventhub DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_unicode_ci;

-- Use database
USE eventhub;

-- ----------------------
-- User-related tables
-- ----------------------
<<<<<<< HEAD
CREATE TABLE Users (
    UserID INT AUTO_INCREMENT PRIMARY KEY,
=======
CREATE TABLE users (
    UserID BIGINT AUTO_INCREMENT PRIMARY KEY,
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    Name VARCHAR(512) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

<<<<<<< HEAD
CREATE TABLE Admins (
    AdminID INT AUTO_INCREMENT PRIMARY KEY,
=======
CREATE TABLE admin (
    AdminID BIGINT AUTO_INCREMENT PRIMARY KEY,
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    Name VARCHAR(100) NOT NULL,
    Email VARCHAR(150) UNIQUE NOT NULL,
    Password VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE badge (
    BadgeID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(100) NOT NULL,
    Description TEXT,
    ImageURL VARCHAR(512) NULL
) ENGINE=InnoDB;

CREATE TABLE userbadge (
    UserID BIGINT,
    BadgeID INT,
    PRIMARY KEY (UserID, BadgeID),
<<<<<<< HEAD
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (BadgeID) REFERENCES Badge(BadgeID) ON DELETE CASCADE
=======
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (BadgeID) REFERENCES badge(BadgeID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE club (
    ClubID INT AUTO_INCREMENT PRIMARY KEY,
    Name VARCHAR(150) NOT NULL,
    Description TEXT,
    ImageURL VARCHAR(512) NULL,
    Status ENUM('active','pending','deleted') DEFAULT 'active'
) ENGINE=InnoDB;

CREATE TABLE userclub (
    UserID BIGINT,
    ClubID INT,
    Status ENUM('member','organiser','pendingorganiser') DEFAULT 'member',
    PRIMARY KEY (UserID, ClubID),
<<<<<<< HEAD
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES Club(ClubID) ON DELETE CASCADE
=======
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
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
    ImageURL VARCHAR(512) NULL,
<<<<<<< HEAD
    FOREIGN KEY (Organiser) REFERENCES Users(UserID) ON DELETE CASCADE
=======
    FOREIGN KEY (Organiser) REFERENCES users(UserID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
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
<<<<<<< HEAD
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    CONSTRAINT unique_user_event UNIQUE (UserID, EventID)
=======
    Quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;

-- ----------------------
-- Tag system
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
<<<<<<< HEAD
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES Tag(TagID) ON DELETE CASCADE
=======
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (TagID) REFERENCES tag(TagID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE feedback (
    FeedbackID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT,
    UserID BIGINT,
    Rating INT CHECK (Rating BETWEEN 1 AND 5),
    Comment TEXT,
<<<<<<< HEAD
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE
=======
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;

CREATE TABLE image (
    ImageID INT AUTO_INCREMENT PRIMARY KEY,
    EventID INT,
    Image LONGBLOB,
    Status ENUM('visible','hidden','removed') DEFAULT 'visible',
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
<<<<<<< HEAD
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES Club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (AdminID) REFERENCES Admins(AdminID) ON DELETE SET NULL,
    FOREIGN KEY (EventID) REFERENCES Event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (CommentID) REFERENCES Feedback(FeedbackID) ON DELETE CASCADE,
    FOREIGN KEY (ImageID) REFERENCES Image(ImageID) ON DELETE CASCADE
=======
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE,
    FOREIGN KEY (ClubID) REFERENCES club(ClubID) ON DELETE CASCADE,
    FOREIGN KEY (AdminID) REFERENCES admin(AdminID) ON DELETE SET NULL,
    FOREIGN KEY (EventID) REFERENCES event(EventID) ON DELETE CASCADE,
    FOREIGN KEY (CommentID) REFERENCES feedback(FeedbackID) ON DELETE CASCADE,
    FOREIGN KEY (ImageID) REFERENCES image(ImageID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE notification (
    NotificationID INT AUTO_INCREMENT PRIMARY KEY,
    Type VARCHAR(50),
    Status ENUM('visible','acknowledged','revoked') DEFAULT 'visible',
    Message TEXT,
<<<<<<< HEAD
    UserID INT,
    FOREIGN KEY (UserID) REFERENCES Users(UserID) ON DELETE CASCADE
=======
    UserID BIGINT,
    FOREIGN KEY (UserID) REFERENCES users(UserID) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
) ENGINE=InnoDB;
