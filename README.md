# SmartRecruitment

> Plateforme de recrutement en architecture microservices : les entreprises publient des offres, les candidats postulent avec leur CV, les recruteurs suivent les candidatures et planifient les entretiens.

Projet de fin de module **JEE – Spring Boot – Spring Cloud – Angular** · EMSI · 5ᵉ année DDSI · 2026-2027
Encadrant : Pr. BAKKALI YEDRI Othman

---

## Avancement

| Partie | État | Responsable |
|---|---|---|
| Cahier des charges, UML, planification ([docs/rapport](docs/rapport)) | ✅ Fait | Toute l'équipe |
| `eureka-server` : annuaire des services | ✅ Fait | Adam ASAAS |
| `config-server` : configuration centralisée | ✅ Fait | Adam ASAAS |
| `api-gateway` : point d'entrée unique, une route par service | ✅ Fait | Adam ASAAS |
| `auth-service` : inscription (mot de passe haché BCrypt) | ✅ Fait | Adam ASAAS |
| `auth-service` : connexion et jeton **JWT** | ✅ Fait | Adam ASAAS |
| Gateway : vérification du JWT (`X-User-Id`, `X-User-Role`) + route protégée `GET /api/auth/me` | ✅ Fait | Adam ASAAS |
| `recruiter-service`, `job-offer-service` (GraphQL + Spring Batch) | ✅ Fait | Adam BIBILOU |
| `candidate-service`, `application-service` (OpenFeign + Resilience4J) | ✅ Fait | Chafiq MOUYAH |
| `interview-service`, `notification-service` (RabbitMQ) | ✅ Fait | Nizar BELKHADIRE |
| Angular : connexion (formulaire réactif), intercepteur JWT, guard, page « Mon compte » | ✅ Fait | Adam ASAAS |
| Angular : pages des offres, candidatures, entretiens, notifications | ✅ Fait | Toute l'équipe |
| Analyse de CV pour une offre et offres recommandées (`ai-cv-agent` + `candidate-service` + Angular) | ✅ Fait | Chafiq MOUYAH, Adam ASAAS |
| Accès aux données limité au propriétaire (candidat, entreprise du recruteur) | ✅ Fait | Adam ASAAS |
| Présentation de soutenance ([docs/presentation](docs/presentation)) | ✅ Fait | Toute l'équipe |
| Docker Compose : un `Dockerfile` par service + `docker-compose.yml` (Eureka, Config, Gateway, auth-service, PostgreSQL) | ✅ Fait | Adam ASAAS |
| Docker Compose : 6 services métier, RabbitMQ et une base par service | ✅ Fait | Adam ASAAS |
| Collection Postman | 🔜 À faire | Toute l'équipe |

La colonne « Responsable » suit la répartition prévue dans [docs/EQUIPE.md](docs/EQUIPE.md). Les fonctionnalités sont intégrées dans `develop` par des branches et des Pull Requests.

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
    CAN -. OpenFeign .-> JOB
    JOB -. OpenFeign .-> REC
    INT -. OpenFeign .-> APP
    CAN -. CV + offre .-> AGENT[ai-cv-agent :8000]
    APP == événements ==> MQ[(RabbitMQ)]
    INT == événements ==> MQ
    MQ == une file par événement ==> NOT

    EUREKA[Eureka :8761] --- GW
    CONFIG[Config Server :8888] --- GW
    AUTH --- DB1[(auth_db)]
```

Flèches pleines : appels qui passent par la Gateway. Pointillés : appels directs entre services. Flèches épaisses : événements RabbitMQ. Pour rester lisible, le schéma ne montre pas toutes les bases ni tous les appels OpenFeign.

- Chaque microservice a **sa propre base PostgreSQL** et s'enregistre dans **Eureka**.
- Ce qui est **commun à tous** (adresse d'Eureka, clé et durée du JWT) est servi par le **Config Server**, depuis `config-server/src/main/resources/config/application.yml`.
- Le front passe **uniquement par la Gateway**, qui trouve les services par leur nom Eureka (`lb://AUTH-SERVICE`).

Diagramme détaillé : [docs/architecture/architecture.md](docs/architecture/architecture.md) · Diagrammes UML : [docs/uml](docs/uml)

## Structure du dépôt

```
smart-recruitment/
├── eureka-server/      annuaire des services (port 8761)
├── config-server/      configuration centralisée (port 8888)
│   └── src/main/resources/config/application.yml   ← config commune (Eureka, JWT)
├── api-gateway/        point d'entrée unique et routes (port 8080)
├── auth-service/       comptes, inscription, connexion, JWT (port 8081)
│   └── src/main/java/com/smartrecruitment/auth/
│       ├── controller/   AuthController          (les URL /api/auth/...)
│       ├── service/      AuthService, JwtService (la logique)
│       ├── repository/   UserRepository          (accès à la base)
│       ├── entity/       User, Role              (la table users)
│       ├── dto/          RegisterRequest, LoginRequest, LoginResponse, UserResponse
│       └── config/       PasswordConfig          (BCrypt)
├── recruiter-service/      recruteurs et entreprises (port 8082)
├── job-offer-service/      offres : REST, GraphQL, Spring Batch (port 8083)
├── candidate-service/      profils, CV, analyses de CV (port 8084)
├── application-service/    candidatures (port 8085)
├── interview-service/      entretiens (port 8086)
├── notification-service/   notifications (port 8087)
├── common-security/        classes communes, dont les événements RabbitMQ
├── ai-cv-agent/        analyse de CV en Python (FastAPI), appelée seulement par candidate-service
├── frontend/
│   └── smart-recruitment-ui/   application Angular 22 (port 4200)
├── docs/               cahier des charges, UML, contrats d'API, planning, CV de démo, présentation
├── infra/              script de création des bases PostgreSQL
├── .github/            CI GitHub Actions, modèles de Pull Request et d'issues
├── docker-compose.yml  lance tout le projet dans Docker (voir plus bas)
└── pom.xml             POM parent : Spring Boot 3.5, Spring Cloud 2025.0, Java 21
```

Chaque service a aussi son `Dockerfile` (image Java 21 qui lance le `.jar` du service).

## Services et ports

| Service | Port | Base | Nom Eureka | État |
|---|---|---|---|---|
| eureka-server | 8761 | – | – | ✅ |
| config-server | 8888 | – | – | ✅ |
| api-gateway | 8080 | – | `API-GATEWAY` | ✅ |
| auth-service | 8081 | `auth_db` | `AUTH-SERVICE` | ✅ |
| recruiter-service | 8082 | `recruiter_db` | `RECRUITER-SERVICE` | ✅ |
| job-offer-service | 8083 | `job_offer_db` | `JOB-OFFER-SERVICE` | ✅ |
| candidate-service | 8084 | `candidate_db` | `CANDIDATE-SERVICE` | ✅ |
| application-service | 8085 | `application_db` | `APPLICATION-SERVICE` | ✅ |
| interview-service | 8086 | `interview_db` | `INTERVIEW-SERVICE` | ✅ |
| notification-service | 8087 | `notification_db` | `NOTIFICATION-SERVICE` | ✅ |
| ai-cv-agent (Python, interne) | 8000 | – | – | ✅ |
| PostgreSQL (Docker) | 5433 | – | – | ✅ |
| RabbitMQ | 5672 / 15672 (interface web dans Docker Compose : 15673) | – | – | ✅ |
| Angular | 4200 | – | – | ✅ |

## Démarrer avec Docker (le plus simple)

Tout le projet (Angular, Eureka, Config Server, Gateway, les 7 services, l'agent CV, PostgreSQL et RabbitMQ) démarre avec une seule commande. Compter 1 à 2 minutes avant que tout soit visible dans Eureka.

```bash
./mvnw package -DskipTests     # construit les .jar (Windows : .\mvnw.cmd package -DskipTests)
docker compose up -d --build   # construit les images et lance les conteneurs en arrière-plan
```

- L'application est sur **http://localhost:4200** (Angular servi par nginx). Pour développer avec `npm start`, arrêter d'abord ce conteneur : `docker compose stop frontend`.
- La Gateway répond sur http://localhost:8080 et Eureka sur http://localhost:8761, comme en local.
- Les conteneurs démarrent dans le bon ordre : la Gateway et auth-service attendent qu'Eureka, le Config Server et la base soient prêts (`healthcheck` + `depends_on`).
- Dans Docker, `localhost` désigne le conteneur lui-même. Les services se trouvent donc par leur **nom** (`eureka-server`, `config-server`, `auth-db`) :
  - le profil Spring `docker` charge `config-server/src/main/resources/config/application-docker.yml` (adresse d'Eureka, inscription par adresse IP) ;
  - les variables d'environnement du `docker-compose.yml` remplacent l'adresse du Config Server et celle de la base.
- La base de Docker est **différente** de la base locale (`auth-db` sur le port 5433) : il faut créer un compte avec `/api/auth/register`. Les données sont gardées dans les volumes `auth-data` (comptes), `services-data` (services métier) et `cv-data` (CV).

Commandes utiles :
```bash
docker compose ps                     # état des conteneurs
docker compose logs -f auth-service   # suivre les logs d'un service
docker compose down                   # tout arrêter (les données restent)
```

Le port 8080 doit être libre (par exemple, arrêter un conteneur Jenkins avant).

## Démarrer le projet en local

### Prérequis
- Java 21, Docker Desktop, Git (IntelliJ IDEA conseillé)
- Maven n'est pas obligatoire : le projet contient le wrapper `mvnw`

> Le plus simple reste Docker Compose. Avant de lancer en local, arrêter les conteneurs (`docker compose down`) pour libérer les ports.

### 1. Les bases de données et RabbitMQ (une seule fois)
```bash
docker run -d --name auth-db -e POSTGRES_DB=auth_db -e POSTGRES_USER=smart -e POSTGRES_PASSWORD=smart -p 5433:5432 postgres:16-alpine
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
```
Attendre quelques secondes, puis créer les bases des autres services :
```bash
docker exec auth-db createdb -U smart recruiter_db
docker exec auth-db createdb -U smart job_offer_db
docker exec auth-db createdb -U smart candidate_db
docker exec auth-db createdb -U smart application_db
docker exec auth-db createdb -U smart interview_db
docker exec auth-db createdb -U smart notification_db
```
Les fois suivantes : `docker start auth-db rabbitmq`

### 2. Les applications, dans cet ordre
1. `EurekaServerApplication`
2. `ConfigServerApplication`
3. `ApiGatewayApplication`
4. `AuthServiceApplication`, puis les 6 autres services métier
5. L'agent CV en Python (voir [Analyse de CV](#analyse-de-cv)), seulement pour analyser un CV

Dans IntelliJ : bouton ▶ à côté de la méthode `main` de chaque classe.
Ou en ligne de commande, une fenêtre par application :
```bash
./mvnw install -DskipTests                    # une fois, pour le module commun
./mvnw -pl eureka-server spring-boot:run
./mvnw -pl config-server spring-boot:run
./mvnw -pl api-gateway spring-boot:run
./mvnw -pl auth-service spring-boot:run       # même commande pour les autres services
```

### 3. Le frontend Angular
```bash
cd frontend/smart-recruitment-ui
npm install      # la première fois seulement
npm start        # lance Angular avec le proxy vers la Gateway
```
Puis ouvrir http://localhost:4200 et se connecter (par exemple avec un compte créé via `/api/auth/register`).

Le fichier `proxy.conf.json` transmet les appels `/api/...` d'Angular (port 4200) à la Gateway (port 8080) : le navigateur croit parler au même site, il n'y a donc pas de blocage CORS pendant le développement.

### 4. Vérifier
- Eureka : http://localhost:8761 (on doit voir `API-GATEWAY` et les 7 services métier)
- Config Server : http://localhost:8888/auth-service/default (on doit voir `jwt.secret` et `jwt.expiration`)

Juste après le démarrage, la Gateway peut répondre `503` pendant environ 30 secondes : c'est le temps qu'elle récupère la liste des services auprès d'Eureka.

## Analyse de CV

Sur la page d'une offre, le bouton **« Analyser mon CV pour cette offre »** (à côté de « Postuler ») compare un CV PDF ou DOCX aux critères de l'offre. Le menu **« Offres pour moi »** classe les offres ouvertes pour un CV.

- Chaque critère est **documenté** (le CV montre un usage), **à préciser** (cité sans exemple, sans niveau ou sans durée) ou **non mentionné**. Le passage exact du CV est affiché.
- **Couverture = critères documentés / critères évaluables.** Ce n'est pas une probabilité d'être recruté. Si l'offre a moins de 3 critères ou si le CV est presque vide, aucun pourcentage n'est affiché.
- L'analyse est faite **par des règles, dans notre serveur** : aucune clé d'API, aucun envoi à un fournisseur d'IA.
- `candidate-service` vérifie le propriétaire du CV, lit l'offre dans `job-offer-service`, appelle `ai-cv-agent` et garde le rapport dans `candidate_db` (table `cv_analyses`, créée automatiquement). Le recruteur n'y a pas accès. Supprimer un CV supprime ses rapports.
- Si `ai-cv-agent` est arrêté, l'analyse affiche une erreur, mais on peut toujours postuler.

- Pour chaque amélioration, le candidat peut **répondre** et copier une ligne de CV, dire **« Je n'ai pas cette expérience »** ou **ignorer** le conseil. Ses réponses ne sont pas enregistrées.
- **Comparer deux versions** montre les critères gagnés, à améliorer et perdus. Si l'offre a changé entre-temps, l'application propose de relancer les deux analyses.

**IA externe (facultative).** Elle sert seulement à améliorer le style de la ligne proposée. Le candidat doit cocher une case, et le fournisseur reçoit sa réponse, **jamais son CV**. Une proposition qui ajoute un chiffre ou un outil connu est refusée. En cas de refus ou de panne, la version locale est affichée. Pour l'activer, créer un fichier `.env` à la racine (ignoré par Git), puis relancer `docker compose up -d` :
```
AI_PROVIDER=gemini        # ou openai
AI_API_KEY=votre-cle
AI_MODEL=nom-du-modele    # voir la liste des modèles du fournisseur
```

**Démonstration** avec les CV fictifs de [docs/demo](docs/demo) : analyser `cv-lina-v1.pdf` pour l'offre « Ingénieur Backend Java / Spring Boot » (50 %, RabbitMQ à préciser), puis `cv-lina-v2.docx` (83 %), et cliquer sur « Comparer ». `cv-scanne.pdf` montre le message pour un CV sans texte.

Docker Compose démarre l'agent tout seul. En local, et pour ses tests (Python 3.12) :
```bash
cd ai-cv-agent
pip install -r requirements-dev.txt
uvicorn app.main:app --port 8000
python -m pytest
```

## Tester l'API (via la Gateway)

**Inscription** : `POST http://localhost:8080/api/auth/register`
```json
{ "email": "candidat@mail.com", "password": "secret123", "role": "CANDIDATE" }
```
- `201 Created` : `{ "id": 3, "email": "candidat@mail.com", "role": "CANDIDATE" }`
- `409 Conflict` si l'email est déjà utilisé

**Connexion** : `POST http://localhost:8080/api/auth/login`
```json
{ "email": "candidat@mail.com", "password": "secret123" }
```
- `200 OK` : `{ "token": "eyJhbGciOiJIUzUxMiJ9...", "userId": 3, "role": "CANDIDATE", "expiresIn": 3600 }`
- `401 Unauthorized` si l'email ou le mot de passe est faux (même message dans les deux cas, pour ne pas révéler quels emails existent)

Avec PowerShell :
```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8080/api/auth/login -ContentType "application/json" -Body '{"email":"candidat@mail.com","password":"secret123"}'
```

**Contenu du jeton** (signé en HS512 avec la clé du Config Server, valable 1 heure) :
```json
{ "sub": "3", "email": "candidat@mail.com", "role": "CANDIDATE", "iat": 1797874169, "exp": 1797877769 }
```

**Appels protégés** : ajouter l'en-tête `Authorization: Bearer <token>`. Sans jeton valide, la Gateway répond `401`.

| Service | Chemin par la Gateway |
|---|---|
| Entreprises, recruteurs | `/api/companies`, `/api/recruiters` |
| Offres | `/api/jobs`, `/graphql` |
| Profil, CV et analyses | `/api/candidates` |
| Candidatures | `/api/applications` |
| Entretiens | `/api/interviews` |
| Notifications | `/api/notifications` |

Exemple GraphQL (`POST http://localhost:8080/graphql`) :
```graphql
{ searchJobOffers(filter: { keyword: "Java" }) { totalElements content { id title companyName } } }
```

## Lancer les tests

```bash
./mvnw verify                                   # Java
cd ai-cv-agent && python -m pytest              # agent CV
cd frontend/smart-recruitment-ui && npm test    # Angular
```
Chaque ligne se lance depuis la racine. GitHub Actions lance les tests Java et Python à chaque Pull Request vers `develop` ou `main`. Les tests Angular se lancent à la main.

## Sécurité : choix faits

- **Qui voit quoi** : un candidat voit seulement son profil, ses CV, ses candidatures, ses entretiens et ses notifications. Un recruteur gère seulement les offres et les candidatures de **son entreprise**, et ses propres entretiens. Chaque service le vérifie avec l'identité écrite par la Gateway (`X-User-Id`), jamais avec un numéro envoyé dans la requête. Sinon : `403`.
- Les mots de passe sont **hachés avec BCrypt** : ils ne sont jamais stockés ni renvoyés en clair.
- Le jeton JWT ne contient **aucun mot de passe** : son contenu est lisible par tous, mais il ne peut pas être modifié sans la clé secrète.
- La clé secrète et la durée du jeton sont **au même endroit** (Config Server), pour qu'auth-service (qui fabrique le jeton) et la Gateway (qui le vérifie) utilisent la même clé.
- La clé est en clair dans le fichier de configuration parce que c'est un projet d'école. En production, elle serait dans une variable d'environnement.

## Documentation de l'équipe

| Document | Contenu |
|---|---|
| [docs/rapport](docs/rapport) | Cahier des charges, conception et planification (PDF) |
| [docs/presentation](docs/presentation) | Présentation de soutenance (PowerPoint et PDF) |
| [docs/uml](docs/uml) | Cas d'utilisation, classes, séquences, architecture, Gantt |
| [docs/CONTRATS-API.md](docs/CONTRATS-API.md) | Endpoints, DTO, événements RabbitMQ, sécurité : **à respecter par tous** |
| [docs/EQUIPE.md](docs/EQUIPE.md) | Rôles, responsabilités, matrice RACI |
| [docs/PLANNING.md](docs/PLANNING.md) | Planning et jalons |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Branches Git, commits, Pull Requests, conventions de code |

## Équipe

| Membre | Rôle | Périmètre |
|---|---|---|
| Adam ASAAS | Chef de projet, architecte | Infrastructure Spring Cloud, auth-service, sécurité JWT, Docker |
| Adam BIBILOU | Développeur | recruiter-service, job-offer-service |
| Chafiq MOUYAH | Développeur | candidate-service, application-service |
| Nizar BELKHADIRE | Développeur | interview-service, notification-service |
