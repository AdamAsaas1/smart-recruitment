import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, JobOffer, errorMessage } from '../../core/api';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-offers', imports: [RouterLink, LabelPipe], templateUrl: './offers.html' })
export class Offers {
  offers = signal<JobOffer[] | null>(null);
  error = signal('');
  search = signal('');

  results = computed(() => {
    const words = this.search().toLowerCase().split(/\s+/).filter(Boolean);
    return (this.offers() ?? []).filter(o => {
      const text = [o.title, o.description, o.companyName, o.location, ...o.requiredSkills].join(' ').toLowerCase();
      return words.every(word => text.includes(word));
    });
  });

  constructor() {
    inject(Api).offers().subscribe({
      next: offers => this.offers.set(offers.filter(o => o.status === 'PUBLISHED')),
      error: err => this.error.set(errorMessage(err, 'Impossible de charger les offres.'))
    });
  }
}
