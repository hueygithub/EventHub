# EventHub Docker Setup - Simple Guide

This guide shows you how to run EventHub using Docker. Perfect for second-year software engineering students!

## What is Docker?

Docker lets you run applications in containers - think of them as lightweight virtual machines that include everything your app needs to run.

## What You Need

- Docker Desktop installed on your computer
- That's it! No need to install Java or MySQL separately.

## Quick Start (3 Steps)

### Step 1: Build Everything
```bash
make build
```
This command:
- Uses multi-stage Docker build to compile your Spring Boot app
- Creates an optimized Docker image for your webapp

### Step 2: Start the Services
```bash
make start
```
This starts:
- MySQL database (on port 3307)
- Your Spring Boot webapp (on port 8080)

### Step 3: Open Your Browser
Go to: 
- **EventHub App**: http://localhost:8080
- **Database Manager**: http://localhost:9000 (Adminer)

## Other Useful Commands

```bash
# See what's running
make logs

# Stop everything
make stop

# Clean up everything (removes all data)
make clean
```

## What Happens Behind the Scenes?

1. **MySQL Database**: Stores all your data (users, events, clubs, etc.)
2. **Spring Boot App**: Your web application that serves the website
3. **Adminer**: Web-based database management tool
4. **Health Checks**: Ensure services are ready before starting dependent services
5. **Multi-Stage Build**: Optimized Docker image creation
6. **Docker**: Makes sure all services can talk to each other

## Health Checks

The setup includes health checks to ensure services start in the correct order:

- **MySQL**: Checks database connectivity with `mysqladmin ping`
- **Spring Boot**: Checks web application with HTTP request to `/`
- **Dependencies**: Webapp waits for database to be healthy before starting

## Multi-Stage Build

The Dockerfile uses a multi-stage build process:

- **Builder Stage**: Compiles your Spring Boot app using Maven
- **Runner Stage**: Creates a lightweight runtime image with just the JAR file
- **Benefits**: Smaller final image, faster startup, better security

## Using Adminer (Database Manager)

Adminer gives you a web interface to explore your database:

1. **Go to**: http://localhost:9000
2. **Login with**:
   - **System**: MySQL
   - **Server**: mysqldb
   - **Username**: user
   - **Password**: user
   - **Database**: eventhub

3. **Explore your data**:
   - View tables: `users`, `club`, `event`, `rsvp`, etc.
   - Run SQL queries
   - Add/edit data
   - Debug your application

## Troubleshooting

### "Port already in use" Error
If you get this error, something else is using port 8080 or 3307:
```bash
# Stop everything first
make stop

# Then try again
make start
```

### "Can't connect to database" Error
Wait a bit longer - the database takes time to start up. Try:
```bash
make logs
```
Look for "MySQL is ready" messages.

### App Won't Start
Check the logs:
```bash
make logs
```
Look for error messages in red.

## Files Explained

- **Dockerfile**: Instructions for building your app's container
- **docker-compose.yml**: Tells Docker how to run both services together
- **Makefile**: Simple commands to manage everything

## How It Works

1. Docker reads the `Dockerfile` to build your Spring Boot app
2. Docker Compose reads `docker-compose.yml` to start both services
3. Your webapp connects to the MySQL database automatically
4. Everything runs in isolated containers

## Next Steps

Once you have it running:
1. Try creating a user account
2. Create a club
3. Add an event
4. Test the features!

## Need Help?

- Check the logs: `make logs`
- Restart everything: `make stop` then `make start`
- Clean slate: `make clean` then `make build` then `make start`
