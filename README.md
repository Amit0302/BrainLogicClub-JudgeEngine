# Brain Logic Club - Judge Engine

This repository contains the source code for the BLC Judge Engine, a backend microservice designed for the secure compilation and execution of user-submitted code.

This application acts as the code execution service in a microservice-based online judge system. It operates independently from the main web application, [**BrainLogicClub-WebApp**](https://github.com/Amit0302/BrainLogicClub_TGI), to provide a scalable and secure environment for judging programming contest submissions.

---

## Key Features

-   ⚡️ **Asynchronous Processing:** Uses **RabbitMQ** to consume code submission jobs from a queue, allowing the main website to remain responsive under heavy load.
-   🔒 **Isolated Execution:** Each submission is run in a unique, temporary directory on the server, preventing file system conflicts and interference between submissions.
-   ⏳ **Resource Management:** Enforces strict time limits on code execution to prevent infinite loops and manage server resources.
-   🖥️ **Multi-Language Support:** Capable of compiling and running code written in **Java**, **C++**, and **Python**.
-   📝 **Detailed Feedback:** Captures standard output, standard error, and compilation errors to provide detailed feedback to the user.
-   🐳 **Fully Dockerized:** The entire service, including all its necessary compilers and runtimes (JDK, GCC, Python, RabbitMQ), is packaged into a single, self-contained Docker image for easy deployment.

---

## System Architecture

This project is the second service in a two-part system. Its primary responsibility is to handle the computationally intensive task of judging code.



**The flow for a code submission from this engine's perspective is:**
1.  The Judge Engine is always listening for new messages on a specific **RabbitMQ** queue.
2.  When a message (containing the source code, test cases, and language) arrives, the engine picks it up.
3.  It creates a secure, temporary folder.
4.  It compiles (for Java/C++) and runs the code against each test case, capturing the output.
5.  After evaluation, it packages the results (Accepted, Wrong Answer, Compile Error, etc.) into a response.
6.  It sends this response back to the main web application via a **REST API callback**.

---

## Tech Stack

-   **Backend:** Spring Boot, Spring AMQP (for RabbitMQ), Maven
-   **Compilers/Runtimes:** OpenJDK 17, GCC (G++), Python 3
-   **Messaging:** RabbitMQ
-   **DevOps:** Docker

---

## Getting Started

To run this project, you will need the following installed on your machine:

-   JDK 17
-   Maven
-   Docker Desktop

### 1. Configuration

Before running the application, you must configure your local settings.

1.  In the `src/main/resources/` directory, rename the file `application.properties.template` to `application.properties`.
2.  Open the new `application.properties` file and ensure the values (like the RabbitMQ host and the main app URL) are correct for your local setup.

### 2. Build the Project

Open a terminal in the project's root directory and run the following Maven command to build the executable JAR file.

```bash
mvn clean package
```

### 3. Running the Application

This service is designed to be run as part of the complete system using Docker.

1.  First, build the Docker image for this project using the provided `Dockerfile`.

    ```bash
    docker build -t blc-judge-engine .
    ```

2.  This service is orchestrated by the `docker-compose.yml` file located in the **BrainLogicClub-WebApp** repository. Once this image is built, you can start the entire system by running the `docker-compose up -d` command from that repository's directory.
