-- ======= RESET & SEED: eventhub =======
-- Assumes schema already exists exactly as you posted.

-- 0) Use database
CREATE DATABASE IF NOT EXISTS eventhub;
USE eventhub;

-- 1) Clear all tables (keep schema)
SET FOREIGN_KEY_CHECKS = 0;

<<<<<<< HEAD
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
TRUNCATE TABLE `Admins`;
TRUNCATE TABLE `Users`;
=======
TRUNCATE TABLE `notification`;
TRUNCATE TABLE `report`;
TRUNCATE TABLE `image`;
TRUNCATE TABLE `feedback`;
TRUNCATE TABLE `usertag`;
TRUNCATE TABLE `eventtag`;
TRUNCATE TABLE `tag`;
TRUNCATE TABLE `rsvp`;
TRUNCATE TABLE `clubevent`;
TRUNCATE TABLE `event`;
TRUNCATE TABLE `userclub`;
TRUNCATE TABLE `club`;
TRUNCATE TABLE `userbadge`;
TRUNCATE TABLE `badge`;
TRUNCATE TABLE `admin`;
TRUNCATE TABLE `users`;
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

SET FOREIGN_KEY_CHECKS = 1;

-- 2) Seed base tables

-- Users
<<<<<<< HEAD
INSERT INTO `Users` (`Name`, `Email`, `Password`, `ImageURL`) VALUES
=======
INSERT INTO `users` (`Name`, `Email`, `Password`, `ImageURL`) VALUES
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45
('Alya Neem',     'alya@example.com',   '$2a$10$demoHashA','https://images.pexels.com/photos/415829/pexels-photo-415829.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Samir Patel',   'samir@example.com',  '$2a$10$demoHashB','https://images.pexels.com/photos/2379005/pexels-photo-2379005.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Jade Lee',      'jade@example.com',   '$2a$10$demoHashC','https://images.pexels.com/photos/774909/pexels-photo-774909.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Marcus Chen',   'marcus@example.com', '$2a$10$demoHashD','https://images.pexels.com/photos/614810/pexels-photo-614810.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Ivy Gomez',     'ivy@example.com',    '$2a$10$demoHashE','https://images.pexels.com/photos/1181686/pexels-photo-1181686.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Tom Okafor',    'tom@example.com',    '$2a$10$demoHashF','https://images.pexels.com/photos/771742/pexels-photo-771742.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Liam Parker',   'liam@example.com',   '$2a$10$demoHashG','https://images.pexels.com/photos/220453/pexels-photo-220453.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Sophia Tran',   'sophia@example.com', '$2a$10$demoHashH','https://images.pexels.com/photos/415829/pexels-photo-415829.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Ethan Wu',      'ethan@example.com',  '$2a$10$demoHashI','https://images.pexels.com/photos/2379005/pexels-photo-2379005.jpeg?auto=compress&cs=tinysrgb&w=400'),
('Mia Rodriguez','mia@example.com',     '$2a$10$demoHashJ','https://images.pexels.com/photos/774909/pexels-photo-774909.jpeg?auto=compress&cs=tinysrgb&w=400');

-- Admins
<<<<<<< HEAD
INSERT INTO `Admins` (`Name`,`Email`,`Password`) VALUES
('Admin One','admin1@eventhub.test','$2a$10$adminHash1'),
('Admin Two','admin2@eventhub.test','$2a$10$adminHash2');
=======
INSERT INTO `admin` (`Name`,`Email`,`Password`) VALUES
('Admin','admin@eventhub.com','{noop}admin');

>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

-- Badges
INSERT INTO `badge` (`Name`,`Description`) VALUES
('Super Host','Hosted 10+ successful events'),
('Top Reviewer','Left 20+ helpful reviews'),
('Early Bird','Attends events early and often');

-- Users ↔ Badges
<<<<<<< HEAD
INSERT INTO `UserBadge` (`UserID`,`BadgeID`) VALUES
(1,1),(1,2),(1,3),(2,3),(3,2);
=======
INSERT INTO `userbadge` (`UserID`,`BadgeID`) VALUES
(1,1),(2,3),(3,2);
>>>>>>> 867f1e4e82d7e56357b10fb4433624c919866d45

-- Clubs (15 random from CSV + RMIT Official Club)
INSERT INTO `club` (`Name`,`Description`) VALUES
('Aerospace Engineering Student Association','🌟 Welcome to AESA! 🚀 The team behind RMIT’s best aerospace events, industry nights, merch & socials.'),
('Afghan Students Association','Join us in celebrating the rich culture of Afghanistan through social events.'),
('Africans @ RMIT','Returning after a short hiatus. Sign up to help the club bounce back.'),
('AIESEC in RMIT','AIESEC is the world''s largest youth-led organization. Mission: achieve peace and human potential.'),
('ALP Labor Club','Run events to make friends and fight for a progressive Australia.'),
('Applied Chemistry & Environmental Science Society','Check out our events, merch, and memberships 🎉'),
('Asian Association','Check out our events, merch, and memberships 🎉'),
('Association of Chemical Engineering Students','ACEs: industry networking & casual social gatherings for Chemical Engineering students.'),
('Astronomy Society','Stargazing, astrophotography, movie nights, BBQs, trips in Victoria.'),
('AUJS RMIT','Your one-stop shop for all things Jewish! Free bagels every Tuesday.'),
('Bangladeshi Association','Check out our events, merch, and memberships 🎉'),
('Biomedical Engineering RMIT Student Society','Check out our events, merch, and memberships 🎉'),
('Biosciences Society','Fun science-based activities, industry exposure, and networking!'),
('Business Students Association','Empowering RMIT business students 📚 Events, industry, networking 🤝'),
('Car Club','Follow our Instagram and join Discord for event updates!'),
('RMIT Official Club','Official student club representing all campuses with events, networking & resources.');

-- Update club descriptions with new

UPDATE club SET Description = 'Take flight with AESA! Explore cutting-edge aerospace projects, industry insights, and student-led initiatives. Perfect for anyone passionate about planes, rockets, and the future of flight.'
WHERE Name = 'Aerospace Engineering Student Association';

UPDATE club SET Description = 'Celebrate Afghanistan’s rich culture with food, music, and community events. A welcoming space to share traditions, make friends, and stay connected to your heritage.'
WHERE Name = 'Afghan Students Association';

UPDATE club SET Description = 'A vibrant community bringing together students from across Africa. Join us for cultural nights, networking events, and socials that help you feel at home.'
WHERE Name = 'Africans @ RMIT';

UPDATE club SET Description = 'Part of the world’s largest youth-led organization. Develop leadership skills, connect globally, and contribute to meaningful projects that make an impact.'
WHERE Name = 'AIESEC in RMIT';

UPDATE club SET Description = 'Get involved with progressive politics at RMIT. Join discussions, campaigns, and events that fight for equality, fairness, and student voices.'
WHERE Name = 'ALP Labor Club';

UPDATE club SET Description = 'Dive deep into the world of chemistry and engineering. From lab work to industry talks, ACEC is your hub for science-driven exploration and career growth.'
WHERE Name = 'Applied Chemistry & Environmental Science Society';

UPDATE club SET Description = 'Bringing together students of Asian backgrounds and beyond. Celebrate festivals, cultural exchanges, and create a diverse, supportive community.'
WHERE Name = 'Asian Association';

UPDATE club SET Description = 'For students passionate about chemical engineering. Gain professional exposure, attend industry networking sessions, and sharpen your technical skills.'
WHERE Name = 'Association of Chemical Engineering Students';

UPDATE club SET Description = 'Look up and explore the cosmos with us! From stargazing nights to talks on astrophysics, this is the perfect club for dreamers and space lovers.'
WHERE Name = 'Astronomy Society';

UPDATE club SET Description = 'Your place for Jewish student life on campus. Enjoy social events, free bagels Tuesdays, and a warm, welcoming community that celebrates culture and tradition.'
WHERE Name = 'AUJS RMIT';

UPDATE club SET Description = 'A cultural home for Bangladeshi students. Share traditions, food, and celebrations while building strong friendships at RMIT.'
WHERE Name = 'Bangladeshi Association';

UPDATE club SET Description = 'Where medicine meets technology. Explore the latest innovations in healthcare, medical devices, and research that shapes the future of medicine.'
WHERE Name = 'Biomedical Engineering RMIT Student Society';

UPDATE club SET Description = 'From biology to biotechnology, dive into the life sciences with talks, workshops, and fun science-based events. Perfect for curious minds and future scientists.'
WHERE Name = 'Biosciences Society';

UPDATE club SET Description = 'Empowering the next generation of business leaders. Networking events, workshops, and socials that connect you with industry and peers.'
WHERE Name = 'Business Students Association';

UPDATE club SET Description = 'For car enthusiasts of all kinds—whether you love JDM, muscle, or EVs. Share your passion, join drives, and connect with a growing automotive community.'
WHERE Name = 'Car Club';

UPDATE club SET Description = 'The central hub for all RMIT students. Attend campus-wide events, network across faculties, and take advantage of exclusive opportunities and resources.'
WHERE Name = 'RMIT Official Club';

-- Users ↔ Clubs (ensure organisers of events have organiser status)
INSERT INTO `userclub` (`UserID`,`ClubID`,`Status`) VALUES
(1,1,'organiser'),(2,1,'member'),(3,2,'organiser'),(4,2,'member'),(5,3,'organiser'),(6,3,'member'),
(7,1,'member'),(7,2,'member'),(8,2,'member'),(9,3,'organiser'),(10,1,'member'),
-- RMIT Official Club
(1,16,'member'),(2,16,'member'),(3,16,'member'),(4,16,'member'),(5,16,'member');

-- Events (unchanged)
INSERT INTO `event`
(`Organiser`,`Name`,`Description`,`Date`,`Location`,`Capacity`,`Price`,`Status`,`ImageURL`) VALUES
(1,'RUSU End of Semester Party','Celebrate the end of semester with live music and food.','2025-09-12 19:00:00','Alumni Courtyard, Melbourne',400,0.00,'active','https://images.pexels.com/photos/5156622/pexels-photo-5156622.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(1,'Trivia Night','Campus-wide trivia with prizes for top teams.','2025-09-18 18:30:00','Building 80, Level 2',120,5.00,'active','https://images.pexels.com/photos/8111352/pexels-photo-8111352.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(1,'Hackathon Kickoff','24-hour student hackathon. Teams welcome.','2025-10-03 18:00:00','Innovation Hub',200,0.00,'active','https://images.pexels.com/photos/5324853/pexels-photo-5324853.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(3,'Cultural Food Fest','Taste dishes from student clubs around the world.','2025-10-10 12:00:00','Main Lawn',800,2.00,'active','https://images.pexels.com/photos/28459396/pexels-photo-28459396.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(5,'Outdoor Movie Night','Bring a blanket. Popcorn provided.','2025-10-17 19:30:00','Sports Field',500,0.00,'active','https://images.pexels.com/photos/26368151/pexels-photo-26368151.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(2,'Balibo (2009) – Special Screening + In-Conversation','Film screening with post-viewing discussion.','2025-09-03 18:00:00','Campus Theatre',100,0.00,'active','https://images.pexels.com/photos/277455/pexels-photo-277455.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(3,'Sustainable Fashion: Same Same, But Different','First-year fashion students remanufacture stock into sustainable garments.','2025-09-08 14:00:00','Design Studio, City',50,0.00,'active','https://images.pexels.com/photos/2983464/pexels-photo-2983464.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(3,'DIY Skincare Workshop','Make your own natural sugar or coffee scrubs.','2025-09-09 10:00:00','Sustainability Space, City',30,0.00,'active','https://images.pexels.com/photos/4145153/pexels-photo-4145153.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(4,'RMIT Games Day (Monthly)','Gaming tournament event by RMIT & Kanga Esports.','2025-10-05 12:00:00','Gaming Hub, City',100,0.00,'active','https://images.pexels.com/photos/4778611/pexels-photo-4778611.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(2,'RMIT Study Expo','Campus tour & career guidance expo for students.','2025-10-14 16:30:00','Megaflex, Building 8',200,0.00,'active','https://images.pexels.com/photos/3183197/pexels-photo-3183197.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(5,'City North Shared Futures Festival','Art installations, workshops, music, mixed-reality and more.','2025-10-03 17:00:00','Cardigan St, City North',500,0.00,'active','https://images.pexels.com/photos/1261728/pexels-photo-1261728.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop'),
(6,'Melbourne Fringe Opening Night Gala','Fringe festival opening showcase & performances.','2025-09-30 19:30:00','The Capitol, Melbourne',300,32.00,'active','https://images.pexels.com/photos/1549208/pexels-photo-1549208.jpeg?auto=compress&cs=tinysrgb&w=1200&h=675&fit=crop');

-- Clubs ↔ Events
INSERT INTO `clubevent` (`ClubID`,`EventID`) VALUES
(1,1),(1,3),(2,4),(3,5),(1,2),(16,6),(16,7),(16,8),(16,9),(16,10),(16,11),(16,12);

-- RSVPs
INSERT INTO `rsvp` (`UserID`,`EventID`) VALUES
(2,1),(3,1),(4,2),(1,3),(5,4),(6,5),(1,6),(3,6),(2,7),(5,7),(4,8),(6,9),(1,9),(3,10),(5,10),(2,11),(6,11),(4,12),(1,12),
(7,1),(7,2),(7,9),(7,10),
(8,4),(8,7),(8,11),
(9,3),(9,5),(9,8),
(10,2),(10,9),(10,12);

-- Tags
INSERT INTO `tag` (`Name`) VALUES
('Music'),('Tech'),('Food'),('Sports'),('Culture'),('Film'),('Social'),('Academic'),('Gaming'),('Business'),('Volunteering'),('Outdoors'),('Arts'),('Politics');

-- Event ↔ Tags
INSERT INTO `eventtag` (`EventID`,`TagID`) VALUES
(1,1),(1,5),
(2,1),
(3,2),
(4,3),(4,5),
(5,6),
(6,6),(6,7),
(7,13),(7,14),
(8,12),(8,11),
(9,9),(9,7),
(10,8),(10,10),
(11,5),(11,14),(11,7),
(12,13),(12,5);

-- Users ↔ Tags
INSERT INTO `usertag` (`UserID`,`TagID`) VALUES
(1,2),(1,6),
(2,1),
(3,3),
(4,2),(4,4),
(5,6),
(6,5),
(7,1),(7,2),(7,9),
(8,3),(8,5),(8,13),
(9,1),(9,6),(9,13),
(10,4),(10,7),(10,12);

-- Feedback
INSERT INTO `feedback` (`EventID`,`UserID`,`Rating`,`Comment`) VALUES
(1,2,5,'Amazing vibes and great music!'),
(2,4,4,'Fun questions. Could use more snacks.'),
(3,1,5,'Loved the energy and teamwork.'),
(4,5,4,'So many delicious options!'),
(5,6,5,'Great movie and setup.');

-- Images
INSERT INTO `image` (`EventID`,`Image`,`Status`) VALUES
(1,NULL,'visible'),
(3,NULL,'visible'),
(5,NULL,'visible');

-- Reports
INSERT INTO `report` (`UserID`,`AdminID`,`EventID`,`CommentID`,`ImageID`,`Reason`,`Status`) VALUES
(3,1,1,1,1,'Inappropriate comment spotted','pending'),
(6,2,2,2,2,'Possible misleading info','approved');

-- Notifications
INSERT INTO `notification` (`Type`,`Message`,`UserID`) VALUES
('reminder','Your event starts in 24 hours',2),
('update','New comment on your event',1),
('promo','New events added this week!',3);

-- -- Load clubs from CSV 
LOAD DATA LOCAL INFILE 'clubs.csv'
REPLACE
INTO TABLE club
CHARACTER SET utf8mb4
FIELDS TERMINATED BY ',' ENCLOSED BY '"'
LINES TERMINATED BY '\r\n'
IGNORE 1 LINES
(@Name,@Description)
-- (@Name,@ImageURL,@Description)
SET
  Name        = LEFT(TRIM(BOTH '\r' FROM @Name), 200),
  -- ImageURL    = NULLIF(TRIM(BOTH '\r' FROM @ImageURL),''),
  ImageUrl    = NULL,
  Description = NULLIF(TRIM(BOTH '\r' FROM @Description),'');