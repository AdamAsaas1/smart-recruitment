import { Component, inject, input, output, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { finalize } from 'rxjs';
import { Api, AnalysisReport, Cv, JobOffer, Preview } from '../core/api';
import { LabelPipe } from '../core/labels';

@Component({
  selector: 'app-linkedin',
  imports: [FormsModule, LabelPipe],
  template: `
    <button class="btn ghost" type="button" (click)="open.set(!open())" [disabled]="busy()">
      {{ open() ? 'Fermer' : company() ? 'Importer une offre' : 'Tester mon CV avec une offre externe' }}
    </button>
    @if (open()) {
      <section class="panel">
        <h2>{{ company() ? 'Importer une offre' : 'Compatibilité de mon CV' }}</h2>
        @if (!company()) {
          <p>Cette analyse reste privée. Elle ne publie aucune offre et ne dépose aucune candidature.</p>
        }
        <p class="row" role="group" aria-label="Source de l’offre">
          @for (option of modes; track option) {
            <button class="btn" [class.ghost]="modeImport() !== option" type="button"
              [attr.aria-pressed]="modeImport() === option" (click)="choose(option)" [disabled]="busy()">{{ option }}</button>
          }
        </p>
        @if (busy()) { <p role="status">Traitement en cours…</p> }
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        @if (!editing()) {
          @if (modeImport() === 'Texte') {
            <label class="label">Texte de l’annonce
              <textarea class="field" rows="7" [(ngModel)]="rawText" maxlength="20000" [disabled]="busy()"
                placeholder="Collez le titre, les missions et les qualifications demandées."></textarea>
            </label>
          } @else {
            <label class="label">{{ modeImport() === 'PDF' ? 'PDF de 5 pages maximum' : 'Capture PNG ou JPEG' }} · 8 Mo maximum
              <input class="field" type="file" [accept]="modeImport() === 'PDF' ? 'application/pdf' : 'image/png,image/jpeg'"
                [disabled]="busy()" (change)="selectFile($event)">
            </label>
          }
          <p><button type="button" class="btn" (click)="extract()" [disabled]="busy() || (modeImport() === 'Texte' ? !rawText.trim() : !file)">Extraire les informations</button></p>
        }
        @if (existing()) {
          <button class="btn" type="button" (click)="show(existing()!)">Ouvrir l’offre existante</button>
        }
        @if (editing()) {
          @if (preview()?.source; as s) {
            @if (s.linkedinId) { <p>{{ s.linkedinUrl }} · Référence {{ s.linkedinId }}</p> }
            <p>{{ s.datePosted ? 'Publication : ' + s.datePosted : '' }} {{ s.employmentType }}</p>
            @if (company() && s.companyName.trim().toLowerCase() !== company().trim().toLowerCase()) {
              <p class="notice">Entreprise indiquée dans l’annonce : {{ s.companyName || 'inconnue' }}.
                Le brouillon appartient à {{ company() }}. Vérifiez cette attribution avant publication.</p>
            }
          }
          <fieldset [disabled]="busy()" (input)="report.set(null)" (change)="report.set(null)" style="border:0;padding:0;min-width:0">
            @if (preview()) {
            <legend>Aperçu modifiable</legend>
            <div class="grid2">
              <label class="label">Intitulé<input class="field" [(ngModel)]="title" maxlength="255"></label>
              <label class="label">Entreprise <input class="field" [(ngModel)]="employer" [readonly]="!!company()"></label>
              <label class="label">Lieu<input class="field" [(ngModel)]="location" maxlength="255"></label>
              <label class="label">Date limite<input class="field" type="date" [(ngModel)]="deadline"></label>
              <label class="label">Contrat<select class="field" [(ngModel)]="contract">
                <option value="">À compléter</option>
                @for (c of ['CDI','CDD','INTERNSHIP','FREELANCE']; track c) { <option [value]="c">{{ c | label }}</option> }
              </select></label>
              <label class="label">Modalités<select class="field" [(ngModel)]="mode">
                <option value="">À compléter</option>
                @for (m of ['ONSITE','HYBRID','REMOTE']; track m) { <option [value]="m">{{ m | label }}</option> }
              </select></label>
            </div>
            }
            <label class="label">{{ preview() ? 'Description, missions et qualifications' : 'Collez le texte de l’annonce' }}
              <textarea class="field" rows="9" [(ngModel)]="description"
                placeholder="Incluez les missions, les compétences et les qualifications demandées."></textarea>
            </label>
            @if (preview()) {
              <label class="label">Compétences séparées par des virgules<input class="field" [(ngModel)]="skills"></label>
            }
            @if (company()) {
              <p>{{ description.length }} / 4 000 caractères. Complétez les champs avant publication.</p>
              <button type="button" class="btn" (click)="save()">Enregistrer le brouillon</button>
            } @else {
              <label class="label">CV à comparer<select class="field" [(ngModel)]="cvId">
                <option [ngValue]="0">Choisir un CV</option>
                @for (cv of cvs(); track cv.id) { <option [ngValue]="cv.id">{{ cv.fileName }}</option> }
              </select></label>
              @if (!cvs().length) { <p>Ajoutez un CV dans votre profil pour lancer la comparaison.</p> }
              <button type="button" class="btn" [disabled]="!cvId || !description.trim()" (click)="compare()">Comparer mon CV</button>
            }
          </fieldset>
        }
        @if (report(); as r) {
          <section aria-live="polite">
            <h3>Compatibilité du CV</h3>
            <p>{{ r.summary }}</p>
            @if (r.coverage; as c) {
              <p>{{ c.documented }} critères documentés sur {{ c.total }}
                @if (c.percent != null) { ({{ c.percent }} %) }
              </p>
              <p>{{ c.toClarify }} à préciser · {{ c.notMentioned }} absents du CV</p>
            }
            @for (item of r.criteria; track $index) {
              <p><strong>{{ item.label }}</strong> · {{ item.conclusion }}<br>{{ item.advice }}</p>
            }
            @for (limit of r.limits; track $index) { <p>{{ limit }}</p> }
          </section>
        }
      </section>
    }
  `
})
export class Linkedin {
  private api = inject(Api);
  readonly modes = ['Texte', 'Capture', 'PDF'];
  modeImport = signal('Texte');
  rawText = '';
  file: File | null = null;
  company = input('');
  cvs = input<Cv[]>([]);
  saved = output<JobOffer>();

  open = signal(false);
  editing = signal(false);
  busy = signal(false);
  error = signal('');

  existing = signal<number | null>(null);
  preview = signal<Preview | null>(null);
  report = signal<AnalysisReport | null>(null);

  title = '';
  employer = '';
  location = '';
  description = '';
  skills = '';
  deadline = '';
  contract = '';
  mode = '';
  cvId = 0;

  reset() {

    this.preview.set(null);
    this.editing.set(false);
    this.report.set(null);
    this.existing.set(null);
    this.error.set('');
  }

  choose(mode: string) {

    this.reset();
    if (this.modeImport() !== mode || this.editing()) this.file = null;
    this.modeImport.set(mode);
  }

  selectFile(event: Event) {
    const input = event.target as HTMLInputElement;
    this.error.set('');
    this.file = input.files?.[0] ?? null;
    if (this.file && !input.accept.split(',').includes(this.file.type)) {
      this.file = null;
      input.value = '';
      this.error.set('Choisissez un fichier correspondant au format sélectionné.');
    }
    if (this.file && this.file.size > 8 * 1024 * 1024) {
      this.file = null;
      input.value = '';
      this.error.set('Choisissez un fichier de 8 Mo maximum.');
    }
  }

  extract() {
    this.busy.set(true);
    this.error.set('');
    this.existing.set(null);
    this.api.extractOffer(this.file, this.rawText).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: result => {
        this.existing.set(result.existingId);
        if (result.existingId) return;
        this.preview.set(result);
        this.fill();
      },
      error: err => this.error.set(err.status === 413 ? 'Limite dépassée (8 Mo, 5 pages ou 20 000 caractères).'
        : 'Extraction impossible. Vérifiez le format et la lisibilité ou collez le texte de l’annonce.')
    });
  }

  fill() {
    const s = this.preview()?.source;
    const files = this.cvs();
    if (files.length === 1) this.cvId = files[0].id;
    this.title = s?.title || '';
    this.employer = this.company() || s?.companyName || '';
    this.location = s?.location || '';
    this.description = [s?.description, s?.qualifications].filter(Boolean).join('\n\n');
    this.skills = s?.skills || '';
    this.deadline = s?.validThrough?.slice(0, 10) || '';
    this.contract = s?.contractType || '';
    this.mode = s?.remoteMode || '';
    this.editing.set(true);
  }

  body() {
    return { title: this.title, description: this.description, location: this.location,
      contractType: this.contract || null, remoteMode: this.mode || null,
      requiredSkills: this.skills.split(',').map(s => s.trim()).filter(Boolean),
      expiresAt: this.deadline ? new Date(this.deadline + 'T23:59:59').toISOString() : null };
  }

  save() {
    const token = this.preview()?.token;
    if (!token) return;
    if (this.description.length > 4000) return this.error.set('Réduisez la description à 4 000 caractères.');
    this.busy.set(true);
    this.api.draft(token, this.body()).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: result => {
        this.saved.emit(result.offer);
        this.rawText = '';
        this.file = null;

        this.reset();
        this.open.set(false);
        this.show(result.offer.id);
      },
      error: err => this.error.set(err.status === 410 ? 'Aperçu expiré. Relancez l’import.' : 'Vérifiez les champs du brouillon.')
    });
  }

  show(id: number) {
    setTimeout(() => document.getElementById('offer-' + id)?.scrollIntoView({behavior: 'smooth'}));
  }

  compare() {
    if (this.description.length > 20000) {
      this.error.set('Réduisez le texte à 20 000 caractères pour lancer la comparaison.');
      return;
    }
    this.error.set('');
    this.report.set(null);
    this.busy.set(true);
    this.api.external({ ...this.body(), cvId: this.cvId }).pipe(finalize(() => this.busy.set(false))).subscribe({
      next: report => this.report.set(report),
      error: () => this.error.set('Analyse impossible. Vérifiez le CV et la description de l’offre.')
    });
  }
}
