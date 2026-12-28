import { DatePipe } from '@angular/common';
import { Component, computed, inject, input, linkedSignal, output, signal } from '@angular/core';
import { concatMap } from 'rxjs';
import { Api, CvAnalysis, CvComparison, errorMessage } from '../../../core/api';
import { LabelPipe } from '../../../core/labels';

/** Compare deux analyses de la même offre, par exemple avant et après une amélioration du CV. */
@Component({ selector: 'app-comparison', imports: [DatePipe, LabelPipe], templateUrl: './comparison.html' })
export class ComparisonPanel {
  private api = inject(Api);

  history = input.required<CvAnalysis[]>(); // de la plus récente à la plus ancienne
  offerId = input.required<number>();
  reanalyzed = output<void>();

  // par défaut : la dernière analyse et la précédente faite avec un autre CV
  afterId = linkedSignal(() => this.history()[0]?.id ?? 0);
  beforeId = linkedSignal(() => {
    const [latest, ...older] = this.history();
    return (older.find(a => a.cvId !== latest.cvId) ?? older[0])?.id ?? 0;
  });
  groups = computed(() => {
    const r = this.result();
    return r ? [
      { title: 'Nouveaux critères documentés', items: r.documented },
      { title: 'Encore à améliorer', items: r.remaining },
      { title: 'Informations perdues', items: r.lost }
    ] : [];
  });

  result = signal<CvComparison | null>(null);
  busy = signal(false);
  error = signal('');

  choose(side: 'before' | 'after', id: number): void {
    (side === 'before' ? this.beforeId : this.afterId).set(id);
    this.result.set(null);
  }

  compare(before = this.beforeId(), after = this.afterId()): void {
    this.busy.set(true);
    this.error.set('');
    this.api.compareAnalyses(before, after).subscribe({
      next: result => { this.result.set(result); this.busy.set(false); },
      error: err => this.fail(err)
    });
  }

  /** L'offre a changé : on refait les deux analyses avec le même texte. */
  reanalyze(old: CvComparison): void {
    this.busy.set(true);
    this.error.set('');
    this.api.analyzeCv(this.offerId(), old.before.cvId).pipe(
      concatMap(before => this.api.analyzeCv(this.offerId(), old.after.cvId).pipe(
        concatMap(after => this.api.compareAnalyses(before.id, after.id))))
    ).subscribe({
      next: result => { this.result.set(result); this.busy.set(false); this.reanalyzed.emit(); },
      error: err => this.fail(err)
    });
  }

  private fail(err: unknown): void {
    this.error.set(errorMessage(err, 'Comparaison impossible.'));
    this.busy.set(false);
  }
}
