# Diagrammes UML

| Diagramme | Responsable | Fichier |
|---|---|---|
| Cas d'utilisation (acteurs : Candidat, Recruteur, Admin) | Toute l'équipe | `cas-utilisation.png` |
| Classes : partie offres et entreprises | Adam | `classes.png` |
| Classes : partie candidats et candidatures | Chafiq | `classes.png` |
| Classes : partie entretiens et notifications | Nizar | `classes.png` |
| Séquence : « Postuler à une offre » (Feign + Resilience4J + RabbitMQ) | Chafiq | `sequence-postuler.png` |
| Séquence : « Changement de statut → notification » | Nizar | `sequence-notification.png` |
| Séquence : « Connexion et JWT » | Adam ASAAS (chef) | `sequence-connexion.png` |

Outil conseillé : PlantUML, draw.io ou StarUML. Gardez les fichiers sources (`.puml` / `.drawio`) à côté des images.

## Fichiers générés (version 1.0 du 09/12/2026)

Chaque diagramme existe en deux fichiers : la source **Mermaid** (`.mmd`, modifiable dans VS Code ou sur mermaid.live) et l'image (`.png`).

`architecture`, `cas-utilisation`, `classes`, `etats-candidature`, `sequence-connexion`, `sequence-postuler`, `sequence-notification`, `gantt`.

Le dossier complet (cahier des charges, conception et planification) est dans `docs/rapport/` : la source `dossier-conception.html` et le PDF à rendre.
