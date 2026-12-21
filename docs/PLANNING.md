# Planning (3 semaines)

Rendu et soutenance : **autour du 29/12/2026** (date exacte à confirmer avec le professeur).

Principe : **l'essentiel qui marche d'abord, les bonus ensuite.**

## Jalons

| Version | Date | Contenu |
|---|---|---|
| `v0.1` | dimanche 15/12 | Conception terminée ; tous les services démarrent et apparaissent dans Eureka ; CRUD de base |
| `v0.2` | dimanche 22/12 | Scénario complet : JWT, Feign + Resilience4J, RabbitMQ ; écrans Angular principaux |
| `v1.0` | 28/12 | Docker Compose complet, tests, Postman, rapport, présentation : **version de la soutenance** |

## Semaine 1 (09/12 → 15/12) : conception et fondations

| Qui | Tâches |
|---|---|
| **Adam ASAAS (chef)** | Dépôt GitHub, branches protégées, collaborateurs ✔ squelette (Eureka, Config, Gateway) ✔ · cahier des charges · diagramme d'architecture · auth-service (register/login + JWT) · squelette Angular |
| **Adam** | Entités + CRUD de recruiter-service et job-offer-service · recherche d'offres · sa partie du diagramme de classes |
| **Chafiq** | Entités + CRUD de candidate-service et application-service · sa partie du diagramme de classes · séquence « Postuler à une offre » |
| **Nizar** | Entités + CRUD de interview-service et notification-service · sa partie du diagramme de classes · séquence « Notification après changement de statut » |
| **Tous** | Diagramme de cas d'utilisation (réunion de 1 h) |

✅ **Fin de semaine :** les 10 applications sont visibles dans Eureka ; chaque service répond via la Gateway.

## Semaine 2 (16/12 → 22/12) : la logique et les échanges

| Qui | Tâches |
|---|---|
| **Adam ASAAS (chef)** | Filtre JWT dans la Gateway (`X-User-Id`, `X-User-Role`) · guards et intercepteur Angular · revue des PR |
| **Adam** | Règles métier des offres (clôture, filtres) · pages Angular des offres et de l'entreprise |
| **Chafiq** | OpenFeign vers offres et candidats · Resilience4J (circuit breaker et fallback) · publication RabbitMQ · pages Angular candidat et candidatures |
| **Nizar** | Consommation RabbitMQ → notifications · publication `interview.scheduled` · pages Angular entretiens, notifications et tableau de bord |

✅ **Fin de semaine :** démo de bout en bout : un candidat postule, le recruteur accepte et planifie un entretien, le candidat reçoit les notifications.

## Semaine 3 (23/12 → 28/12) : qualité et soutenance

| Qui | Tâches |
|---|---|
| **Adam ASAAS (chef)** | Docker Compose complet · README final · présentation PowerPoint · scénario de démo |
| **Tous** | Tests unitaires et d'intégration de leurs services · collection Postman · Swagger · captures pour le rapport · leur partie du rapport |
| **Bonus (si le temps le permet)** | GraphQL (recherche d'offres) · Spring Batch (clôture des offres expirées) · Keycloak |
| **27-28/12** | **Deux répétitions complètes de la démo** |

## Suivi
Le tableau **GitHub Projects** (À faire / En cours / En revue / Terminé) reflète l'état réel du travail ; chaque tâche a une issue avec un responsable.
