import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, Cv, RecommendedOffer, errorMessage } from '../../core/api';

/** Offres ouvertes, triées selon ce que le CV choisi documente. */
@Component({ selector: 'app-recommendations', imports: [RouterLink], templateUrl: './recommendations.html' })
export class Recommendations {
  private api = inject(Api);

  cvs = signal<Cv[] | null>(null);
  offers = signal<RecommendedOffer[] | null>(null);
  error = signal('');
  private cvId = 0;

  constructor() {
    this.api.myCvs().subscribe({
      next: cvs => { this.cvs.set(cvs); if (cvs.length) this.load(cvs[0].id); },
      error: err => err.status === 404 ? this.cvs.set([]) : this.error.set(errorMessage(err, 'Impossible de charger vos CV.'))
    });
  }

  load(cvId: number): void {
    this.cvId = cvId;
    this.offers.set(null);
    this.error.set('');
    // une réponse en retard ne doit pas remplacer celle du dernier CV choisi
    this.api.recommendedOffers(cvId).subscribe({
      next: offers => { if (cvId === this.cvId) this.offers.set(offers); },
      error: err => { if (cvId === this.cvId) this.error.set(errorMessage(err, 'Impossible de comparer ce CV aux offres.')); }
    });
  }
}
