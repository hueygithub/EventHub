-- H2 schema for tests (MySQL mode). No database creation / USE here.

-- ----------------------
-- User-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `Users` (
    `UserID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(512) NOT NULL,
    `DOB` DATE,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `Admins` (
    `AdminID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `DOB` DATE,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS `Badge` (
    `BadgeID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `UserBadge` (
    `UserID` INT,
    `BadgeID` INT,
    PRIMARY KEY (`UserID`, `BadgeID`),
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`BadgeID`) REFERENCES `Badge`(`BadgeID`) ON DELETE CASCADE
);

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `Club` (
    `ClubID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(150) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `UserClub` (
    `UserID` INT,
    `ClubID` INT,
    `Status` VARCHAR(20) DEFAULT 'member',
    CHECK (`Status` IN ('member','organiser')),
    PRIMARY KEY (`UserID`, `ClubID`),
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`ClubID`) REFERENCES `Club`(`ClubID`) ON DELETE CASCADE
);

-- ----------------------
-- Event-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `Event` (
    `EventID` INT AUTO_INCREMENT PRIMARY KEY,
    `Organiser` INT NOT NULL,
    `Name` VARCHAR(200) NOT NULL,
    `Description` TEXT,
    `Date` DATETIME NOT NULL,
    `Location` VARCHAR(200),
    `Capacity` INT,
    `Price` DECIMAL(10,2) DEFAULT 0.00,
    `Status` VARCHAR(20) DEFAULT 'active',
    CHECK (`Status` IN ('active','cancelled','deleted')),
    `ImageURL` VARCHAR(512),
    FOREIGN KEY (`Organiser`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `ClubEvent` (
    `ClubID` INT,
    `EventID` INT,
    PRIMARY KEY (`ClubID`, `EventID`),
    FOREIGN KEY (`ClubID`) REFERENCES `Club`(`ClubID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `RSVP` (
    `RSVPID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `EventID` INT,
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE
);

-- ----------------------
-- Tag system
-- ----------------------
CREATE TABLE IF NOT EXISTS `Tag` (
    `TagID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS `EventTag` (
    `EventID` INT,
    `TagID` INT,
    PRIMARY KEY (`EventID`, `TagID`),
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `Tag`(`TagID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `UserTag` (
    `UserID` INT,
    `TagID` INT,
    PRIMARY KEY (`UserID`, `TagID`),
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `Tag`(`TagID`) ON DELETE CASCADE
);

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE IF NOT EXISTS `Feedback` (
    `FeedbackID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `UserID` INT,
    `Rating` INT,
    CHECK (`Rating` BETWEEN 1 AND 5),
    `Comment` TEXT,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `Image` (
    `ImageID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `Image` BLOB,
    `Status` VARCHAR(10) DEFAULT 'visible',
    CHECK (`Status` IN ('visible','hidden','removed')),
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `Report` (
    `ReportID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `AdminID` INT,
    `EventID` INT,
    `CommentID` INT,
    `ImageID` INT,
    `Reason` TEXT,
    `Status` VARCHAR(10) DEFAULT 'pending',
    CHECK (`Status` IN ('pending','approved','rejected')),
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`AdminID`) REFERENCES `Admins`(`AdminID`) ON DELETE SET NULL,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`CommentID`) REFERENCES `Feedback`(`FeedbackID`) ON DELETE CASCADE,
    FOREIGN KEY (`ImageID`) REFERENCES `Image`(`ImageID`) ON DELETE CASCADE
);

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE IF NOT EXISTS `Notification` (
    `NotificationID` INT AUTO_INCREMENT PRIMARY KEY,
    `Type` VARCHAR(50),
    `Message` TEXT,
    `UserID` INT,
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
);
