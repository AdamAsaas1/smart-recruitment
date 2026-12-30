import { Routes } from '@angular/router';
import { Login } from './pages/login/login';
import { authGuard, roleGuard } from './core/auth-guard';

export const routes: Routes = [
  { path: 'notifications', loadComponent: () => import('./pages/notifications').then(m => m.Notifications), canActivate: [authGuard] },
  { path: 'offres', loadComponent: () => import('./pages/offers/offers').then(m => m.Offers) },
  { path: 'offres/:id', loadComponent: () => import('./pages/offer-detail/offer-detail').then(m => m.OfferDetail) },
  { path: 'offres/:id/analyse', loadComponent: () => import('./pages/cv-analysis/cv-analysis').then(m => m.CvAnalysisPage), canActivate: [roleGuard('CANDIDATE')] },
  { path: 'recommandations', loadComponent: () => import('./pages/recommendations/recommendations').then(m => m.Recommendations), canActivate: [roleGuard('CANDIDATE')] },
  { path: 'login', component: Login },
  { path: 'inscription', loadComponent: () => import('./pages/register/register').then(m => m.Register) },
  { path: 'compte', loadComponent: () => import('./pages/account/account').then(m => m.Account), canActivate: [authGuard] },
  { path: 'profil', loadComponent: () => import('./pages/profile/profile').then(m => m.Profile), canActivate: [roleGuard('CANDIDATE')] },
  { path: 'candidatures', loadComponent: () => import('./pages/my-applications/my-applications').then(m => m.MyApplications), canActivate: [roleGuard('CANDIDATE')] },
  { path: 'recruteur', loadComponent: () => import('./pages/recruiter/recruiter').then(m => m.RecruiterDashboard), canActivate: [roleGuard('RECRUITER')] },
  { path: '', redirectTo: 'offres', pathMatch: 'full' },
  { path: '**', redirectTo: 'offres' }
];
