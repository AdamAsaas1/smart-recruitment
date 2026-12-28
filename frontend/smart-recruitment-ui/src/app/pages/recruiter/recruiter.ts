import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Observable, forkJoin, map, of, switchMap } from 'rxjs';
import { Api, Company, Interview, JobApplication, JobOffer, Recruiter, errorMessage } from '../../core/api';
import { AuthService } from '../../core/auth.service';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-recruiter', imports: [ReactiveFormsModule, DatePipe, LabelPipe], templateUrl: './recruiter.html', styleUrl: './recruiter.css' })
export class RecruiterDashboard {
  private api = inject(Api);
  private auth = inject(AuthService);
  private fb = inject(FormBuilder).nonNullable;

  readonly statuses = ['SUBMITTED', 'IN_REVIEW', 'INTERVIEW', 'ACCEPTED', 'REJECTED'];

  recruiter = signal<Recruiter | null>(null);
  needsProfile = signal(false);
  companies = signal<Company[]>([]);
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

  profileForm = this.fb.group({
    firstName: ['', Validators.required], lastName: ['', Validators.required],
    position: [''], companyId: ['', Validators.required]
  });
  offerForm = this.fb.group({
    title: ['', Validators.required], description: ['', [Validators.required, Validators.maxLength(4000)]], location: [''],
    contractType: ['CDI'], remoteMode: ['HYBRID'], requiredSkills: [''], publishImmediately: [true]
  });
  interviewForm = this.fb.group({
    scheduledAt: ['', Validators.required], durationMinutes: [45, Validators.min(15)], mode: ['VIDEO'], meetingLinkOrLocation: ['']
  });

  constructor() {
    this.api.myRecruiter().subscribe({
      next: recruiter => this.open(recruiter),
      error: err => {
        if (err.status !== 404) return this.fail(err);
        this.needsProfile.set(true);
        this.run(this.api.companies(), list => this.companies.set(list));
      }
    });
  }

  saveProfile(): void {
    if (this.profileForm.invalid) return this.profileForm.markAllAsTouched();
    const value = this.profileForm.getRawValue();
    this.run(this.auth.me().pipe(switchMap(user =>
      this.api.createRecruiter({ ...value, companyId: Number(value.companyId), email: user.email }))),
      recruiter => { this.needsProfile.set(false); this.open(recruiter); });
  }

  applicationsOf(offer: JobOffer): JobApplication[] {
    return this.applications().filter(a => a.offerId === offer.id);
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

  schedule(): void {
    if (this.interviewForm.invalid) return this.interviewForm.markAllAsTouched();
    const application = this.planning()!;
    const value = this.interviewForm.getRawValue();
    this.error.set('');
    this.api.scheduleInterview({
      ...value, scheduledAt: new Date(value.scheduledAt).toISOString(), applicationId: application.id, jobOfferId: application.offerId,
      candidateId: application.candidateId, candidateEmail: application.candidateEmail, recruiterId: this.recruiter()!.id
    }).subscribe({
      next: interview => {
        this.interviews.update(list => [...list, interview]);
        this.planning.set(null);
        this.interviewForm.reset();
        if (application.status !== 'INTERVIEW') this.changeStatus(application, 'INTERVIEW');
        this.message.set('Entretien planifié, le candidat est prévenu.');
      },
      error: err => err.status === 409 ? this.error.set('Vous avez déjà un entretien à cette heure.') : this.fail(err)
    });
  }

  private open(recruiter: Recruiter): void {
    this.recruiter.set(recruiter);
    this.run(this.api.interviews('recruiter', recruiter.id), list => this.interviews.set(list));
    this.run(this.api.offers().pipe(
      map(offers => offers.filter(o => o.companyId === recruiter.company?.id)),
      switchMap(offers => (offers.length ? forkJoin(offers.map(o => this.api.offerApplications(o.id))) : of([] as JobApplication[][]))
        .pipe(map(lists => ({ offers, applications: lists.flat() }))))
    ), data => { this.offers.set(data.offers); this.applications.set(data.applications); });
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
