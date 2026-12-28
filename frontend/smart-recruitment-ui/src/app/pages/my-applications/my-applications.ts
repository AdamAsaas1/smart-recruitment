import { DatePipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Api, AppNotification, Interview, JobApplication, errorMessage } from '../../core/api';
import { LabelPipe } from '../../core/labels';

@Component({ selector: 'app-my-applications', imports: [DatePipe, RouterLink, LabelPipe], templateUrl: './my-applications.html' })
export class MyApplications {
  private api = inject(Api);

  applications = signal<JobApplication[] | null>(null);
  interviews = signal<Interview[]>([]);
  notifications = signal<AppNotification[]>([]);
  error = signal('');

  constructor() {
    const fail = (err: unknown) => this.error.set(errorMessage(err, 'Une partie des informations n\'a pas pu être chargée.'));
    this.api.myApplications().subscribe({ next: list => this.applications.set(list), error: fail });
    this.api.myProfile().subscribe({
      next: profile => {
        this.api.interviews('candidate', profile.id).subscribe({ next: list => this.interviews.set(list), error: fail });
        this.api.notifications(profile.id).subscribe({ next: list => this.notifications.set(list), error: fail });
      },
      error: err => { if (err.status !== 404) fail(err); }
    });
  }

  markRead(notification: AppNotification): void {
    this.api.readNotification(notification.id).subscribe({
      next: () => this.notifications.update(list => list.map(n => n.id === notification.id ? { ...n, readFlag: true } : n)),
      error: err => this.error.set(errorMessage(err, 'Action impossible.'))
    });
  }
}
