# Candidate Service

| | |
|---|---|
| **Responsable** | Membre 3 |
| **Port** | 8084 |
| **Nom Eureka** | `CANDIDATE-SERVICE` |
| **Base de donnees** | PostgreSQL `candidate_db` |
| **Branche Git** | `feature/candidate-service` |
| **Swagger** | http://localhost:8084/swagger-ui.html |

## Role
Candidats : profil, competences et depot de CV.

Les endpoints, DTO et evenements a respecter sont definis dans
[docs/CONTRATS-API.md](../../docs/CONTRATS-API.md). Toute modification d'un contrat
doit etre validee par le chef de projet.

## Structure
- `controller/` `service/` `repository/` `entity/` `dto/` `mapper/` : couches standard
- `config/` : Swagger (deja fait) et configuration specifique
- `exception/` : format d'erreur commun (deja fait)


## Lancer le service seul
```bash
# depuis la racine du projet (Eureka, Config Server et PostgreSQL doivent tourner)
./mvnw -pl services/candidate-service spring-boot:run
```

## Definition of Done
- [ ] Endpoints du contrat implementes et visibles dans Swagger
- [ ] Validation des entrees + erreurs au format ApiError
- [ ] Tests unitaires du service + un test d'integration du controller
- [ ] Requetes ajoutees a la collection Postman (`docs/postman`)
- [ ] Pull Request vers `develop` relue par le chef de projet
