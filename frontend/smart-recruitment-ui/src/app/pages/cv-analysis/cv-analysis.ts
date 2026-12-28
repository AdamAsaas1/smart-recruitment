import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Api, Cv, CvAnalysis, JobOffer, errorMessage } from '../../core/api';
import { LabelPipe } from '../../core/labels';
import { ComparisonPanel } from './comparison/comparison';
import { ImprovementCard } from './improvement/improvement';

/** Compare un CV à une offre. Facultatif : n'envoie jamais de candidature. */
@Component({ selector: 'app-cv-analysis', imports: [RouterLink, DatePipe, LabelPipe, ComparisonPanel, ImprovementCard], templateUrl: './cv-analysis.html', styleUrl: './cv-analysis.css' })
export class CvAnalysisPage {
  private api = inject(Api);
  protected offerId = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  offer = signal<JobOffer | null>(null);
  cvs = signal<Cv[]>([]);
  noProfile = signal(false);
  selectedCvId = signal<number | null>(null);
  selectedCv = computed(() => this.cvs().find(cv => cv.id === this.selectedCvId()) ?? null);
  history = signal<CvAnalysis[]>([]);
  current = signal<CvAnalysis | null>(null);
  loading = signal<'' | 'upload' | 'analysis'>('');
  error = signal('');
  provider = signal<string | null>(null);

  constructor() {
    this.api.offer(this.offerId).subscribe({
      next: offer => this.offer.set(offer),
      error: err => this.error.set(err.status === 404 ? 'Cette offre n\'existe pas.' : errorMessage(err, 'Impossible de charger l\'offre.'))
    });
    this.api.myCvs().subscribe({
      next: cvs => { this.cvs.set(cvs); this.selectedCvId.set(cvs[0]?.id ?? null); this.loadHistory(); this.loadProvider(); },
      error: err => err.status === 404 ? this.noProfile.set(true) : this.error.set(errorMessage(err, 'Impossible de charger vos CV.'))
    });
  }

  upload(input: HTMLInputElement): void {
    const file = input.files?.[0];
    if (!file) return;
    this.loading.set('upload');
    this.error.set('');
    this.api.uploadCv(file).subscribe({
      next: cv => { this.cvs.update(list => [cv, ...list]); this.selectedCvId.set(cv.id); this.loading.set(''); },
      error: err => { this.error.set(errorMessage(err, 'Import impossible.')); this.loading.set(''); }
    });
    input.value = '';
  }

  analyze(): void {
    const cv = this.selectedCv();
    if (!cv || this.loading()) return;
    this.loading.set('analysis');
    this.error.set('');
    this.api.analyzeCv(this.offerId, cv.id).subscribe({
      next: analysis => { this.history.update(list => [analysis, ...list]); this.loading.set(''); this.open(analysis); },
      error: err => { this.error.set(errorMessage(err, 'L\'analyse a échoué. Réessayez ou choisissez un autre CV.')); this.loading.set(''); }
    });
  }

  open(analysis: CvAnalysis): void {
    this.current.set(analysis);
    window.scrollTo({ top: 0 });
  }

  newVersion(): void {
    this.current.set(null);
    this.error.set('');
  }

  scrollTo(element: HTMLElement): void {
    element.scrollIntoView({ behavior: 'smooth' });
  }

  remove(analysis: CvAnalysis): void {
    if (!confirm(`Supprimer l'analyse de « ${analysis.cvFileName} » ?`)) return;
    this.api.deleteAnalysis(analysis.id).subscribe({
      next: () => {
        this.history.update(list => list.filter(a => a.id !== analysis.id));
        if (this.current()?.id === analysis.id) this.current.set(null);
      },
      error: err => this.error.set(errorMessage(err, 'Suppression impossible.'))
    });
  }

  protected loadHistory(): void {
    this.api.myAnalyses(this.offerId).subscribe({
      next: list => this.history.set(list),
      error: err => this.error.set(errorMessage(err, 'Impossible de charger vos analyses.'))
    });
  }

  private loadProvider(): void {
    this.api.assistant().subscribe({
      next: assistant => this.provider.set(assistant.name),
      error: () => {} // sans fournisseur, la reformulation locale suffit
    });
  }
}
