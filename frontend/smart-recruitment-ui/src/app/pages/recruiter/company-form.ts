import { Component, inject, output, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { finalize } from 'rxjs';
import { Api, Recruiter } from '../../core/api';

@Component({
  selector: 'app-company-form',
  imports: [ReactiveFormsModule],
  templateUrl: './company-form.html',
  styles: [`
    fieldset { border:0; padding:0; min-width:0; margin:0; }
    .columns { display:grid; grid-template-columns:repeat(auto-fit,minmax(min(100%,260px),1fr)); gap:0 1.2rem; }
    .columns label { min-width:0; }
    .private { background:#f1f6ff; border-radius:12px; padding:1rem 1.2rem; margin:1.5rem 0; }
    .private h3 { margin:0; }
    small { display:block; margin:.5rem 0; }
  `]
})
export class CompanyForm {
  private api = inject(Api);
  done = output<Recruiter>();
  busy = signal(false);
  error = signal('');
  files: Partial<Record<'logo' | 'proof' | 'brochure', File>> = {};
  form = inject(FormBuilder).nonNullable.group({
    firstName: ['', Validators.required], lastName: ['', Validators.required],
    position: ['', Validators.required], name: ['', Validators.required],
    industry: ['', Validators.required], country: ['Maroc', Validators.required],
    location: ['', Validators.required], website: ['', Validators.pattern(/^https:\/\/[^\s/]+\.[^\s/]+(\/\S*)?$/)],
    description: ['', Validators.required], registration: ['', [Validators.required, Validators.pattern(/(?=.*\d)[A-Za-z0-9 ./-]{3,60}/)]],
    authorized: [false, Validators.requiredTrue]
  });

  select(event: Event, key: 'logo' | 'proof' | 'brochure') {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    delete this.files[key];
    this.error.set('');
    if (!file) return;
    const limit = key === 'logo' ? 1 : 4;
    if (file.size > limit * 1024 * 1024 || !input.accept.split(',').includes(file.type)) {
      input.value = '';
      this.error.set('Vérifiez le format du fichier et la limite de ' + limit + ' Mo.');
      return;
    }
    this.files[key] = file;
  }

  submit() {
    if (this.busy()) return;
    if (this.form.invalid || !this.files.proof) {
      this.form.markAllAsTouched();
      this.error.set('Complétez les champs obligatoires, joignez le justificatif et confirmez votre mandat.');
      return;
    }
    const body = new FormData();
    body.append('details', new Blob([JSON.stringify(this.form.getRawValue())], {type:'application/json'}));
    for (const [key, file] of Object.entries(this.files)) body.append(key, file);
    this.busy.set(true);
    this.error.set('');
    this.api.registerCompany(body).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: profile => this.done.emit(profile),
      error: err => {
        const messages: Record<number, string> = {
          400: 'Vérifiez les champs. La fiche publique et le justificatif doivent être deux fichiers distincts.',
          409: 'Cette entreprise, cet identifiant ou ce représentant est déjà enregistré.',
          412: 'Le domaine du site doit correspondre à celui de votre e-mail professionnel.',
          413: 'Fichier trop volumineux. Vérifiez les limites indiquées.',
          415: 'Vérifiez le format des PDF et les dimensions du logo.',
          422: 'Le justificatif est illisible ou les informations divergent. Vérifiez la raison sociale et le numéro figurant sur le PDF.'
        };
        this.error.set(messages[err.status] || 'Contrôle indisponible. Réessayez dans un instant.');
      }
    });
  }
}
