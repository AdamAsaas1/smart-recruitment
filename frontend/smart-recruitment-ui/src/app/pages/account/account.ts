import { Component, inject, signal } from '@angular/core';
import { LabelPipe } from '../../core/labels';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api, Recruiter } from '../../core/api';
import { AuthService, UserResponse } from '../../core/auth.service';

@Component({
  selector: 'app-account',
  imports: [LabelPipe, FormsModule, RouterLink],
  templateUrl: './account.html',
  styleUrl: './account.css'
})
export class Account {

  private auth = inject(AuthService);
  private api = inject(Api);
  recruiter = signal<Recruiter | null>(null);
  profileError = signal('');
  busy = signal(false);
  message = signal('');
  problem = signal('');
  current = '';
  password = '';
  confirm = '';

  save() {
    if (this.busy()) return;
    this.message.set('');
    this.problem.set('');
    if (this.password !== this.confirm) return this.problem.set('Les mots de passe diffèrent.');
    if (this.current === this.password) return this.problem.set('Choisis un mot de passe différent.');
    this.busy.set(true);
    this.auth.changePassword(this.current, this.password).subscribe({
      next: () => {
        this.current = this.password = this.confirm = '';
        this.busy.set(false);
        this.message.set('Mot de passe modifié.');
      },
      error: err => {
        this.busy.set(false);
        this.problem.set(err.status === 403 ? 'Mot de passe actuel incorrect.' : err.status === 400
          ? 'Choisis un mot de passe différent de 8 caractères minimum et 72 octets maximum.' : 'Modification impossible. Réessaie dans un instant.');
      }
    });
  }

  user = signal<UserResponse | null>(null);
  error = signal('');

  constructor() {
    this.auth.me().subscribe({
      next: data => {
        this.user.set(data);
        if (data.role === 'RECRUITER') this.api.myRecruiter().subscribe({
          next: profile => this.recruiter.set(profile),
          error: err => this.profileError.set(err.status === 404 ? 'Profil à compléter.' : 'Profil indisponible.')
        });
      },
      error: () => this.error.set('Impossible de charger votre compte. Êtes-vous connecté ?')
    });
  }
}
