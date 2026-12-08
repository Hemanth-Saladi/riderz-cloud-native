# Riderz --- Cloud-Native Ride-Sharing Platform

A ride-sharing application built with independently deployable Spring
Boot microservices, a JavaScript frontend, MongoDB, RabbitMQ, Docker,
and Kubernetes (Minikube).

This README is the primary project documentation. It explains the
architecture, service responsibilities, configuration, local setup,
Docker Compose execution, Kubernetes deployment, validation, and
repository submission.

------------------------------------------------------------------------

## 1. Project Overview

Riderz supports the core ride-sharing journey: users can create accounts
and sign in, ride providers can create and manage rides, and travelers
can search for rides, select seats, make bookings, and proceed through
payment. Notification processing is handled by a dedicated backend
service.

The backend is divided into business-focused Spring Boot services. The
API Gateway provides a single entry point for frontend API requests.
MongoDB is used for persistence, while RabbitMQ supports asynchronous
communication between services where configured.

The project is packaged with Docker and Docker Compose for local
execution. Kubernetes manifests are included for local orchestration
with Minikube.

## 2. Project Objectives

-   Implement a microservices-based backend with clear service
    boundaries.
-   Provide account registration and login.
-   Support ride creation, draft editing, and ride publication.
-   Allow travelers to search rides and inspect seat availability.
-   Support booking and payment workflows.
-   Separate notification processing from the main request flow.
-   Persist application data using MongoDB.
-   Use RabbitMQ for asynchronous service communication where
    implemented.
-   Containerize the frontend and backend services.
-   Provide Kubernetes Deployment and Service configuration for local
    orchestration.

## 3. Technology Stack

  -----------------------------------------------------------------------
  Area                    Technology              Purpose
  ----------------------- ----------------------- -----------------------
  Backend                 Java 17, Spring Boot    REST APIs and business
                          4.2.0, Maven            services

  Frontend                HTML, CSS, JavaScript   User-facing application

  API entry point         Spring-based API        Routes frontend API
                          Gateway                 requests

  Database                MongoDB 8.0             Application persistence

  Messaging               RabbitMQ 4-management   Asynchronous messaging

  Web server              Nginx                   Serves frontend and
                                                  proxies API requests

  Containerization        Docker, Docker Compose  Build and run
                                                  application containers

  Orchestration           Kubernetes, Minikube    Deploy and manage
                                                  workloads locally

  Health endpoints        Spring Boot Actuator    Service health checks
                          (where configured)      
  -----------------------------------------------------------------------

## 4. Architecture

The browser loads the frontend from Nginx. In the containerized
deployment, Nginx forwards requests under `/api/` to the API Gateway.
The gateway routes requests to the appropriate backend service.

``` text
                   Browser
                      |
                      v
              Riderz Frontend
                  (Nginx)
                      |
                 /api/* proxy
                      |
                      v
                API Gateway
                  :8080
                      |
       +--------------+--------------+
       |              |              |
       v              v              v
  User Service   Ride Service   Ride Search
     :8081          :8082          :8083
       |              |              |
       +--------------+--------------+
                      |
          +-----------+-----------+
          |                       |
          v                       v
    Booking Service         Payment Service
       :8084                    :8085
          |                       |
          +-----------+-----------+
                      |
                      v
             Notification Service
                    :8086

          Backend services use MongoDB
          and RabbitMQ as configured.
```

### Request flow

1.  The user opens the Riderz frontend.
2.  The frontend sends API requests through the API Gateway.
3.  The gateway forwards each request to the responsible microservice.
4.  Services read or update their application data in MongoDB.
5.  RabbitMQ is used for asynchronous messaging between services where
    configured.
6.  The frontend displays the resulting ride, booking, payment, or
    notification status.

## 5. Backend Microservices

The project contains six business microservices and one API Gateway.

  ---------------------------------------------------------------------------
  Component                             Default port Responsibility
  --------------------- ---------------------------- ------------------------
  User Service                                  8081 User account and
                                                     authentication-related
                                                     operations

  Ride Service                                  8082 Ride lifecycle
                                                     operations, including
                                                     ride creation and draft
                                                     updates

  Ride Search Service                           8083 Ride discovery and
                                                     search

  Booking Service                               8084 Booking and seat
                                                     reservation workflow

  Payment Service                               8085 Payment workflow
                                                     associated with bookings

  Notification Service                          8086 Notification-related
                                                     processing

  API Gateway                                   8080 Common backend entry
                                                     point and request
                                                     routing
  ---------------------------------------------------------------------------

The API Gateway is the frontend-facing backend entry point. Internal
service URLs are configured through environment variables in the
container deployment.

## 6. Frontend

The frontend is a browser-based HTML, CSS, and JavaScript application
served by Nginx in the Docker deployment.

The frontend API base URL is selected according to the environment:

-   When served locally from development ports `5500` or `5173`, it uses
    `http://localhost:8080`.
-   When served through the Docker Nginx container, it uses a relative
    API path. Nginx proxies `/api/` requests to `api-gateway:8080` on
    the Docker network.

The frontend includes account access, ride-provider workflows, ride
search, seat selection, booking, payment, and related status displays.

## 7. Data Persistence

MongoDB is the application's persistence layer. The Kubernetes manifest
configures the following logical database names:

  Service                Database
  ---------------------- --------------------------
  User Service           `riderz_user_db`
  Ride Service           `riderz_ride_db`
  Ride Search Service    `riderz_ride_search_db`
  Booking Service        `riderz_booking_db`
  Payment Service        `riderz_payment_db`
  Notification Service   `riderz_notification_db`

These are logical database names supplied through deployment
configuration. The actual document and collection structures are defined
by the corresponding service models and repositories.

## 8. RabbitMQ and Asynchronous Communication

RabbitMQ is included as the message broker. Services connect to it using
environment-based configuration rather than hard-coded credentials.

The broker is deployed using the `rabbitmq:4-management` image. The
standard AMQP port is `5672`; the management interface is exposed by the
management image on port `15672` where the deployment configuration
publishes it.

For exact exchange names, queue names, routing keys, event classes, and
producer/consumer mappings, refer to the messaging configuration and
event classes in the relevant service source code. Do not assume event
contracts that are not present in the submitted implementation.

## 9. Security and Environment Configuration

Runtime configuration is supplied through environment variables.

-   `.env` contains local values and secrets. **Never commit this file
    to GitHub.**
-   `.env.example` is the safe template that should be committed. It
    must contain placeholders, not real passwords, tokens, or
    credentials.
-   JWT configuration and internal service credentials are supplied
    through environment variables.
-   Kubernetes uses a Secret named `riderz-secrets`, created from the
    local `.env` file.

Before running the project, compare `.env.example` with the
configuration expected by the services. Copy it to `.env` and replace
placeholder values with your own local configuration.

### Create the local environment file (Windows PowerShell)

``` powershell
Copy-Item .env.example .env
notepad .env
```

Do not paste production credentials into a public repository. If a real
credential was ever committed, rotate it; deleting it from the latest
commit alone may not remove it from Git history.

## 10. Prerequisites

Install the following software before running the downloaded project:

  ----------------------------------------------------------------------------
  Software                Purpose                 Verification command
  ----------------------- ----------------------- ----------------------------
  Git                     Clone the repository    `git --version`
                          (optional if            
                          downloading ZIP)        

  Java JDK 17             Build and run Spring    `java --version`
                          Boot services locally   

  Docker Desktop          Build and run           `docker --version`
                          containers              

  Docker Compose v2       Start the complete      `docker compose version`
                          local stack             

  kubectl                 Interact with           `kubectl version --client`
                          Kubernetes              

  Minikube                Local Kubernetes        `minikube version`
                          cluster                 
  ----------------------------------------------------------------------------

For the recommended Docker Compose workflow, Docker Desktop with Docker
Compose v2 is the essential runtime prerequisite. Java 17 and Maven are
needed if building or running the Spring Boot services directly on the
host; the supplied backend Docker build uses Maven inside the image
build process.

On Windows, use PowerShell for the commands below. Start Docker Desktop
and wait until its engine reports that it is running.

## 11. Downloading and Running the Project

### Option A --- Download ZIP from GitHub

1.  Open the Riderz GitHub repository:\
    https://github.com/Hemanth-Saladi/riderz-cloud-native
2.  Select **Code → Download ZIP**.
3.  Extract the ZIP to a convenient folder, for example
    `D:\Projects\Riderz`.
4.  Open PowerShell in the extracted project root.
5.  Confirm that `docker-compose.yml`, `.env.example`,
    `Dockerfile.backend`, and `Dockerfile.frontend` are present.

Example:

``` powershell
cd D:\Projects\Riderz
Get-ChildItem
```

### Option B --- Clone with Git

``` powershell
git clone https://github.com/Hemanth-Saladi/riderz-cloud-native.git
cd riderz-cloud-native
```

### Configure environment variables

``` powershell
Copy-Item .env.example .env
notepad .env
```

Fill in the values required by the project configuration. Keep `.env`
local and private.

### Start the complete application using Docker Compose

Make sure Docker Desktop is running, then execute:

``` powershell
docker compose up -d --build
```

This builds the required application images and starts the frontend, API
Gateway, backend services, MongoDB, and RabbitMQ.

Check container status:

``` powershell
docker compose ps
```

View logs:

``` powershell
docker compose logs -f
```

To inspect one service:

``` powershell
docker compose logs -f api-gateway
docker compose logs -f user-service
```

Open the application:

-   Frontend: http://localhost:3000
-   API Gateway: http://localhost:8080

When finished, stop the containers without deleting stored database
volumes:

``` powershell
docker compose stop
```

Start the existing containers again:

``` powershell
docker compose start
```

To stop and remove the containers and network while retaining named
volumes, use `docker compose down`. **Do not use
`docker compose down -v` unless you intentionally want to delete the
persistent Docker volumes and their stored data.**

## 12. Running with Kubernetes and Minikube

The repository includes a Kubernetes manifest at:

``` text
k8s/riderz-deployment.yaml
```

It defines Deployments and Services for MongoDB, RabbitMQ, the backend
microservices, API Gateway, and frontend, along with persistent volume
claims for MongoDB and RabbitMQ. Application images use
`imagePullPolicy: Never`, so the corresponding images must already be
available inside Minikube.

### Start Minikube

``` powershell
minikube start --driver=docker
minikube status
kubectl get nodes
```

### Build application images

From the project root, build the images using the provided Docker
configuration. The backend Dockerfile accepts the service selection
through its build argument. Use the exact service names and build
arguments defined in `docker-compose.yml` to avoid building an
incorrectly named image.

The expected local application image names are:

``` text
riderz-user-service:latest
riderz-ride-service:latest
riderz-ride-search-service:latest
riderz-booking-service:latest
riderz-payment-service:latest
riderz-notification-service:latest
riderz-api-gateway:latest
riderz-frontend:latest
```

Load the application images into Minikube:

``` powershell
minikube image load riderz-user-service:latest
minikube image load riderz-ride-service:latest
minikube image load riderz-ride-search-service:latest
minikube image load riderz-booking-service:latest
minikube image load riderz-payment-service:latest
minikube image load riderz-notification-service:latest
minikube image load riderz-api-gateway:latest
minikube image load riderz-frontend:latest
```

The MongoDB and RabbitMQ images must also be available in Minikube. If
they are not present in the Minikube runtime, load the exact image tags
used in the manifest:

``` powershell
minikube image load mongo:8.0
minikube image load rabbitmq:4-management
```

### Create the namespace and Kubernetes Secret

``` powershell
kubectl create namespace riderz
kubectl create secret generic riderz-secrets `
  --namespace riderz `
  --from-env-file=.env
```

If the namespace or Secret already exists, do not blindly recreate it.
Inspect it first:

``` powershell
kubectl get namespace riderz
kubectl get secret riderz-secrets -n riderz
```

To update an existing Secret from the current local `.env` file:

``` powershell
kubectl create secret generic riderz-secrets `
  --namespace riderz `
  --from-env-file=.env `
  --dry-run=client -o yaml | kubectl apply -f -
```

### Validate and apply the Kubernetes manifest

``` powershell
kubectl apply --dry-run=client -f .\k8s\riderz-deployment.yaml
kubectl apply -f .\k8s\riderz-deployment.yaml
```

Inspect the deployment:

``` powershell
kubectl get deployments -n riderz
kubectl get pods -n riderz -o wide
kubectl get services -n riderz
kubectl get pvc -n riderz
kubectl get events -n riderz --sort-by=.lastTimestamp
```

Wait for the pods to become Ready before treating the Kubernetes
deployment as operational. If a pod is not Ready, inspect it and its
logs:

``` powershell
kubectl describe pod <pod-name> -n riderz
kubectl logs <pod-name> -n riderz --tail=100
```

Open the frontend service URL:

``` powershell
minikube service frontend -n riderz --url
```

### Kubernetes runtime note

The Kubernetes manifests have been applied and the Minikube node has
reached Ready state during development. The final validation session
still showed image-transfer timeouts for MongoDB and startup-probe
failures for some Java services. Therefore, verify pod readiness and
test the frontend before claiming that the full Kubernetes application
is running successfully. The Docker Compose deployment is the known-good
local execution path.

## 13. Health Checks and Troubleshooting

### Docker Compose containers

``` powershell
docker compose ps
docker compose logs --tail=100
```

If a container exits, inspect that service's logs before rebuilding.

### Port already in use

If Docker cannot bind a port, identify the process or container already
using it. Stop only the conflicting process/container after confirming
it is not needed by another project.

### Environment configuration errors

Check that `.env` exists, contains the required keys, and matches
`.env.example`. Do not share the contents of `.env` when asking for
support.

### Kubernetes image pull errors

For images configured with `imagePullPolicy: Never`, verify that the
exact image name and tag exist inside Minikube:

``` powershell
minikube image ls
```

Load a missing image:

``` powershell
minikube image load <image-name>:<tag>
```

### Kubernetes health probe failures

Inspect the pod events and application logs:

``` powershell
kubectl describe pod <pod-name> -n riderz
kubectl logs <pod-name> -n riderz --previous --tail=100
```

A startup probe failure can occur when a Java service needs more time to
initialize or cannot connect to a dependency. Check the application log
and dependency status before changing probe timings.

## 14. Repository Structure

The main project layout is:

``` text
Riderz/
├── api-gateway/
├── user-service/
├── ride-service/
├── ride-search-service/
├── booking-service/
├── payment-service/
├── notification-service/
├── frontend/
├── nginx/
├── k8s/
│   └── riderz-deployment.yaml
├── Dockerfile.backend
├── Dockerfile.frontend
├── docker-compose.yml
├── .dockerignore
├── .env.example
├── .gitignore
└── README.md
```

Generated build output such as Maven `target/` directories should be
regenerated during the build and should not be included in source
control.

## 15. Testing and Demonstration Checklist

Use the following sequence for a short end-to-end demonstration:

1.  Start the Docker Compose stack and show the running containers.
2.  Open the Riderz frontend.
3.  Register a user and sign in.
4.  Demonstrate the ride-provider flow: create a ride, save/edit a
    draft, and publish it.
5.  Demonstrate traveler ride search.
6.  Select an available seat and proceed through booking.
7.  Demonstrate the payment workflow.
8.  Show the notification/status result.
9.  Show the Docker Compose services and relevant logs.
10. Show the Kubernetes manifest, namespace, Deployments, Services, and
    PVCs. If the cluster is healthy, also demonstrate the frontend
    through the Minikube service URL.

Only claim a workflow is working if it has been verified in the
submitted version.

## 16. Known Scope and Limitations

-   The project is configured for local execution and demonstration; it
    is not a public-cloud production deployment.
-   Kubernetes is demonstrated locally through Minikube.
-   Kubernetes replicas and resource settings are intended for a local
    demonstration environment, not production capacity.
-   Observability is based on application logs, configured Actuator
    endpoints, and Kubernetes diagnostics; a dedicated centralized
    monitoring stack is not included.
-   Exact REST endpoint contracts and message event schemas should be
    taken from the service source code. This README intentionally avoids
    inventing endpoint paths or event names that have not been verified
    against the final source.

## 17. Submission and Repository Hygiene

Before pushing or submitting the repository:

-   Confirm `.env` is excluded by `.gitignore`.
-   Confirm `.env.example` contains placeholder values only.
-   Confirm Maven `target/` folders, logs, IDE metadata, and temporary
    files are excluded.
-   Include all source code, Maven configuration, frontend assets,
    Dockerfiles, Nginx configuration, Docker Compose configuration,
    Kubernetes manifests, and this README.
-   Do not include local database volumes, credentials, or generated
    runtime data.
-   Clone or download the GitHub repository and verify that the
    downloaded project contains the files needed to build and run it.

### Verify that `.env` is ignored

``` powershell
git check-ignore .env
git status --short
```

The first command should print `.env` if it is correctly ignored. Check
the status output carefully before committing.

### GitHub repository

https://github.com/Hemanth-Saladi/riderz-cloud-native

------------------------------------------------------------------------

## Conclusion

Riderz demonstrates a modular ride-sharing application built with Spring
Boot microservices, a browser-based frontend, MongoDB persistence,
RabbitMQ messaging, Docker containerization, and Kubernetes deployment
configuration. Docker Compose provides the straightforward local run
path, while the Kubernetes manifests provide the local orchestration
setup for Minikube.

The repository is intended to be downloaded, configured with a local
`.env` file, and started using Docker Compose without requiring prebuilt
application JAR files or access to the original development machine.
