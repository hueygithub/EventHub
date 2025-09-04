
-- ======= RESET & SEED: eventhub =======
-- Assumes schema already exists exactly as you posted.

-- 0) Use database
CREATE DATABASE IF NOT EXISTS eventhub;
USE eventhub;

-- 1) Clear all tables (keep schema)
SET FOREIGN_KEY_CHECKS = 0;

TRUNCATE TABLE `Notification`;
TRUNCATE TABLE `Report`;
TRUNCATE TABLE `Image`;
TRUNCATE TABLE `Feedback`;
TRUNCATE TABLE `UserTag`;
TRUNCATE TABLE `EventTag`;
TRUNCATE TABLE `Tag`;
TRUNCATE TABLE `RSVP`;
TRUNCATE TABLE `ClubEvent`;
TRUNCATE TABLE `Event`;
TRUNCATE TABLE `UserClub`;
TRUNCATE TABLE `Club`;
TRUNCATE TABLE `UserBadge`;
TRUNCATE TABLE `Badge`;
TRUNCATE TABLE `Admin`;
TRUNCATE TABLE `User`;

SET FOREIGN_KEY_CHECKS = 1;

-- 2) Seed base tables

-- Users (6 demo users, with images)
INSERT INTO `User` (`UserID`, `Name`, `DOB`, `Email`, `Password`, `ImageUrl`) VALUES
(1,'Alya Neem',     '2001-04-11','alya@example.com',   '$2a$10$demoHashA','https://images.pexels.com/photos/415829/pexels-photo-415829.jpeg?auto=compress&cs=tinysrgb&w=400'),
(2,'Samir Patel',   '2000-09-22','samir@example.com',  '$2a$10$demoHashB','https://images.pexels.com/photos/2379005/pexels-photo-2379005.jpeg?auto=compress&cs=tinysrgb&w=400'),
(3,'Jade Lee',      '1999-12-02','jade@example.com',   '$2a$10$demoHashC','https://images.pexels.com/photos/774909/pexels-photo-774909.jpeg?auto=compress&cs=tinysrgb&w=400'),
(4,'Marcus Chen',   '2002-01-17','marcus@example.com', '$2a$10$demoHashD','https://images.pexels.com/photos/614810/pexels-photo-614810.jpeg?auto=compress&cs=tinysrgb&w=400'),
(5,'Ivy Gomez',     '2001-06-03','ivy@example.com',    '$2a$10$demoHashE','https://images.pexels.com/photos/1181686/pexels-photo-1181686.jpeg?auto=compress&cs=tinysrgb&w=400'),
(6,'Tom Okafor',    '1998-10-29','tom@example.com',    '$2a$10$demoHashF','https://images.pexels.com/photos/771742/pexels-photo-771742.jpeg?auto=compress&cs=tinysrgb&w=400');

-- Admins
INSERT INTO `Admin` (`AdminID`,`Name`,`DOB`,`Email`,`Password`) VALUES
(1,'Admin One','1990-05-10','admin1@eventhub.test','$2a$10$adminHash1'),
(2,'Admin Two','1988-07-20','admin2@eventhub.test','$2a$10$adminHash2');

-- Badges
INSERT INTO `Badge` (`BadgeID`,`Name`,`Description`) VALUES
(1,'Super Host','Hosted 10+ successful events'),
(2,'Top Reviewer','Left 20+ helpful reviews'),
(3,'Early Bird','Attends events early and often');

-- Users ↔ Badges
INSERT INTO `UserBadge` (`UserID`,`BadgeID`) VALUES
(1,1),(2,3),(3,2);

-- Clubs (3 demo clubs)
INSERT INTO `Club` (`ClubID`,`Name`,`ImageUrl`,`Description`) VALUES
(1,'RMIT Tech Club',
 'https://images.pexels.com/photos/3861964/pexels-photo-3861964.jpeg?auto=compress&cs=tinysrgb&w=400',
 'Weekly tech talks, hack nights, and project demos.'),
(2,'Global Food Society',
 'https://images.pexels.com/photos/3186654/pexels-photo-3186654.jpeg?auto=compress&cs=tinysrgb&w=400',
 'Sharing dishes from around the world, open to all students.'),
(3,'Campus Film Collective',
 'https://images.pexels.com/photos/7991377/pexels-photo-7991377.jpeg?auto=compress&cs=tinysrgb&w=400',
 'Screenings, discussions, and student-made short films.');

-- Users ↔ Clubs
INSERT INTO `UserClub` (`UserID`,`ClubID`,`Status`) VALUES
(1,1,'organiser'),
(2,1,'member'),
(3,2,'organiser'),
(4,2,'member'),
(5,3,'organiser'),
(6,3,'member');

-- Events (5 demo events; Organiser references a User)
-- Dates are in the near future relative to 2025-09-01
INSERT INTO `Event`
(`EventID`,`Organiser`,`Name`,`Description`,`Date`,`Location`,`Capacity`,`Price`,`Status`,`ImageUrl`) VALUES
(1,1,'RUSU End of Semester Party','Celebrate the end of semester with live music and food.',
 '2025-09-12 19:00:00','Alumni Courtyard, Melbourne',400,0.00,'active',
 'https://images.pexels.com/photos/5156622/pexels-photo-5156622.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(2,1,'Trivia Night','Campus-wide trivia with prizes for top teams.',
 '2025-09-18 18:30:00','Building 80, Level 2',120,5.00,'active',
 'https://images.pexels.com/photos/8111352/pexels-photo-8111352.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(3,1,'Hackathon Kickoff','24-hour student hackathon. Teams welcome.',
 '2025-10-03 18:00:00','Innovation Hub',200,0.00,'active',
 'https://images.pexels.com/photos/5324853/pexels-photo-5324853.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(4,3,'Cultural Food Fest','Taste dishes from student clubs around the world.',
 '2025-10-10 12:00:00','Main Lawn',800,2.00,'active',
 'https://images.pexels.com/photos/28459396/pexels-photo-28459396.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(5,5,'Outdoor Movie Night','Bring a blanket. Popcorn provided.',
 '2025-10-17 19:30:00','Sports Field',500,0.00,'active',
 'https://images.pexels.com/photos/26368151/pexels-photo-26368151.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop');

-- Clubs ↔ Events
INSERT INTO `ClubEvent` (`ClubID`,`EventID`) VALUES
(1,1),(1,3),(2,4),(3,5),(1,2);

-- RSVPs
INSERT INTO `RSVP` (`RSVPID`,`UserID`,`EventID`) VALUES
(1,2,1),
(2,3,1),
(3,4,2),
(4,1,3),
(5,5,4),
(6,6,5);

-- Tags
INSERT INTO `Tag` (`TagID`,`Name`) VALUES
(1,'Music'),
(2,'Tech'),
(3,'Food'),
(4,'Sports'),
(5,'Culture'),
(6,'Film');

-- Events ↔ Tags
INSERT INTO `EventTag` (`EventID`,`TagID`) VALUES
(1,1),(1,5),
(2,1),
(3,2),
(4,3),(4,5),
(5,6);

-- Users ↔ Tags (interests)
INSERT INTO `UserTag` (`UserID`,`TagID`) VALUES
(1,2),(1,6),
(2,1),
(3,3),
(4,2),(4,4),
(5,6),
(6,5);

-- Feedback (ratings/comments)
INSERT INTO `Feedback` (`FeedbackID`,`EventID`,`UserID`,`Rating`,`Comment`) VALUES
(1,1,2,5,'Amazing vibes and great music!'),
(2,2,4,4,'Fun questions. Could use more snacks.'),
(3,3,1,5,'Loved the energy and teamwork.'),
(4,4,5,4,'So many delicious options!'),
(5,5,6,5,'Great movie and setup.');

-- Images (link to events; LONGBLOB left NULL for simplicity)
INSERT INTO `Image` (`ImageID`,`EventID`,`Image`,`Status`) VALUES
(1,1,NULL,'visible'),
(2,3,NULL,'visible'),
(3,5,NULL,'visible');

-- Reports (tie to user/admin/event/feedback/image)
INSERT INTO `Report`
(`ReportID`,`UserID`,`AdminID`,`EventID`,`CommentID`,`ImageID`,`Reason`,`Status`) VALUES
(1,3,1,1,1,1,'Inappropriate comment spotted','pending'),
(2,6,2,2,2,2,'Possible misleading info','approved');

-- Notifications
INSERT INTO `Notification` (`NotificationID`,`Type`,`Message`,`UserID`) VALUES
(1,'reminder','Your event starts in 24 hours',2),
(2,'update','New comment on your event',1),
(3,'promo','New events added this week!',3);

