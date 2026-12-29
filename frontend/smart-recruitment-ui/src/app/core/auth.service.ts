import { Injectable, inject, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, tap } from 'rxjs';

export interface LoginResponse {
  token: string;
  userId: number;
  role: string;
  expiresIn: number;
}

export interface UserResponse {
  id: number;
  email: string;
  role: string;
}

@Injectable({ providedIn: 'root' })
export class AuthService {

  private http = inject(HttpClient);
  private token = signal(localStorage.getItem('token'));

  login(email: string, password: string): Observable<LoginResponse> {
    return this.http.post<LoginResponse>('/api/auth/login', { email, password }).pipe(
      tap(response => {
        localStorage.setItem('token', response.token);
        this.token.set(response.token);
      })
    );
  }

  register(email: string, password: string, role: string): Observable<UserResponse> {
    return this.http.post<UserResponse>('/api/auth/register', { email, password, role });
  }

  changePassword(currentPassword: string, newPassword: string) {
    return this.http.post<void>('/api/auth/password', { currentPassword, newPassword });
  }

  me(): Observable<UserResponse> {
    return this.http.get<UserResponse>('/api/auth/me');
  }

  logout(): void {
    localStorage.removeItem('token');
    this.token.set(null);
  }

  getToken(): string | null {
    return this.token();
  }

  isLoggedIn(): boolean {
    const claims = this.claims();
    return claims !== null && claims.exp * 1000 > Date.now();
  }

  // Sert seulement à l'affichage : le backend revérifie toujours le rôle.
  hasRole(role: string): boolean {
    return this.isLoggedIn() && this.claims()?.role === role;
  }

  homeUrl(): string {
    return this.hasRole('RECRUITER') ? '/recruteur' : '/offres';
  }

  // le milieu du token contient le rôle et la date d'expiration
  private claims(): { role: string; exp: number } | null {
    try {
      const payload = this.token()!.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
      return JSON.parse(atob(payload));
    } catch {
      return null;
    }
  }
}
