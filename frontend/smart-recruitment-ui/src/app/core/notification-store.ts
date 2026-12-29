import { computed, effect, inject, Injectable, signal } from '@angular/core';
import { catchError, EMPTY, exhaustMap, finalize, Subject, switchMap, timer } from 'rxjs';
import { Api, AppNotification } from './api';
import { AuthService } from './auth.service';

@Injectable({ providedIn: 'root' })
export class NotificationStore {
  private auth = inject(AuthService);
  private api = inject(Api);
  private refresh = new Subject<void>();
  items = signal<AppNotification[]>([]);
  unread = computed(() => this.items().filter(item => !item.readFlag).length);
  loading = signal(false);
  saving = signal(false);
  error = signal('');

  constructor() {
    effect(cleanup => {
      const connected = this.auth.hasRole('CANDIDATE') || this.auth.hasRole('RECRUITER');
      this.items.set([]);
      this.error.set('');
      this.loading.set(connected);
      if (!connected) return;
      const subscription = this.refresh.pipe(
        switchMap(() => timer(0, 15000).pipe(
          exhaustMap(() => this.api.notifications().pipe(catchError(() => {
            this.loading.set(false);
            this.error.set('Actualisation impossible. Nouvelle tentative dans 15 secondes.');
            return EMPTY;
          })))
        ))
      ).subscribe(items => {
        this.items.set(items);
        this.error.set('');
        this.loading.set(false);
      });
      this.refresh.next();
      cleanup(() => subscription.unsubscribe());
    });
  }

  markRead(item?: AppNotification) {
    if (item?.readFlag || this.saving()) return;
    const token = this.auth.getToken();
    this.saving.set(true);
    this.api.readNotification(item?.id).pipe(finalize(() => this.saving.set(false))).subscribe({
      next: () => {
        if (token !== this.auth.getToken()) return;
        this.items.update(list => list.map(n => !item || n.id === item.id ? {...n, readFlag: true} : n));
        this.refresh.next();
      },
      error: () => {
        if (token === this.auth.getToken()) this.error.set('Impossible de marquer les notifications comme lues.');
      }
    });
  }
}
