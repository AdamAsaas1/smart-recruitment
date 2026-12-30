# Architecture technique

## Vue d'ensemble

```mermaid
flowchart TB
    subgraph Client
        UI[Angular SPA<br/>:4200]
    end

    subgraph Infrastructure
        GW[API Gateway<br/>:8080<br/>routage + CORS + JWT]
        EU[Eureka<br/>Discovery Server :8761]
        CS[Config Server<br/>:8888]
        REPO[(config/application.yml<br/>config commune)]
    end

    subgraph Microservices
        AUTH[auth-service :8081]
        REC[recruiter-service :8082]
        JOB[job-offer-service :8083]
        CAN[candidate-service :8084]
        APP[application-service :8085]
        INT[interview-service :8086]
        NOT[notification-service :8087]
    end

    subgraph Donnees["PostgreSQL (une base par service)"]
        D1[(auth_db)]
        D2[(recruiter_db)]
        D3[(joboffer_db)]
        D4[(candidate_db)]
        D5[(application_db)]
        D6[(interview_db)]
        D7[(notification_db)]
    end

    MQ{{RabbitMQ<br/>exchange recruitment.events}}

    UI -->|REST + Bearer JWT| GW
    GW -->|lb://| AUTH & REC & JOB & CAN & APP & INT & NOT
    CS --- REPO

    APP -->|OpenFeign + Resilience4J| JOB
    APP -->|OpenFeign + Resilience4J| CAN
    INT -->|OpenFeign| APP

    APP -->|application.submitted<br/>application.status-changed| MQ
    INT -->|interview.scheduled| MQ
    MQ -->|notification.queue| NOT

    AUTH --- D1
    REC --- D2
    JOB --- D3
    CAN --- D4
    APP --- D5
    INT --- D6
    NOT --- D7
```

## Démarrage d'un microservice
1. Il lit son propre `application.yml` (nom, port, base) et demande la configuration commune au **Config Server** (`config-server/src/main/resources/config/application.yml` : adresse d'Eureka, clé et durée du JWT).
2. Il se connecte à **sa** base PostgreSQL.
3. Il s'enregistre dans **Eureka** sous son nom (ex : `JOB-OFFER-SERVICE`).
4. La **Gateway** le trouve via Eureka (`lb://JOB-OFFER-SERVICE`) et répartit la charge.

## Justification du découpage
| Service | Pourquoi un service séparé |
|---|---|
| auth-service | La sécurité est transverse : un seul endroit émet les jetons |
| recruiter-service / candidate-service | Deux types d'utilisateurs aux données et règles différentes |
| job-offer-service | Très sollicité en lecture (recherche publique) : il peut monter en charge seul |
| application-service | Cœur métier qui relie offres et candidats |
| interview-service | Cycle de vie propre (planification, annulation) |
| notification-service | Asynchrone : une panne ne bloque pas la candidature |

> Le diagramme d'architecture final (image) pour le rapport sera placé dans ce dossier.
