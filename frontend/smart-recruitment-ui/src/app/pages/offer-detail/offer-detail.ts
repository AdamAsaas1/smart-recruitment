import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Api, Candidate, Company, Cv, JobApplication, JobOffer, errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-offer-detail', imports: [RouterLink, DatePipe, LabelPipe], templateUrl: './offer-detail.html' })
export class OfferDetail {
  private api = inject(Api);
  private router = inject(Router);
  protected auth = inject(AuthService);
  private route = inject(ActivatedRoute).snapshot;
  private offerId = Number(this.route.paramMap.get('id'));
  // « Postuler avec ce CV » depuis une analyse
  private wantedCvId = Number(this.route.queryParamMap.get('cv'));

  company = signal<Company | null>(null);
  offer = signal<JobOffer | null>(null);
  profile = signal<Candidate | null>(null);
  cvs = signal<Cv[]>([]);
  application = signal<JobApplication | null>(null);
  applying = signal(false);
  noProfile = signal(false);
  busy = signal(false);
  error = signal('');

  selectedCvId = signal<number | null>(null);
  selectedCv = computed(() => this.cvs().find(cv => cv.id === this.selectedCvId()) ?? null);
  coverLetter = signal('');
  confirmed = signal(false);

  constructor() {
    this.api.offer(this.offerId).subscribe({
      next: offer => {
        this.offer.set(offer);
        this.api.company(offer.companyId).subscribe({ next: company => this.company.set(company), error: () => this.company.set(null) });
      },
      error: err => this.error.set(err.status === 404 ? 'Cette offre n\'existe pas.' : errorMessage(err, 'Impossible de charger l\'offre.'))
    });
    if (this.auth.hasRole('CANDIDATE')) {
      this.api.myApplications().subscribe({
        next: list => {
          this.application.set(list.find(a => a.offerId === this.offerId) ?? null);
          if (this.wantedCvId && !this.application()) this.startApply();
        },
        error: () => {} // le backend refusera de toute façon une deuxième candidature
      });
    }
  }

  startApply(): void {
    if (!this.auth.isLoggedIn()) {
      this.router.navigate(['/login'], { queryParams: { returnUrl: this.router.url } });
      return;
    }
    this.error.set('');
    this.api.myProfile().subscribe({
      next: profile => {
        this.profile.set(profile);
        this.applying.set(true);
        this.api.myCvs().subscribe({
          next: cvs => { this.cvs.set(cvs); this.select((cvs.find(cv => cv.id === this.wantedCvId) ?? cvs[0])?.id ?? null); },
          error: err => this.error.set(errorMessage(err, 'Impossible de charger vos CV.'))
        });
      },
      error: err => err.status === 404 ? this.noProfile.set(true) : this.error.set(errorMessage(err, 'Impossible de charger votre profil.'))
    });
  }

  // changer de CV oblige à confirmer de nouveau
  select(id: number | null): void {
    this.selectedCvId.set(id);
    this.confirmed.set(false);
  }

  upload(input: HTMLInputElement): void {
    const file = input.files?.[0];
    if (!file) return;
    this.busy.set(true);
    this.error.set('');
    this.api.uploadCv(file).subscribe({
      next: cv => { this.cvs.update(list => [cv, ...list]); this.select(cv.id); this.busy.set(false); },
      error: err => { this.error.set(errorMessage(err, 'Import impossible.')); this.busy.set(false); }
    });
    input.value = '';
  }

  view(cv: Cv): void {
    this.api.openFile(`/api/candidates/me/cvs/${cv.id}/file`, cv.fileName).subscribe({
      error: err => this.error.set(errorMessage(err, 'Impossible d\'ouvrir le CV.'))
    });
  }

  send(): void {
    const cv = this.selectedCv();
    const profile = this.profile();
    if (!cv || !profile || !this.confirmed()) return;
    this.busy.set(true);
    this.error.set('');
    this.api.apply({ offerId: this.offerId, candidateId: profile.id, cvId: cv.id, coverLetter: this.coverLetter() }).subscribe({
      next: application => { this.application.set(application); this.applying.set(false); this.busy.set(false); },
      error: err => { this.error.set(errorMessage(err, 'La candidature n\'a pas été envoyée.')); this.busy.set(false); }
    });
  }
}
