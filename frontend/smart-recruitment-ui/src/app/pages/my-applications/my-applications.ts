import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { timer, exhaustMap, catchError, EMPTY, Observable } from 'rxjs';
import { DestroyRef } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NotificationStore } from '../../core/notification-store';
import { Api, Interview, JobApplication, errorMessage } from '../../core/api';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-my-applications', imports: [DatePipe, RouterLink, LabelPipe], templateUrl: './my-applications.html' })
export class MyApplications {
  private api = inject(Api);

  applications = signal<JobApplication[] | null>(null);
  interviews = signal<Interview[]>([]);
  inbox = inject(NotificationStore);
  error = signal('');

  private destroyRef = inject(DestroyRef);

  constructor() {
    this.refresh(this.api.myApplications(), list => this.applications.set(list));
    this.api.myProfile().subscribe({
      next: profile => {
        this.refresh(this.api.interviews('candidate', profile.id), list => this.interviews.set(list));
      },
      error: err => { if (err.status !== 404) this.error.set('Profil indisponible.'); }
    });
  }

  private refresh<T>(query: Observable<T>, done: (value: T) => void) {
    timer(0, 15000).pipe(
      exhaustMap(() => query.pipe(catchError(err => {
        this.error.set(errorMessage(err, 'Actualisation temporairement indisponible.'));
        return EMPTY;
      }))),
      takeUntilDestroyed(this.destroyRef)
    ).subscribe(done);
  }
}
