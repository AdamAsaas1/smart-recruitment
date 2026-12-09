# Frontend Angular

L'application Angular sera créée dans `frontend/smart-recruitment-ui/`.

```
src/app/
├── core/        auth (service, guard, intercepteur JWT), layout, menu      → Adam ASAAS (chef)
├── shared/      composants et modèles communs
└── features/
    ├── auth/            connexion, inscription                          → Adam ASAAS (chef)
    ├── offers/          liste, recherche, détail, publication          → Adam
    ├── recruiters/      profil entreprise                               → Adam
    ├── candidates/      profil, CV                                      → Chafiq
    ├── applications/    postuler, mes candidatures                      → Chafiq
    ├── interviews/      planification                                   → Nizar
    └── dashboard/       tableau de bord recruteur, notifications        → Nizar
```

Toutes les requêtes passent par la Gateway : `http://localhost:8080/api`.
