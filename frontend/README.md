# Frontend Angular

L'application Angular sera créée dans `frontend/smart-recruitment-ui/`.

```
src/app/
├── core/        auth (service, guard, intercepteur JWT), layout, menu      → Adam
├── shared/      composants et modèles communs
└── features/
    ├── auth/            connexion, inscription                          → Adam
    ├── offers/          liste, recherche, détail, publication          → Membre 2
    ├── recruiters/      profil entreprise                               → Membre 2
    ├── candidates/      profil, CV                                      → Membre 3
    ├── applications/    postuler, mes candidatures                      → Membre 3
    ├── interviews/      planification                                   → Membre 4
    └── dashboard/       tableau de bord recruteur, notifications        → Membre 4
```

Toutes les requêtes passent par la Gateway : `http://localhost:8080/api`.
