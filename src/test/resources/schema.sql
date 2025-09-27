

-- H2 schema for tests (MySQL mode). No database creation / USE here.

-- ----------------------
-- User-related tables
-- ----------------------
<<<<<<< HEAD
CREATE TABLE IF NOT EXISTS `Users` (
=======
CREATE TABLE IF NOT EXISTS `users` (
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    `UserID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(512) NOT NULL,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL,
    `ImageURL` VARCHAR(512)
);

<<<<<<< HEAD
CREATE TABLE IF NOT EXISTS `Admins` (
=======
CREATE TABLE IF NOT EXISTS `admin` (
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
    `AdminID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS `badge` (
    `BadgeID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `userbadge` (
    `UserID` INT,
    `BadgeID` INT,
    PRIMARY KEY (`UserID`, `BadgeID`),
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`BadgeID`) REFERENCES `Badge`(`BadgeID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`BadgeID`) REFERENCES `badge`(`BadgeID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `club` (
    `ClubID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(150) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `userclub` (
    `UserID` INT,
    `ClubID` INT,
    `Status` VARCHAR(20) DEFAULT 'member',
    CHECK (`Status` IN ('member','organiser')),
    PRIMARY KEY (`UserID`, `ClubID`),
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`ClubID`) REFERENCES `Club`(`ClubID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`ClubID`) REFERENCES `club`(`ClubID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

-- ----------------------
-- Event-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `event` (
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
<<<<<<< HEAD
    FOREIGN KEY (`Organiser`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`Organiser`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

CREATE TABLE IF NOT EXISTS `clubevent` (
    `ClubID` INT,
    `EventID` INT,
    PRIMARY KEY (`ClubID`, `EventID`),
    FOREIGN KEY (`ClubID`) REFERENCES `club`(`ClubID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `rsvp` (
    `RSVPID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `EventID` INT,
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE
=======
    `Quantity` INT NOT NULL DEFAULT 1,
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

-- ----------------------
-- Tag system
-- ----------------------
CREATE TABLE IF NOT EXISTS `tag` (
    `TagID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS `eventtag` (
    `EventID` INT,
    `TagID` INT,
    PRIMARY KEY (`EventID`, `TagID`),
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `tag`(`TagID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `usertag` (
    `UserID` INT,
    `TagID` INT,
    PRIMARY KEY (`UserID`, `TagID`),
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `Tag`(`TagID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `tag`(`TagID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE IF NOT EXISTS `feedback` (
    `FeedbackID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `UserID` INT,
    `Rating` INT,
    CHECK (`Rating` BETWEEN 1 AND 5),
    `Comment` TEXT,
<<<<<<< HEAD
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

CREATE TABLE IF NOT EXISTS `image` (
    `ImageID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `Image` BLOB,
    `Status` VARCHAR(10) DEFAULT 'visible',
    CHECK (`Status` IN ('visible','hidden','removed')),
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `report` (
    `ReportID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `AdminID` INT,
    `EventID` INT,
    `ClubID` INT,
    `CommentID` INT,
    `ImageID` INT,
    `Reason` TEXT,
    `Status` VARCHAR(10) DEFAULT 'pending',
    CHECK (`Status` IN ('pending','approved','rejected')),
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`ClubID`) REFERENCES `club`(`ClubID`) ON DELETE CASCADE,
    FOREIGN KEY (`AdminID`) REFERENCES `admin`(`AdminID`) ON DELETE SET NULL,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`CommentID`) REFERENCES `feedback`(`FeedbackID`) ON DELETE CASCADE,
    FOREIGN KEY (`ImageID`) REFERENCES `image`(`ImageID`) ON DELETE CASCADE
);

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE IF NOT EXISTS `notification` (
    `NotificationID` INT AUTO_INCREMENT PRIMARY KEY,
    `Type` VARCHAR(50),
    `Status` VARCHAR(15) DEFAULT 'visible',
    `Message` TEXT,
    `UserID` INT,
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
);

-- ----------------------
-- User-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `users` (
    `UserID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(512) NOT NULL,
    `DOB` DATE,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `admin` (
    `AdminID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `Email` VARCHAR(150) UNIQUE NOT NULL,
    `Password` VARCHAR(255) NOT NULL
);

CREATE TABLE IF NOT EXISTS `badge` (
    `BadgeID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `userbadge` (
    `UserID` INT,
    `BadgeID` INT,
    PRIMARY KEY (`UserID`, `BadgeID`),
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`BadgeID`) REFERENCES `badge`(`BadgeID`) ON DELETE CASCADE
);

-- ----------------------
-- Club-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `club` (
    `ClubID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(150) NOT NULL,
    `Description` TEXT,
    `ImageURL` VARCHAR(512)
);

CREATE TABLE IF NOT EXISTS `userclub` (
    `UserID` INT,
    `ClubID` INT,
    `Status` VARCHAR(20) DEFAULT 'member',
    CHECK (`Status` IN ('member','organiser')),
    PRIMARY KEY (`UserID`, `ClubID`),
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`ClubID`) REFERENCES `club`(`ClubID`) ON DELETE CASCADE
);

-- ----------------------
-- Event-related tables
-- ----------------------
CREATE TABLE IF NOT EXISTS `event` (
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
    FOREIGN KEY (`Organiser`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `clubevent` (
    `ClubID` INT,
    `EventID` INT,
    PRIMARY KEY (`ClubID`, `EventID`),
    FOREIGN KEY (`ClubID`) REFERENCES `club`(`ClubID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `rsvp` (
    `RSVPID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `EventID` INT,
    `Quantity` INT NOT NULL DEFAULT 1,
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
);

-- ----------------------
-- Tag system
-- ----------------------
CREATE TABLE IF NOT EXISTS `tag` (
    `TagID` INT AUTO_INCREMENT PRIMARY KEY,
    `Name` VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS `eventtag` (
    `EventID` INT,
    `TagID` INT,
    PRIMARY KEY (`EventID`, `TagID`),
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `tag`(`TagID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `usertag` (
    `UserID` INT,
    `TagID` INT,
    PRIMARY KEY (`UserID`, `TagID`),
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`TagID`) REFERENCES `tag`(`TagID`) ON DELETE CASCADE
);

-- ----------------------
-- Feedback / Reports
-- ----------------------
CREATE TABLE IF NOT EXISTS `feedback` (
    `FeedbackID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `UserID` INT,
    `Rating` INT,
    CHECK (`Rating` BETWEEN 1 AND 5),
    `Comment` TEXT,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `image` (
    `ImageID` INT AUTO_INCREMENT PRIMARY KEY,
    `EventID` INT,
    `Image` BLOB,
    `Status` VARCHAR(10) DEFAULT 'visible',
    CHECK (`Status` IN ('visible','hidden','removed')),
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS `report` (
    `ReportID` INT AUTO_INCREMENT PRIMARY KEY,
    `UserID` INT,
    `AdminID` INT,
    `EventID` INT,
    `CommentID` INT,
    `ImageID` INT,
    `Reason` TEXT,
    `Status` VARCHAR(10) DEFAULT 'pending',
    CHECK (`Status` IN ('pending','approved','rejected')),
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`AdminID`) REFERENCES `Admins`(`AdminID`) ON DELETE SET NULL,
    FOREIGN KEY (`EventID`) REFERENCES `Event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`CommentID`) REFERENCES `Feedback`(`FeedbackID`) ON DELETE CASCADE,
    FOREIGN KEY (`ImageID`) REFERENCES `Image`(`ImageID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE,
    FOREIGN KEY (`AdminID`) REFERENCES `admin`(`AdminID`) ON DELETE SET NULL,
    FOREIGN KEY (`EventID`) REFERENCES `event`(`EventID`) ON DELETE CASCADE,
    FOREIGN KEY (`CommentID`) REFERENCES `feedback`(`FeedbackID`) ON DELETE CASCADE,
    FOREIGN KEY (`ImageID`) REFERENCES `image`(`ImageID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);

-- ----------------------
-- Notifications
-- ----------------------
CREATE TABLE IF NOT EXISTS `notification` (
    `NotificationID` INT AUTO_INCREMENT PRIMARY KEY,
    `Type` VARCHAR(50),
    `Status` VARCHAR(15) DEFAULT 'visible',
    `Message` TEXT,
    `UserID` INT,
<<<<<<< HEAD
    FOREIGN KEY (`UserID`) REFERENCES `Users`(`UserID`) ON DELETE CASCADE
=======
    FOREIGN KEY (`UserID`) REFERENCES `users`(`UserID`) ON DELETE CASCADE
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
);
