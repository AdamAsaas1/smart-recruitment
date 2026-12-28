import { Pipe, PipeTransform } from '@angular/core';

const LABELS: Record<string, string> = {
  CDI: 'CDI', CDD: 'CDD', FREELANCE: 'Freelance', INTERNSHIP: 'Stage',
  ONSITE: 'Sur site', HYBRID: 'Hybride', REMOTE: 'À distance', VIDEO: 'Visio', PHONE: 'Téléphone',
  DRAFT: 'Brouillon', PUBLISHED: 'Publiée', EXPIRED: 'Expirée', CLOSED: 'Fermée',
  SUBMITTED: 'Envoyée', IN_REVIEW: 'En cours d\'étude', INTERVIEW: 'Entretien', ACCEPTED: 'Acceptée', REJECTED: 'Refusée',
  SCHEDULED: 'Planifié', RESCHEDULED: 'Déplacé', COMPLETED: 'Terminé', CANCELLED: 'Annulé',
  REQUIRED: 'Obligatoire', PREFERRED: 'Souhaité', UNSPECIFIED: 'Priorité non précisée',
  DOCUMENTED: 'Documenté', TO_CLARIFY: 'À préciser', NOT_MENTIONED: 'Non mentionné',
  CANDIDATE: 'Candidat', RECRUITER: 'Recruteur', ADMIN: 'Administrateur'
};

/** Affiche en français les codes envoyés par le backend. */
@Pipe({ name: 'label' })
export class LabelPipe implements PipeTransform {
  transform(code: string | null | undefined): string {
    return code ? LABELS[code] ?? code : '';
  }
}
