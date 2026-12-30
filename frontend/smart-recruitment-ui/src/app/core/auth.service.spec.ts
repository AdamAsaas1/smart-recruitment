import { TestBed } from '@angular/core/testing';
import { provideRouter, UrlTree } from '@angular/router';
import { roleGuard } from './auth-guard';
import { AuthService } from './auth.service';

const token = (role: string, expiresInSeconds: number) =>
  `x.${btoa(JSON.stringify({ role, exp: Date.now() / 1000 + expiresInSeconds }))}.y`;

describe('AuthService et roleGuard', () => {
  function setup(value: string | null) {
    localStorage.clear();
    if (value) localStorage.setItem('token', value);
    TestBed.configureTestingModule({ providers: [provideRouter([])] });
    return TestBed.inject(AuthService);
  }
  const guard = (role: string) => TestBed.runInInjectionContext(() => roleGuard(role)({} as never, { url: '/offres/3' } as never));

  it('reconnaît le rôle du token', () => {
    const auth = setup(token('CANDIDATE', 60));
    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.hasRole('RECRUITER')).toBe(false);
    expect(guard('CANDIDATE')).toBe(true);
    expect(String(guard('RECRUITER') as UrlTree)).toBe('/offres');
  });

  it('refuse un token expiré ou illisible et garde la page demandée', () => {
    expect(setup(token('CANDIDATE', -1)).isLoggedIn()).toBe(false);
    expect(String(guard('CANDIDATE') as UrlTree)).toContain('returnUrl=%2Foffres%2F3');
    TestBed.resetTestingModule();
    expect(setup('nimporte-quoi').isLoggedIn()).toBe(false);
  });
});
