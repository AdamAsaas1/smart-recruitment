# Organisation de l'équipe

## 1. Rôles et responsabilités

Chaque membre est **responsable de bout en bout** de ses microservices : la base de données, l'API, les tests, Swagger, les requêtes Postman **et les pages Angular** correspondantes. À la soutenance, chacun présente sa partie.

### Adam ASAAS : chef de projet et architecte
**Microservice :** `auth-service` (inscription, connexion, JWT, rôles)

**Responsabilités techniques**
- Infrastructure : `eureka-server`, `config-server`, `api-gateway`
- Sécurité : émission du JWT (auth-service) et vérification dans la Gateway
- `docker-compose.yml`, scripts de démarrage, CI GitHub Actions
- Squelette Angular : layout, routing, page de connexion, guards, intercepteur JWT

**Responsabilités de chef de projet**
- Garant des [contrats d'API](CONTRATS-API.md) : toute modification passe par lui
- Relit et fusionne les Pull Requests vers `develop`, puis fusionne `develop` dans `main` chaque fin de semaine
- Anime les points d'équipe et suit le planning
- Prépare la présentation finale et le scénario de démonstration

### Adam BIBILOU : offres et entreprises
**Microservices :** `recruiter-service`, `job-offer-service`
- CRUD des recruteurs et des entreprises
- Publication, modification et clôture des offres
- Recherche d'offres (mot-clé, ville, type de contrat) ; en bonus : GraphQL
- Angular : liste et recherche des offres, détail d'une offre, publication d'une offre, profil entreprise

### Chafiq MOUYAH : candidats et candidatures
**Microservices :** `candidate-service`, `application-service`
- Profil candidat, compétences, dépôt de CV
- Candidature à une offre et suivi du statut
- **OpenFeign** : application-service vérifie l'offre (job-offer) et le candidat (candidate)
- **Resilience4J** : circuit breaker et fallback sur ces appels
- Publication des événements `application.submitted` et `application.status-changed`
- Angular : profil candidat, dépôt de CV, bouton « Postuler », page « Mes candidatures »

### Nizar BELKHADIRE : entretiens et notifications
**Microservices :** `interview-service`, `notification-service`
- Planification des entretiens (date, mode, lieu)
- Publication de l'événement `interview.scheduled`
- Consommation des événements RabbitMQ et enregistrement des notifications
- En bonus : Spring Batch (par exemple, la clôture automatique des offres expirées chaque nuit)
- Angular : planification des entretiens, centre de notifications, tableau de bord recruteur

## 2. Matrice RACI

R = Réalise · A = Approuve (responsable final) · C = Consulté · I = Informé

| Livrable | Adam ASAAS (chef) | Adam | Chafiq | Nizar |
|---|---|---|---|---|
| Cahier des charges | A/R | C | C | C |
| Diagramme de cas d'utilisation | A | R | R | R |
| Diagramme de classes | A | R (offres) | R (candidatures) | R (entretiens) |
| Diagrammes de séquence (2 minimum) | A | C | R (postuler) | R (notification) |
| Diagramme d'architecture | A/R | I | I | I |
| Infrastructure Spring Cloud | A/R | I | I | I |
| auth-service et sécurité JWT | A/R | I | C | I |
| recruiter-service, job-offer-service | A | R | C | I |
| candidate-service, application-service | A | C | R | C |
| interview-service, notification-service | A | I | C | R |
| Angular (pages de chaque service) | A | R | R | R |
| Docker Compose, CI | A/R | C | C | C |
| Collection Postman | A | R | R | R |
| Tests | A | R | R | R |
| Rapport final | A/R | R | R | R |
| Présentation et démo | A/R | R | R | R |

## 3. Rituels de l'équipe

| Quand | Quoi | Durée |
|---|---|---|
| Lundi et jeudi | Point d'avancement : qu'est-ce que j'ai fait, qu'est-ce que je vais faire, qu'est-ce qui me bloque | 15 min |
| Dimanche soir | Revue de la semaine : fusion `develop` → `main` et étiquette de version | 30 min |
| Chaque jour | Au moins un commit sur sa branche `feature/...` | – |
| Avant la soutenance | Deux répétitions complètes de la démo | 1 h |

## 4. Communication
- **Groupe WhatsApp** : questions rapides et blocages
- **GitHub Issues** : une issue par tâche, assignée à son responsable
- **GitHub Projects** (tableau Kanban) : À faire → En cours → En revue → Terminé
- **Règle** : si un membre est bloqué plus de 2 heures, il prévient le groupe.
