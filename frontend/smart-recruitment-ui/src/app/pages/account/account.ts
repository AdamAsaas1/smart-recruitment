import { Component, inject, signal } from '@angular/core';
import { LabelPipe } from '../../core/labels';
import { AuthService, UserResponse } from '../../core/auth.service';

@Component({
  selector: 'app-account',
  imports: [LabelPipe],
  templateUrl: './account.html',
  styleUrl: './account.css'
})
export class Account {

  private auth = inject(AuthService);

  user = signal<UserResponse | null>(null);
  error = signal('');

  constructor() {
    this.auth.me().subscribe({
      next: data => this.user.set(data),
      error: () => this.error.set('Impossible de charger votre compte. Êtes-vous connecté ?')
    });
  }
}
