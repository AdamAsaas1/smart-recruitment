import { DatePipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { NotificationStore } from '../core/notification-store';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe, RouterLink],
  template: `
    <section class="panel">
      <div class="row between">
        <h1>Notifications</h1>
        @if (store.unread()) {
          <button type="button" class="btn ghost" [disabled]="store.saving()" (click)="store.markRead()">Tout marquer comme lu</button>
        }
      </div>
      <div class="row filters" role="group" aria-label="Filtrer les notifications">
        <button class="btn" [class.ghost]="onlyUnread()" [attr.aria-pressed]="!onlyUnread()" (click)="onlyUnread.set(false)">Toutes</button>
        <button class="btn" [class.ghost]="!onlyUnread()" [attr.aria-pressed]="onlyUnread()" (click)="onlyUnread.set(true)">Non lues ({{ store.unread() }})</button>
      </div>
      @if (store.error()) { <p class="error" role="alert">{{ store.error() }}</p> }
      @if (store.loading()) { <p role="status">Chargement…</p> }
      @else {
        <ul class="list">
          @for (n of visible(); track n.id) {
            <li [class.unread]="!n.readFlag">
              <div class="row between">
                <strong>{{ n.title }}</strong>
                <time class="muted" [attr.datetime]="n.createdAt">{{ n.createdAt | date:'dd/MM/yyyy à HH:mm' }}</time>
              </div>
              <p>{{ n.message }}</p>
              <div class="row between">
                <a [routerLink]="recruiter ? '/recruteur' : '/candidatures'"
                   [queryParams]="recruiter && n.applicationId ? { candidature: n.applicationId } : {}"
                   (click)="store.markRead(n)">{{ recruiter ? 'Examiner la candidature' : n.type.startsWith('INTERVIEW') ? 'Voir mes entretiens' : 'Voir mes candidatures' }}</a>
                @if (!n.readFlag) {
                  <button class="read" [disabled]="store.saving()" (click)="store.markRead(n)">Marquer comme lue</button>
                }
              </div>
            </li>
          } @empty {
            @if (!store.error()) {
              <li class="muted">{{ onlyUnread() ? 'Toutes vos notifications sont lues.' : 'Vous n’avez pas encore de notification.' }}</li>
            }
          }
        </ul>
      }
    </section>
  `,
  styles: [`
    h1 { margin:0; }
    .filters { margin:20px 0; }
    .filters button { border-radius:20px; font-size:.9rem; padding:6px 16px; }
    .list li { padding:18px; overflow-wrap:anywhere; }
    .unread { background:#eff6ff; border-left:4px solid #2563eb; }
    time, .read { font-size:.9rem; }
    p { margin:8px 0 14px; }
    a, .read { color:#1d4ed8; }
    .read { background:transparent; border:0; cursor:pointer; font-weight:600; }
    .read:hover { text-decoration:underline; }
  `]
})
export class Notifications {
  store = inject(NotificationStore);
  recruiter = inject(AuthService).hasRole('RECRUITER');
  onlyUnread = signal(false);
  visible = computed(() => this.store.items().filter(n => !this.onlyUnread() || !n.readFlag));
}
