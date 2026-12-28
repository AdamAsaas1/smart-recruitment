import { Component, computed, inject, input, signal } from '@angular/core';
import { Api, Improvement, Reformulation, errorMessage } from '../../../core/api';

/** Une amélioration : le candidat répond, puis copie une ligne pour son CV. Rien n'est enregistré. */
@Component({ selector: 'app-improvement', templateUrl: './improvement.html' })
export class ImprovementCard {
  private api = inject(Api);

  item = input.required<Improvement>();
  provider = input<string | null>(null);
  // un diplôme ou une langue se décrit en une seule réponse
  detailed = computed(() => ['SKILL', 'EXPERIENCE', undefined].includes(this.item().kind));

  view = signal<'closed' | 'form' | 'none' | 'ignored'>('closed');
  where = signal('');
  what = signal('');
  result = signal('');
  useAi = signal(false);
  busy = signal(false);
  proposal = signal<Reformulation | null>(null);
  copied = signal(false);
  error = signal('');

  propose(): void {
    if (this.what().trim().length < 3 || this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.copied.set(false);
    this.api.reformulate({
      criterion: this.item().label, what: this.what(), where: this.where(), result: this.result(),
      useAi: this.useAi() && !!this.provider()
    }).subscribe({
      next: proposal => { this.proposal.set(proposal); this.busy.set(false); },
      error: err => { this.error.set(errorMessage(err, 'Reformulation impossible.')); this.busy.set(false); }
    });
  }

  copy(text: string): void {
    navigator.clipboard.writeText(text).then(
      () => this.copied.set(true),
      () => this.error.set('Copie impossible : sélectionnez le texte et copiez-le.')
    );
  }
}
