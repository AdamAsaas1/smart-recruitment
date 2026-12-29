import { Linkedin } from '../linkedin';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Api, Candidate, Cv, errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';

@Component({ selector: 'app-profile', imports: [Linkedin, ReactiveFormsModule, DatePipe], templateUrl: './profile.html' })
export class Profile {
  private api = inject(Api);
  private router = inject(Router);
  private returnUrl = inject(ActivatedRoute).snapshot.queryParamMap.get('returnUrl');

  profile = signal<Candidate | null>(null);
  cvs = signal<Cv[]>([]);
  message = signal('');
  error = signal('');
  form = inject(FormBuilder).nonNullable.group({
    firstName: ['', Validators.required],
    lastName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    phone: [''],
    city: [''],
    skills: ['']
  });

  constructor() {
    const auth = inject(AuthService);
    this.api.myProfile().subscribe({
      next: profile => { this.show(profile); this.loadCvs(); },
      error: err => err.status === 404
        ? auth.me().subscribe(user => this.form.patchValue({ email: user.email }))
        : this.error.set(errorMessage(err, 'Impossible de charger votre profil.'))
    });
  }

  save(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.message.set('');
    this.error.set('');
    const value = this.form.getRawValue();
    const body = { ...value, skills: value.skills.split(',').map(s => s.trim()).filter(Boolean) };
    this.api.saveProfile(this.profile()?.id ?? null, body).subscribe({
      next: profile => {
        this.show(profile);
        this.message.set('Profil enregistré.');
        if (this.returnUrl) this.router.navigateByUrl(this.returnUrl);
      },
      error: err => this.error.set(errorMessage(err, 'Enregistrement impossible.'))
    });
  }

  upload(input: HTMLInputElement): void {
    const file = input.files?.[0];
    if (!file) return;
    this.error.set('');
    this.api.uploadCv(file).subscribe({
      next: cv => this.cvs.update(list => [cv, ...list]),
      error: err => this.error.set(errorMessage(err, 'Import impossible.'))
    });
    input.value = '';
  }

  view(cv: Cv): void {
    this.api.openFile(`/api/candidates/me/cvs/${cv.id}/file`, cv.fileName).subscribe({
      error: err => this.error.set(errorMessage(err, 'Impossible d\'ouvrir le CV.'))
    });
  }

  remove(cv: Cv): void {
    if (!confirm(`Supprimer « ${cv.fileName} » ?`)) return;
    this.api.deleteCv(cv.id).subscribe({
      next: () => this.cvs.update(list => list.filter(c => c.id !== cv.id)),
      error: err => this.error.set(errorMessage(err, 'Suppression impossible.'))
    });
  }

  private show(profile: Candidate): void {
    this.profile.set(profile);
    this.form.patchValue({ ...profile, phone: profile.phone ?? '', city: profile.city ?? '', skills: profile.skills.join(', ') });
  }

  private loadCvs(): void {
    this.api.myCvs().subscribe({
      next: cvs => this.cvs.set(cvs),
      error: err => this.error.set(errorMessage(err, 'Impossible de charger vos CV.'))
    });
  }
}
