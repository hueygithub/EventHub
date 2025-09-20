# Software Engineering Process & Tools (COSC2299) — Major Project Installation Guide

---

### Introduction & Purpose

The EventHub platform will enable RMIT clubs to publish and promote their events to students in real time, with seamless integration to locations across campus. It offers a wide range of features designed to make events that interest students easy to find.

EventHub places a strong emphasis on compliance and safety. It includes built-in features to ensure events follow RMIT policies, support a safe and inclusive environment, and protects student data. The platform also provides role-based access for students, club leaders, and staff, ensuring each group has the appropriate level of functionality and oversight.

The platform is intended to grow with the needs of RMIT. It will serve as a foundation for future enhancements such as analytics for event engagement, integration with other campus systems, and improved accessibility. With that being said, it is important to note that this application serves as a **minimum viable product** and is not intended to be the finalized version which will be deployed for general access by all students and staff.

### Installation Prerequisites

1. Install and run Docker, please follow the installation steps for your operating system here: [Docker Installation Guide](https://www.docker.com/get-started/)
2. _(Optional but recommended)_ MySQL is already included in the Docker setup. You don’t need to install it locally unless you want to connect outside of Docker for testing purposes. To install mysql, please follow the installation steps for your operating system here: [MySQL Installation Guide](https://dev.mysql.com/doc/mysql-installation-excerpt/5.7/en/)

### Running the Application

1. Clone the GitHub repository to your local computer and open the project on your preferred Integrated Development Environment (IDE). [GitHub Repository](https://github.com/cosc2299-2025/team-project-group-p03-06)
2. Open your terminal and ensure you are in the root directory.
3. In your terminal, run the following:

- If on mac/linux `make`
- If on windows, first run `choco install make` then run `make`
  
  This will start Docker services (database and dependencies), wait until the database is healthy, and finally launch the Spring Boot application.

### Useful Makefile Commands

- make help — View all commands.
- make — Start everything (DB + app).
- make stop — Stop the Docker containers (data remains).
- make down — Stop and remove containers and volumes (erases data).
- make logs — View live logs from Docker services.
- make clean — Remove Maven build artifacts.

---

### Development Using Github

When developing features for this application, you will have to create a feature branch for each task on the GitHub Board.

1. Access the GitHub Board here: [GitHub Board](https://github.com/orgs/cosc2299-2025/projects/81/views/7)
2. Create a branch for the feature you would like to work on via the GitHub Board.
3. Switch to your working branch by typing `git switch your-branch`.
4. Do your work and commit changes on this branch.
5. Periodically keep your branch up to date with remote main by running `git pull origin main` from within your branch.
6. When your feature is ready switch to your local main by typing `git switch main`.
7. Update your local main with changes from remote main by typing `git pull origin main`.
8. Switch to the working branch you were in by typing `git switch your-branch`.
9. In your branch, run `git pull origin main` to sync remote main into your branch.
10. Switch to your local main by typing `git switch main`.
11. Merge your working branch into main by typing `git merge your-branch`.
12. Finally, push your changes to remote main by typing `git push origin main`.
    Credit: [GeeksforGeeks How to Merge a Git Branch into Master](https://www.geeksforgeeks.org/git/how-to-merge-a-git-branch-into-master/)
    **_Note: Use `git branch` to list your local branches. If you don’t see the branch from GitHub, run `git fetch all` to pull all remote branches. Then run `git branch -r` to view them_**
