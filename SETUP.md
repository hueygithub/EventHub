# Software Engineering Process & Tools (COSC2299) — Major Project Installation Guide

---

### Introduction & Purpose

The EventHub platform will enable RMIT clubs to publish and promote their events to students in real time, with seamless integration to locations across campus. It offers a wide range of features designed to make events that interest students easy to find.

EventHub places a strong emphasis on compliance and safety. It includes built-in features to ensure events follow RMIT policies, support a safe and inclusive environment, and protects student data. The platform also provides role-based access for students, club leaders, and staff, ensuring each group has the appropriate level of functionality and oversight.

The platform is intended to grow with the needs of RMIT. It will serve as a foundation for future enhancements such as analytics for event engagement, integration with other campus systems, and improved accessibility. With that being said, it is important to note that this application serves as a **minimum viable product** and is not intended to be the finalized version which will be deployed for general access by all students and staff.

### Installation Prerequisites

1. Install and run Docker, please follow the installation steps for your operating system here: [Docker Installation Guide](https://www.docker.com/get-started/)
2. _(Optional but recommended)_ MySQL is already included in the Docker setup. You don’t need to install it locally unless you want to connect outside of Docker for testing purposes. To install mysql, please follow the installation steps for your operating system here: [MySQL Installation Guide](https://dev.mysql.com/doc/mysql-installation-excerpt/5.7/en/)
3. Python 3.10+ and ~6–8 GB RAM (recommended) for the AI models that will be running.

### Running the Application & AI Models

1. Clone the GitHub repository and open it in your IDE. [GitHub Repository](https://github.com/cosc2299-2025/team-project-group-p03-06)
2. From the project root, you can either:

   - Use Docker Compose directly:

     ```bash
     docker compose down -v
     docker compose up --build
     ```

   - Or use the Makefile for convenience:
     ```bash
     make
     ```

What `make` does:

1. Builds the Docker image for the web app (if not already built).
2. Starts all required services (MySQL, Adminer, and the web app) in detached mode via Docker Compose.
3. Waits for the services to become available:
   - Web App: [http://localhost:8080](http://localhost:8080)
   - Adminer: [http://localhost:9000](http://localhost:9000)
4. Opens the URLs in your default browser.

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

### Updated Makefile Commands

| Command                | What it does                                                                          |
| ---------------------- | ------------------------------------------------------------------------------------- |
| make (or make up-open) | Build image, start services (DB, Adminer, App), wait for readiness, open browser tabs |
| make build             | Build / rebuild the web app Docker image only                                         |
| make start             | Start the database, webapp, and adminer (detached)                                    |
| make stop              | Stop containers but keep them and volumes (data preserved)                            |
| make down              | Full teardown: containers, network, volumes, then prune dangling Docker artifacts     |
| make logs              | Follow combined Docker Compose logs                                                   |
| make pull              | Pull the latest images for all services                                               |
| make wait              | Wait for services to become ready                                                     |
| make open              | Open browser tabs for the web app and Adminer                                         |
| make up-open           | Build, start, wait, and open browser tabs                                             |

### Default Behavior

Running `make` (or `make up-open`) now performs the following steps:

1. Builds the Docker image for the web app (if not already built).
2. Starts all required services (MySQL, Adminer, and the web app) in detached mode via Docker Compose.
3. Waits for the services to become available:
   - Web App: [http://localhost:8080](http://localhost:8080)
   - Adminer: [http://localhost:9000](http://localhost:9000)
4. Opens the URLs in your default browser.

### Notes on Service Readiness

- The Makefile includes health checks to ensure services are ready before proceeding. For example, it waits for the database to respond before starting the apps.
- If a service fails to start within the timeout period, a warning will be displayed.

---

# Toxicity Detection Service (FastAPI + Hugging Face)

EventHub includes a **content moderation service** powered by open-source [Hugging Face](https://huggingface.co) models.  
It detects **toxic**, **offensive**, or **hateful** language in event titles and comments before they are published.

---

## Models Used

| Model                                                                                                           | Purpose                             | Description                                                                                                                              |
| :-------------------------------------------------------------------------------------------------------------- | :---------------------------------- | :--------------------------------------------------------------------------------------------------------------------------------------- |
| [`unitary/unbiased-toxic-roberta`](https://huggingface.co/unitary/unbiased-toxic-roberta)                       | **Multilingual toxicity detection** | Identifies general toxic language such as insults, obscenity, and threats. Works well across multiple languages and for subtle toxicity. |
| [`cardiffnlp/twitter-roberta-base-offensive`](https://huggingface.co/cardiffnlp/twitter-roberta-base-offensive) | **Offensive speech detection**      | Trained on Twitter data to classify text as _offensive_ or _not offensive_. It’s lightweight and ideal for short messages or comments.   |
| [`Hate-speech-CNERG/dehatebert-mono-english`](https://huggingface.co/Hate-speech-CNERG/dehatebert-mono-english) | **Hate speech detection**           | Detects hate or discriminatory language aimed at individuals or groups based on race, gender, or religion.                               |

The service flags text as **offensive** if _any_ of the models detect a harmful score ≥ **0.60**.

---

## Setup (macOS / Linux)

From the project root:

```bash
# 1. Create and activate a virtual environment
python3 -m venv .venv
source .venv/bin/activate

# 2. Install dependencies
pip install -r src/main/python/requirements.txt --extra-index-url https://download.pytorch.org/whl/cpu

# 3. Run the moderation API
uvicorn --app-dir src/main/python app:app --host 0.0.0.0 --port 8011
```

Once running, open your browser at:
👉 http://localhost:8011/docs

## Setup (Windows PowerShell)

From the project root:

```bash
# 1. Create and activate a virtual environment
python -m venv .venv
.venv\Scripts\activate

# 2. Install dependencies
pip install -r src\main\python\requirements.txt --extra-index-url https://download.pytorch.org/whl/cpu

# 3. Run the moderation API
uvicorn --app-dir src\main\python app:app --host 0.0.0.0 --port 8011
```
