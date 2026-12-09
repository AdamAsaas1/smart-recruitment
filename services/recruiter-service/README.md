# Recruiter Service

| | |
|---|---|
| **Responsable** | Membre 2 |
| **Port** | 8082 |
| **Nom Eureka** | `RECRUITER-SERVICE` |
| **Base de donnees** | PostgreSQL `recruiter_db` |
| **Branche Git** | `feature/recruiter-service` |
| **Swagger** | http://localhost:8082/swagger-ui.html |

## Role
Recruteurs et entreprises : profils, informations de l'entreprise.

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
./mvnw -pl services/recruiter-service spring-boot:run
```

## Definition of Done
- [ ] Endpoints du contrat implementes et visibles dans Swagger
- [ ] Validation des entrees + erreurs au format ApiError
- [ ] Tests unitaires du service + un test d'integration du controller
- [ ] Requetes ajoutees a la collection Postman (`docs/postman`)
- [ ] Pull Request vers `develop` relue par le chef de projet
