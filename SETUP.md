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

1. Clone the GitHub repository and open it in your IDE. [GitHub Repository](https://github.com/cosc2299-2025/team-project-group-p03-06)
2. From the project root, run:

- macOS / Linux: `make`
- Windows: install make first (`choco install make`), then `make`

What `make` now does (default target `up-open`):

1. Builds the Docker image for the web app (if not already built).
2. Starts all required services (MySQL, Adminer, DEV app, PROD app) in detached mode via Docker Compose.
3. Waits for the services to become available:
   - DEV app: [http://localhost:8081](http://localhost:8081)
   - PROD app: [http://localhost:8082](http://localhost:8082)
   - Adminer: [http://localhost:9000](http://localhost:9000)
4. Opens the URLs in your default browser.

When it finishes successfully you can immediately use the site at http://localhost:8080 and the adminer console at http://localhost:9000.

### Accessing the Database Adminer Console

Adminer is included for inspecting the MySQL database.

Open: http://localhost:9000/

Login fields:

| Field    | Value    |
| -------- | -------- |
| System   | MySQL    |
| Server   | mysqldb  |
| Username | user     |
| Password | user     |
| Database | eventhub |

If the database name field is optional you can leave it blank and select later, but supplying `eventhub` connects directly to the schema.

### Updated Makefile Commands

The Makefile has been updated to include the following commands:

| Command                | What it does                                                                                |
| ---------------------- | ------------------------------------------------------------------------------------------- |
| make (or make up-open) | Build image, start services (DB, Adminer, DEV, PROD), wait for readiness, open browser tabs |
| make build             | Build / rebuild the web app Docker image only                                               |
| make start-dev         | Start the DEV stack (DB, Adminer, DEV app), wait for readiness, open browser tabs           |
| make start-prod        | Start the PROD stack (DB, Adminer, PROD app), wait for readiness, open browser tabs         |
| make stop              | Stop containers but keep them and volumes (data preserved)                                  |
| make down              | Full teardown: containers, network, volumes, then prune dangling Docker artifacts           |
| make logs              | Follow combined Docker Compose logs                                                         |
| make wait-url          | Wait for a specific URL to become available (used internally)                               |
| make open-dev          | Open the DEV app URL in the browser                                                         |
| make open-prod         | Open the PROD app URL in the browser                                                        |
| make open-adminer      | Open the Adminer URL in the browser                                                         |
| make run-local         | Run the app locally with the DEV profile, using the Dockerized database                     |
| make run-docker        | Start all services using Docker and open the URLs                                           |

### Updated Default Behavior

Running `make` (or `make up-open`) now performs the following steps:

1. Builds the Docker image for the web app (if not already built).
2. Starts all required services (MySQL, Adminer, DEV app, PROD app) in detached mode via Docker Compose.
3. Waits for the services to become available:
   - DEV app: [http://localhost:8081](http://localhost:8081)
   - PROD app: [http://localhost:8082](http://localhost:8082)
   - Adminer: [http://localhost:9000](http://localhost:9000)
4. Opens the URLs in your default browser.

### Notes on Service Readiness

- The Makefile includes health checks to ensure services are ready before proceeding. For example, it waits for the database to respond before starting the apps.
- If a service fails to start within the timeout period, a warning will be displayed.

### Useful Makefile Commands

| Command                | What it does                                                                      |
| ---------------------- | --------------------------------------------------------------------------------- |
| make (or make up-open) | Build image, start services, wait for readiness, open browser tabs                |
| make build             | Build / rebuild the web app Docker image only                                     |
| make start             | Start (or recreate) services without waiting/opening                              |
| make stop              | Stop containers but keep them and volumes (data preserved)                        |
| make down              | Full teardown: containers, network, volumes, then prune dangling Docker artifacts |
| make logs              | Follow combined Docker Compose logs                                               |
| make wait              | Just run the readiness polling (useful after manual start)                        |
| make open              | Open the app and Adminer URLs without restarting anything                         |
| make help              | Show Makefile help summary                                                        |

Note: `make down` is destructive (removes volumes & prunes). Use `make stop` if you intend to restart quickly with existing data.

---

### Development Using GitHub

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
