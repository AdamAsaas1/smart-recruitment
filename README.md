# SmartRecruitment

> Plateforme de recrutement en architecture microservices : les entreprises publient des offres, les candidats postulent avec leur CV, les recruteurs suivent les candidatures et planifient les entretiens.

Projet de fin de module **JEE – Spring Boot – Spring Cloud – Angular** · EMSI · 5ᵉ année DDSI · 2026-2027
Encadrant : Pr. BAKKALI YEDRI Othman

---

## Architecture

```mermaid
flowchart LR
    UI[Angular :4200] -->|HTTP + JWT| GW[API Gateway :8080]
    GW --> AUTH[auth-service :8081]
    GW --> REC[recruiter-service :8082]
    GW --> JOB[job-offer-service :8083]
    GW --> CAN[candidate-service :8084]
    GW --> APP[application-service :8085]
    GW --> INT[interview-service :8086]
    GW --> NOT[notification-service :8087]

    APP -. OpenFeign + Resilience4J .-> JOB
    APP -. OpenFeign + Resilience4J .-> CAN
    APP == événements ==> MQ[(RabbitMQ)]
    INT == événements ==> MQ
    MQ == notification.queue ==> NOT

    EUREKA[Eureka :8761] --- GW
    CONFIG[Config Server :8888] --- GW
```

Chaque microservice possède **sa propre base PostgreSQL** et s'enregistre dans **Eureka**. Sa configuration est servie par le **Config Server** (dossier `config-repo/`). Le front passe **uniquement par la Gateway**.

Diagramme détaillé : [docs/architecture/architecture.md](docs/architecture/architecture.md)

## Stack technique

| Couche | Technologies |
|---|---|
| Frontend | Angular (composants, routing, guards, formulaires réactifs) |
| Backend | Java 21, Spring Boot 3.5, Spring Data JPA, Validation |
| Spring Cloud | Gateway, Eureka, Config Server, OpenFeign, Resilience4J |
| Messagerie | RabbitMQ (exchange `recruitment.events`) |
| Sécurité | Spring Security + JWT (rôles CANDIDATE, RECRUITER, ADMIN) |
| Données | PostgreSQL 16 (une base par microservice) |
| Qualité | JUnit 5, Swagger / OpenAPI, Postman, GitHub Actions (CI) |
| Déploiement | Docker, Docker Compose |

## Structure du dépôt

```
smart-recruitment/
├── infrastructure/        discovery-server, config-server, api-gateway
├── services/              les 7 microservices métier
├── frontend/              application Angular
├── config-repo/           configuration centralisée (lue par le Config Server)
├── docker/                scripts d'initialisation (bases PostgreSQL)
├── docs/                  cahier des charges, UML, contrats d'API, planning, rapport
├── scripts/               démarrage local
├── .github/               CI, modèles de Pull Request et d'issues
├── docker-compose.yml
└── pom.xml                POM parent (versions communes)
```

## Services et ports

| Service | Port | Base | Responsable |
|---|---|---|---|
| discovery-server (Eureka) | 8761 | – | Chef de projet |
| config-server | 8888 | – | Chef de projet |
| api-gateway | 8080 | – | Chef de projet |
| auth-service | 8081 | `auth_db` | Chef de projet |
| recruiter-service | 8082 | `recruiter_db` | Membre 2 |
| job-offer-service | 8083 | `joboffer_db` | Membre 2 |
| candidate-service | 8084 | `candidate_db` | Membre 3 |
| application-service | 8085 | `application_db` | Membre 3 |
| interview-service | 8086 | `interview_db` | Membre 4 |
| notification-service | 8087 | `notification_db` | Membre 4 |
| PostgreSQL | 5433 | – | – |
| RabbitMQ | 5672 / 15672 | – | – |
| Angular | 4200 | – | Toute l'équipe |

## Démarrage

### Prérequis
- Java 21, Docker Desktop, Git, Node.js 20+ (pour Angular)
- Maven n'est pas nécessaire : le projet utilise le wrapper `mvnw`

### Option 1 : tout dans Docker
```bash
./mvnw clean package -DskipTests
docker compose up -d --build
```

### Option 2 : développement local (recommandé pour coder)
```powershell
.\scripts\demarrer-local.ps1
```
Ce script lance PostgreSQL et RabbitMQ dans Docker, puis chaque service dans sa propre fenêtre, dans le bon ordre : Eureka, Config, Gateway, puis les services.

Pour lancer un seul service :
```bash
docker compose up -d postgres rabbitmq
./mvnw -pl infrastructure/discovery-server spring-boot:run
./mvnw -pl infrastructure/config-server spring-boot:run
./mvnw -pl services/job-offer-service spring-boot:run
```

### Vérifier
- Eureka : http://localhost:8761
- Gateway : http://localhost:8080
- Swagger d'un service : http://localhost:808X/swagger-ui.html
- RabbitMQ : http://localhost:15672 (guest / guest)

## Documentation de l'équipe

| Document | Contenu |
|---|---|
| [docs/EQUIPE.md](docs/EQUIPE.md) | Rôles, responsabilités, matrice RACI, rituels |
| [docs/CONTRATS-API.md](docs/CONTRATS-API.md) | Endpoints, DTO, événements RabbitMQ, sécurité : **à respecter par tous** |
| [docs/PLANNING.md](docs/PLANNING.md) | Planning sur 3 semaines et jalons |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Branches Git, commits, Pull Requests, conventions de code |

## Équipe

| Membre | Rôle | Périmètre |
|---|---|---|
| Adam ASAAS | Chef de projet, architecte | Infrastructure, auth-service, sécurité, Docker |
| Membre 2 | Développeur | recruiter-service, job-offer-service |
| Membre 3 | Développeur | candidate-service, application-service |
| Membre 4 | Développeur | interview-service, notification-service |
