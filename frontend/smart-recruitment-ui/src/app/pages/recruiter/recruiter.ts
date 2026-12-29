import { Linkedin } from '../linkedin';
import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable, timer, forkJoin, exhaustMap, catchError, EMPTY, finalize } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { DestroyRef } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { Api, Interview, JobApplication, JobOffer, Recruiter, errorMessage } from '../../core/api';
import { CompanyForm } from './company-form';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-recruiter', imports: [CompanyForm, Linkedin, ReactiveFormsModule, DatePipe, LabelPipe], templateUrl: './recruiter.html', styleUrl: './recruiter.css' })
export class RecruiterDashboard {
  private destroyRef = inject(DestroyRef);
  private requestedId = Number(inject(ActivatedRoute).snapshot.queryParamMap.get('candidature'));
  private api = inject(Api);
  private fb = inject(FormBuilder).nonNullable;

  readonly statuses = ['SUBMITTED', 'IN_REVIEW', 'ACCEPTED', 'REJECTED'];
  saving = signal(false);
  moving = signal<Interview | null>(null);
  inbox = computed(() => this.applications().filter(a => a.status === 'SUBMITTED'));

  recruiter = signal<Recruiter | null>(null);
  needsProfile = signal(false);
  offers = signal<JobOffer[]>([]);
  applications = signal<JobApplication[]>([]);
  interviews = signal<Interview[]>([]);
  creating = signal(false);
  planning = signal<JobApplication | null>(null);
  message = signal('');
  error = signal('');

  published = computed(() => this.offers().filter(o => o.status === 'PUBLISHED').length);
  toReview = computed(() => this.applications().filter(a => a.status === 'SUBMITTED').length);
  upcoming = computed(() => this.interviews().filter(i => ['SCHEDULED', 'RESCHEDULED'].includes(i.status)).length);

  offerForm = this.fb.group({
    title: ['', Validators.required], description: ['', [Validators.required, Validators.maxLength(4000)]], location: [''],
    contractType: ['CDI'], remoteMode: ['HYBRID'], requiredSkills: [''], publishImmediately: [true]
  });
  interviewForm = this.fb.group({
    scheduledAt: ['', Validators.required], durationMinutes: [45, [Validators.required, Validators.min(15), Validators.max(480)]],
    mode: ['VIDEO'], meetingLinkOrLocation: ['', [Validators.required, Validators.maxLength(255)]]
  });

  constructor() {
    this.api.myRecruiter().subscribe({
      next: recruiter => recruiter.company ? this.open(recruiter) : this.needsProfile.set(true),
      error: err => {
        if (err.status !== 404) return this.fail(err);
        this.needsProfile.set(true);
      }
    });
  }

  applicationsOf(offer: JobOffer): JobApplication[] {
    return this.applications().filter(a => a.offerId === offer.id);
  }

  imported(offer: JobOffer) {
    this.offers.update(list => [offer, ...list.filter(item => item.id !== offer.id)]);
    this.message.set('Brouillon importé disponible.');
  }

  confirm(offer: JobOffer) {
    const name = window.prompt('Vérifiez votre autorisation et saisissez le nom de votre entreprise pour confirmer cette attribution : ' + offer.companyName);
    if (name) this.run(this.api.confirmCompany(offer.id, name), changed =>
      this.offers.update(list => list.map(item => item.id === changed.id ? changed : item)));
  }

  createOffer(): void {
    if (this.offerForm.invalid) return this.offerForm.markAllAsTouched();
    const value = this.offerForm.getRawValue();
    const recruiter = this.recruiter()!;
    this.run(this.api.createOffer({
      ...value, requiredSkills: value.requiredSkills.split(',').map(s => s.trim()).filter(Boolean),
      recruiterId: recruiter.id, companyId: recruiter.company!.id, companyName: recruiter.company!.name
    }), offer => {
      this.offers.update(list => [offer, ...list]);
      this.offerForm.reset();
      this.creating.set(false);
      this.message.set('Offre créée.');
    });
  }

  changeOffer(offer: JobOffer, action: 'publish' | 'close'): void {
    this.run(this.api.setOfferState(offer.id, action), changed => this.offers.update(list => list.map(o => o.id === changed.id ? changed : o)));
  }

  changeStatus(application: JobApplication, status: string): void {
    this.run(this.api.setApplicationStatus(application.id, status), changed => {
      this.applications.update(list => list.map(a => a.id === changed.id ? changed : a));
      this.message.set(`Statut mis à jour, ${changed.candidateName ?? 'le candidat'} est prévenu.`);
    });
  }

  downloadCv(application: JobApplication): void {
    this.run(this.api.openFile(`/api/applications/${application.id}/cv`, application.cvFileName!), () => {});
  }

  examine(application: JobApplication) {
    document.getElementById('application-' + application.id)?.scrollIntoView({behavior: 'smooth', block: 'center'});
  }

  active(application: JobApplication) {
    return this.interviews().find(i => i.applicationId === application.id && i.jobOfferId === application.offerId
      && ['SCHEDULED', 'RESCHEDULED'].includes(i.status));
  }

  plan(application: JobApplication, current?: Interview) {
    this.error.set('');
    this.interviewForm.reset();
    this.moving.set(current ?? null);
    if (current) {
      const date = new Date(current.scheduledAt);
      this.interviewForm.patchValue({
        scheduledAt: new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16),
        durationMinutes: current.durationMinutes, mode: current.mode, meetingLinkOrLocation: current.meetingLinkOrLocation ?? ''
      });
    }
    this.planning.set(this.planning()?.id === application.id ? null : application);
  }

  schedule(): void {
    const application = this.planning();
    if (!application || this.saving()) return;
    const value = this.interviewForm.getRawValue();
    const date = new Date(value.scheduledAt);
    const current = this.moving();
    if (!(date.getTime() > Date.now())) return this.error.set('Choisissez une date future.');
    if (!current && (this.interviewForm.invalid || !value.meetingLinkOrLocation.trim())) {
      return this.error.set('Indiquez la durée (15 à 480 min) et les coordonnées de l’entretien.');
    }
    if (!current && value.mode === 'VIDEO' && !/^https:\/\/[^/\s]+/.test(value.meetingLinkOrLocation.trim())) {
      return this.error.set('Saisissez un lien de visioconférence en https://.');
    }
    const scheduledAt = date.toISOString();
    const action = current ? this.api.moveInterview(current.id, scheduledAt) : this.api.scheduleInterview({
      ...value, scheduledAt, applicationId: application.id, jobOfferId: application.offerId,
      candidateId: application.candidateId, candidateEmail: application.candidateEmail, recruiterId: this.recruiter()!.id
    });
    this.updateInterview(action, application, current ? 'déplacé' : 'planifié');
  }

  cancel(interview: Interview, application: JobApplication) {
    if (confirm('Annuler cet entretien et prévenir le candidat ?')) {
      this.updateInterview(this.api.cancelInterview(interview.id), application, 'annulé');
    }
  }

  finish(interview: Interview) {
    if (new Date(interview.scheduledAt).getTime() > Date.now()) {
      this.error.set('L’entretien n’a pas encore commencé.');
      return;
    }
    this.run(this.api.finishInterview(interview.id), done => {
      this.interviews.update(list => list.map(i => i.id === done.id ? done : i));
      this.planning.set(null);
      this.message.set('Entretien terminé. Vous pouvez maintenant choisir la suite de la candidature.');
    });
  }

  private updateInterview(action: Observable<Interview>, application: JobApplication, verb: string) {
    this.saving.set(true);
    this.error.set('');
    action.pipe(finalize(() => this.saving.set(false))).subscribe({
      next: interview => {
        this.interviews.update(list => [...list.filter(i => i.id !== interview.id), interview]);
        this.planning.set(null);
        const status = interview.status === 'CANCELLED' ? 'IN_REVIEW' : 'INTERVIEW';
        this.applications.update(list => list.map(a => a.id === application.id ? {...a, status} : a));
        this.message.set('Entretien ' + verb + '. Notification envoyée dans l’espace candidat.');
      },
      error: err => err.status === 409 ? this.error.set('Créneau indisponible ou candidature déjà traitée.') : this.fail(err)
    });
  }

  open(recruiter: Recruiter): void {
    this.needsProfile.set(false);
    this.recruiter.set(recruiter);
    timer(0, 15000).pipe(
      exhaustMap(() => forkJoin({
        offers: this.api.companyOffers(),
        applications: this.api.receivedApplications(),
        interviews: this.api.interviews('recruiter', recruiter.id)
      }).pipe(catchError(err => { this.fail(err); return EMPTY; }))),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(data => {
      this.offers.set(data.offers);
      this.applications.set(data.applications);
      this.interviews.set(data.interviews);
      const requested = data.applications.find(a => a.id === this.requestedId);
      if (requested) {
        this.requestedId = 0;
        setTimeout(() => this.examine(requested));
      }
    });
  }

  private run<T>(call: Observable<T>, done: (value: T) => void): void {
    this.error.set('');
    this.message.set('');
    call.subscribe({ next: done, error: err => this.fail(err) });
  }

  private fail(err: unknown): void {
    this.error.set(errorMessage(err, 'L\'action n\'a pas abouti. Réessayez.'));
  }
}
