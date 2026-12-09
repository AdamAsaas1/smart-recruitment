# Application Service

| | |
|---|---|
| **Responsable** | Membre 3 |
| **Port** | 8085 |
| **Nom Eureka** | `APPLICATION-SERVICE` |
| **Base de donnees** | PostgreSQL `application_db` |
| **Branche Git** | `feature/application-service` |
| **Swagger** | http://localhost:8085/swagger-ui.html |

## Role
Candidatures et suivi de leur statut. Verifie l'offre et le candidat par OpenFeign (protege par Resilience4J) et publie des evenements RabbitMQ.

Les endpoints, DTO et evenements a respecter sont definis dans
[docs/CONTRATS-API.md](../../docs/CONTRATS-API.md). Toute modification d'un contrat
doit etre validee par le chef de projet.

## Structure
- `controller/` `service/` `repository/` `entity/` `dto/` `mapper/` : couches standard
- `config/` : Swagger (deja fait) et configuration specifique
- `exception/` : format d'erreur commun (deja fait)
- `client/` : appels OpenFeign + fallback Resilience4J
- `messaging/` : evenements RabbitMQ

## Lancer le service seul
```bash
# depuis la racine du projet (Eureka, Config Server et PostgreSQL doivent tourner)
./mvnw -pl services/application-service spring-boot:run
```

## Definition of Done
- [ ] Endpoints du contrat implementes et visibles dans Swagger
- [ ] Validation des entrees + erreurs au format ApiError
- [ ] Tests unitaires du service + un test d'integration du controller
- [ ] Requetes ajoutees a la collection Postman (`docs/postman`)
- [ ] Pull Request vers `develop` relue par le chef de projet
