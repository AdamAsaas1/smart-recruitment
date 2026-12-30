# Contrats d'API

> Ce document est **la référence commune** de l'équipe. Les services s'appellent entre eux : si chacun respecte ces contrats, tout le monde peut avancer en parallèle.
> **Toute modification doit être validée par le chef de projet** et annoncée au groupe.

## 1. Conventions générales

- Toutes les URL publiques passent par la Gateway : `http://localhost:8080/api/...`
- Les données sont échangées en JSON, et les champs sont écrits en `camelCase`
- Les dates suivent le format ISO-8601 : `2026-12-20T14:30:00`
- **On n'expose jamais une entité JPA** : uniquement des DTO (des `record` Java)
- Les identifiants sont de type `Long`
- Codes HTTP : `200` lecture, `201` création, `204` suppression, `400` validation, `401` non connecté, `403` interdit, `404` introuvable, `503` service dépendant indisponible

### Format d'erreur (objectif commun à tous les services)
```json
{
  "timestamp": "2026-12-20T14:30:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Offre 42 introuvable",
  "path": "/api/offers/42"
}
```

## 2. Sécurité (JWT)

- `POST /api/auth/login` renvoie un jeton JWT
- Le front envoie ensuite l'en-tête `Authorization: Bearer <jeton>` à chaque requête
- La **Gateway** vérifie le jeton, puis transmet aux services deux en-têtes :
  - `X-User-Id` : l'identifiant de l'utilisateur connecté
  - `X-User-Role` : son rôle, `CANDIDATE`, `RECRUITER` ou `ADMIN`
- Les routes publiques, sans jeton, sont : `POST /api/auth/register`, `POST /api/auth/login`, `GET /api/offers/**`

## 3. Routes de la Gateway

| Préfixe | Service | Nom Eureka |
|---|---|---|
| `/api/auth/**` | auth-service | `AUTH-SERVICE` |
| `/api/recruiters/**`, `/api/companies/**` | recruiter-service | `RECRUITER-SERVICE` |
| `/api/offers/**` | job-offer-service | `JOB-OFFER-SERVICE` |
| `/api/candidates/**` | candidate-service | `CANDIDATE-SERVICE` |
| `/api/applications/**` | application-service | `APPLICATION-SERVICE` |
| `/api/interviews/**` | interview-service | `INTERVIEW-SERVICE` |
| `/api/notifications/**` | notification-service | `NOTIFICATION-SERVICE` |

## 4. Endpoints par service

### auth-service (Adam ASAAS, chef)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/auth/register` | public | Créer un compte : `{ email, password, role }` |
| POST | `/api/auth/login` | public | Se connecter : `{ email, password }` → `{ token, userId, role, expiresIn }` |
| GET | `/api/auth/me` | connecté | Utilisateur courant |

### recruiter-service (Adam)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/companies` | RECRUITER | Créer une entreprise |
| GET | `/api/companies/{id}` | connecté | Détail d'une entreprise |
| POST | `/api/recruiters` | RECRUITER | Créer son profil recruteur |
| GET | `/api/recruiters/{id}` | connecté | Détail d'un recruteur (**appelé par d'autres services**) |
| PUT | `/api/recruiters/{id}` | RECRUITER | Modifier son profil |

### job-offer-service (Adam)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| GET | `/api/offers?keyword=&city=&contractType=&page=&size=` | public | Recherche paginée |
| GET | `/api/offers/{id}` | public | Détail (**appelé par application-service via Feign**) |
| POST | `/api/offers` | RECRUITER | Publier une offre |
| PUT | `/api/offers/{id}` | RECRUITER | Modifier une offre |
| PATCH | `/api/offers/{id}/close` | RECRUITER | Clôturer une offre |
| GET | `/api/offers/recruiter/{recruiterId}` | RECRUITER | Offres d'un recruteur |

### candidate-service (Chafiq)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/candidates` | CANDIDATE | Créer son profil |
| GET | `/api/candidates/{id}` | CANDIDATE (soi-même) | Son profil. Entre services : `/internal/candidates/{id}`, sans route dans la Gateway |
| PUT | `/api/candidates/{id}` | CANDIDATE | Modifier son profil |
| POST | `/api/candidates/{id}/cv` | CANDIDATE | Déposer un CV (multipart, PDF) |
| GET | `/api/candidates/{id}/cv` | CANDIDATE (soi-même) | Son CV. Un recruteur utilise `/api/applications/{id}/cv` |
| POST | `/api/candidates/me/analyses` | CANDIDATE | Analyser un de ses CV pour une offre (`{offerId, cvId}`) |
| GET | `/api/candidates/me/analyses?offerId=` | CANDIDATE | Ses analyses pour une offre |
| GET, DELETE | `/api/candidates/me/analyses/{id}` | CANDIDATE | Relire ou supprimer une analyse |
| GET | `/api/candidates/me/analyses/compare?before=&after=` | CANDIDATE | Comparer deux analyses d'une même offre |
| GET | `/api/candidates/me/assistant` | CANDIDATE | IA externe configurée, ou `null` |
| POST | `/api/candidates/me/reformulations` | CANDIDATE | Transformer une réponse en ligne de CV |
| GET | `/api/candidates/me/cvs/{cvId}/recommended-offers` | CANDIDATE | Offres ouvertes triées par couverture |

### application-service (Chafiq)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/applications` | CANDIDATE | Postuler : `{ offerId, candidateId, coverLetter }` |
| GET | `/api/applications/candidate/{candidateId}` | CANDIDATE | Mes candidatures |
| GET | `/api/applications/offer/{offerId}` | RECRUITER | Candidatures reçues pour une offre |
| GET | `/api/applications/{id}` | connecté | Détail (**appelé par interview-service via Feign**) |
| PATCH | `/api/applications/{id}/status` | RECRUITER | Changer le statut : `{ status }` |

**Règles métier :**
- On ne peut pas postuler à une offre `CLOSED`.
- On ne peut pas postuler deux fois à la même offre.
- Si job-offer-service est indisponible, le **fallback Resilience4J** renvoie `503` avec le message « Service des offres indisponible, réessayez plus tard ».

### interview-service (Nizar)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| POST | `/api/interviews` | RECRUITER | Planifier : `{ applicationId, scheduledAt, mode, location }` |
| GET | `/api/interviews/application/{applicationId}` | connecté | Entretiens d'une candidature |
| GET | `/api/interviews/recruiter/{recruiterId}` | RECRUITER | Agenda du recruteur |
| PATCH | `/api/interviews/{id}/cancel` | RECRUITER | Annuler |

### notification-service (Nizar)
| Méthode | URL | Rôle | Description |
|---|---|---|---|
| GET | `/api/notifications/user/{userId}` | connecté | Notifications d'un utilisateur |
| GET | `/api/notifications/user/{userId}/unread-count` | connecté | Nombre de notifications non lues |
| PATCH | `/api/notifications/{id}/read` | connecté | Marquer comme lue |

## 5. DTO partagés

Chaque service qui appelle un autre service **recopie le DTO** dans son package `client/` (pas de dépendance de code entre services).

```java
// job-offer-service
public record OfferDto(Long id, String title, String description, String city,
                       ContractType contractType, Long recruiterId, String companyName,
                       OfferStatus status, LocalDateTime publishedAt, LocalDate deadline) {}
public enum ContractType { CDI, CDD, STAGE, ALTERNANCE, FREELANCE }
public enum OfferStatus { OPEN, CLOSED }

// candidate-service
public record CandidateDto(Long id, Long userId, String firstName, String lastName,
                           String email, String phone, String city,
                           List<String> skills, boolean hasCv) {}

// application-service
public record ApplicationDto(Long id, Long offerId, Long candidateId,
                             ApplicationStatus status, String coverLetter,
                             LocalDateTime appliedAt) {}
public enum ApplicationStatus { SUBMITTED, IN_REVIEW, INTERVIEW, ACCEPTED, REJECTED }

// interview-service
public record InterviewDto(Long id, Long applicationId, LocalDateTime scheduledAt,
                           InterviewMode mode, String location, InterviewStatus status) {}
public enum InterviewMode { ON_SITE, VIDEO, PHONE }
public enum InterviewStatus { SCHEDULED, DONE, CANCELLED }

// notification-service
public record NotificationDto(Long id, Long userId, String title, String message,
                              boolean read, LocalDateTime createdAt) {}
```

## 6. Communication asynchrone (RabbitMQ)

| Élément | Valeur |
|---|---|
| Exchange | `recruitment.events` (type **topic**) |
| Queue du notification-service | `notification.queue` |
| Liaisons (bindings) | `application.*` et `interview.*` |
| Format | JSON (`Jackson2JsonMessageConverter`) |

| Routing key | Publié par | Quand | Contenu |
|---|---|---|---|
| `application.submitted` | application-service | Un candidat postule | `{ applicationId, offerId, candidateId, candidateUserId, recruiterId, occurredAt }` |
| `application.status-changed` | application-service | Le recruteur change le statut | `{ applicationId, offerId, candidateUserId, oldStatus, newStatus, occurredAt }` |
| `interview.scheduled` | interview-service | Un entretien est planifié | `{ interviewId, applicationId, candidateUserId, scheduledAt, mode, location, occurredAt }` |

**notification-service** consomme ces trois événements et crée une notification pour l'utilisateur concerné. Par exemple : « Votre candidature est passée au statut ACCEPTED ».

## 7. Communication synchrone (OpenFeign)

| Appelant | Appelé | Endpoint | Protection |
|---|---|---|---|
| application-service | job-offer-service | `GET /api/offers/{id}` | Circuit breaker `jobOfferService` et fallback |
| application-service | candidate-service | `GET /api/candidates/{id}` | Circuit breaker `candidateService` et fallback |
| interview-service | application-service | `GET /api/applications/{id}` | Fallback |

Les réglages Resilience4J sont dans `application-service/src/main/resources/application.yml`.
