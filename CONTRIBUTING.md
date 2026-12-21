# Guide de contribution

Ces règles sont valables pour **toute l'équipe**. Elles gardent le projet propre et l'historique Git lisible ; le prof regarde l'historique.

## 1. Branches

```
main       ← version stable (démo). Protégée : seul le chef de projet y fusionne.
develop    ← intégration du travail de l'équipe. Protégée : uniquement par Pull Request.
feature/*  ← une branche par fonctionnalité ou par service
fix/*      ← correction d'un bug
docs/*     ← documentation (UML, rapport)
```

| Branche | Responsable |
|---|---|
| `feature/infrastructure`, `feature/auth-service` | Adam ASAAS (chef) |
| `feature/recruiter-service`, `feature/job-offer-service` | Adam |
| `feature/candidate-service`, `feature/application-service` | Chafiq |
| `feature/interview-service`, `feature/notification-service` | Nizar |
| `feature/frontend-<partie>` | Responsable de la partie concernée |

## 2. Le cycle de travail

```bash
# 1. Partir d'un develop à jour
git checkout develop
git pull
git checkout -b feature/job-offer-service

# 2. Travailler, puis commit souvent (au moins 1 fois par jour)
git add .
git commit -m "feat(job-offer): recherche des offres par ville"
git push -u origin feature/job-offer-service

# 3. Avant la Pull Request : récupérer le travail des autres et régler les conflits CHEZ SOI
git checkout develop && git pull
git checkout feature/job-offer-service
git merge develop

# 4. Sur GitHub : ouvrir une Pull Request feature/... → develop
```

## 3. Messages de commit (Conventional Commits)

Format : `type(portée): description à l'infinitif ou au présent`

| Type | Usage | Exemple |
|---|---|---|
| `feat` | nouvelle fonctionnalité | `feat(application): postuler à une offre` |
| `fix` | correction | `fix(gateway): autoriser le CORS pour Angular` |
| `test` | tests | `test(candidate): tests unitaires du CandidateService` |
| `docs` | documentation | `docs(uml): diagramme de séquence "postuler"` |
| `refactor` | amélioration sans changer le comportement | `refactor(offer): extraire le mapper` |
| `chore` | configuration, build, Docker | `chore: ajout du service au docker-compose` |

## 4. Pull Requests

- Une PR = une fonctionnalité cohérente, qu'on peut relire en 10 minutes.
- Remplir le modèle de PR : description, cases à cocher et capture.
- **Le chef de projet relit et fusionne.** Il peut demander des corrections.
- Une PR n'est fusionnée que si la **CI GitHub Actions est verte**.
- Après la fusion, on supprime la branche ou on repart d'un `develop` à jour.

## 5. Conventions de code

- **Package de base :** `com.smartrecruitment.<service>`
- **Couches :** `controller` → `service` → `repository`. Un controller n'appelle jamais directement un repository.
- **DTO :** des `record` Java, validés avec `@Valid` (`@NotBlank`, `@Email`, `@Size`…). On n'expose jamais une `@Entity` dans l'API.
- **Erreurs :** on lance une `ResponseStatusException` avec le bon code HTTP (`404`, `409`, `401`…), comme dans `auth-service`.
- **Nommage :** `OfferController`, `OfferService`, `OfferRepository`, `Offer` (entité), `OfferDto`, `CreateOfferRequest`, `OfferMapper`.
- **Swagger :** chaque endpoint est documenté (`@Operation(summary = "...")`).
- **Configuration :** port, base de données et URL vont dans `src/main/resources/application.yml` du service, **jamais en dur dans le code**. Ce qui est commun à tous les services (Eureka, JWT) est dans `config-server/src/main/resources/config/application.yml`.
- **Secrets :** jamais de vrai mot de passe dans Git (le `.env` est ignoré).
- **Base de données :** chaque service accède **uniquement à sa propre base**. Pour une donnée d'un autre service, on passe par OpenFeign ou par RabbitMQ.

## 6. Definition of Done (une tâche est terminée quand…)

- [ ] Le code compile : `./mvnw clean verify`
- [ ] Les endpoints respectent [docs/CONTRATS-API.md](docs/CONTRATS-API.md)
- [ ] Les entrées sont validées et les erreurs renvoient le bon code HTTP
- [ ] Il y a au moins un test unitaire (service) et un test d'intégration (controller)
- [ ] L'endpoint est visible dans Swagger et ajouté à la collection Postman
- [ ] La page Angular correspondante fonctionne via la Gateway
- [ ] La PR est relue et fusionnée dans `develop`
