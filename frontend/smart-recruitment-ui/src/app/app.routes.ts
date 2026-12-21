import { Routes } from '@angular/router';
import { Login } from './pages/login/login';
import { Account } from './pages/account/account';
import { authGuard } from './core/auth-guard';

export const routes: Routes = [
  { path: 'login', component: Login },
  { path: 'compte', component: Account, canActivate: [authGuard] },
  { path: '', redirectTo: 'compte', pathMatch: 'full' },
  { path: '**', redirectTo: 'compte' }
];
