import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';

export interface JobOffer {
  id: number; title: string; description: string; companyId: number; companyName: string | null;
  recruiterId: number | null; location: string | null; contractType: string; remoteMode: string;
  salaryMin: number | null; salaryMax: number | null; requiredSkills: string[];
  status: 'DRAFT' | 'PUBLISHED' | 'EXPIRED' | 'CLOSED'; expiresAt: string | null;
}
export interface Company { id: number; name: string; }
export interface Recruiter { id: number; firstName: string; lastName: string; email: string; company: Company | null; }
export interface Candidate {
  id: number; firstName: string; lastName: string; email: string;
  phone: string | null; city: string | null; skills: string[];
}
export interface Cv { id: number; fileName: string; uploadedAt: string; submitted: boolean; }
/** Critères de l'offre documentés par le CV. percent est null si l'offre ou le CV est trop pauvre. */
export interface Coverage { total: number; documented: number; toClarify: number; notMentioned: number; percent: number | null; }
export interface AnalysisReport {
  mode: string; summary: string; coverage: Coverage; limits: string[]; notes: string[]; notEvaluated: string[];
  criteria: { label: string; source: string; priority: string; conclusion: string; quote: string | null; advice: string }[];
  improvements: Improvement[];
}
/** kind et ifNone manquent dans les rapports faits avant l'étape 3. */
export interface Improvement {
  label: string; asked: string; inCv: string | null; action: string; question: string | null; kind?: string; ifNone?: string;
}
export interface CriterionChange { label: string; before: string; after: string; }
export interface CvComparison {
  before: CvAnalysis; after: CvAnalysis; comparable: boolean;
  documented: CriterionChange[]; remaining: CriterionChange[]; lost: CriterionChange[];
}
export interface Reformulation { text: string; mode: string; warning: string | null; notice: string | null; }
export interface CvAnalysis { id: number; offerId: number; cvId: number; cvFileName: string; createdAt: string; report: AnalysisReport; }
export interface RecommendedOffer { offerId: number; title: string; companyName: string | null; coverage: Coverage; strengths: string[]; }
export interface JobApplication {
  id: number; offerId: number; candidateId: number; status: string; coverLetter: string | null; appliedAt: string;
  jobTitle: string | null; candidateName: string | null; candidateEmail: string | null; cvFileName: string | null;
}
export interface Interview {
  id: number; applicationId: number; scheduledAt: string; durationMinutes: number; mode: string;
  meetingLinkOrLocation: string | null; status: string;
}
export interface AppNotification { id: number; title: string; message: string; readFlag: boolean; createdAt: string; }

/** Tous les appels passent par le Gateway (/api). */
@Injectable({ providedIn: 'root' })
export class Api {
  private http = inject(HttpClient);

  offers() { return this.http.get<JobOffer[]>('/api/jobs'); }
  offer(id: number) { return this.http.get<JobOffer>(`/api/jobs/${id}`); }
  createOffer(body: object) { return this.http.post<JobOffer>('/api/jobs', body); }
  setOfferState(id: number, action: 'publish' | 'close') { return this.http.patch<JobOffer>(`/api/jobs/${id}/${action}`, {}); }

  companies() { return this.http.get<Company[]>('/api/companies'); }
  myRecruiter() { return this.http.get<Recruiter>('/api/recruiters/me'); }
  createRecruiter(body: object) { return this.http.post<Recruiter>('/api/recruiters', body); }

  myProfile() { return this.http.get<Candidate>('/api/candidates/me'); }
  saveProfile(id: number | null, body: object) {
    return id ? this.http.put<Candidate>(`/api/candidates/${id}`, body) : this.http.post<Candidate>('/api/candidates', body);
  }
  myCvs() { return this.http.get<Cv[]>('/api/candidates/me/cvs'); }
  uploadCv(file: File) {
    const data = new FormData();
    data.append('file', file);
    return this.http.post<Cv>('/api/candidates/me/cvs', data);
  }
  deleteCv(id: number) { return this.http.delete<void>(`/api/candidates/me/cvs/${id}`); }

  analyzeCv(offerId: number, cvId: number) { return this.http.post<CvAnalysis>('/api/candidates/me/analyses', { offerId, cvId }); }
  myAnalyses(offerId: number) { return this.http.get<CvAnalysis[]>('/api/candidates/me/analyses', { params: { offerId } }); }
  compareAnalyses(before: number, after: number) {
    return this.http.get<CvComparison>('/api/candidates/me/analyses/compare', { params: { before, after } });
  }
  /** name = fournisseur d'IA externe configuré, ou null. */
  assistant() { return this.http.get<{ name: string | null }>('/api/candidates/me/assistant'); }
  reformulate(body: { criterion: string; what: string; where: string; result: string; useAi: boolean }) {
    return this.http.post<Reformulation>('/api/candidates/me/reformulations', body);
  }
  deleteAnalysis(id: number) { return this.http.delete<void>(`/api/candidates/me/analyses/${id}`); }
  recommendedOffers(cvId: number) { return this.http.get<RecommendedOffer[]>(`/api/candidates/me/cvs/${cvId}/recommended-offers`); }

  apply(body: { offerId: number; candidateId: number; cvId: number; coverLetter: string }) {
    return this.http.post<JobApplication>('/api/applications', body);
  }
  myApplications() { return this.http.get<JobApplication[]>('/api/applications/me'); }
  offerApplications(offerId: number) { return this.http.get<JobApplication[]>(`/api/applications/offer/${offerId}`); }
  setApplicationStatus(id: number, status: string) {
    return this.http.patch<JobApplication>(`/api/applications/${id}/status`, { status });
  }

  interviews(who: 'candidate' | 'recruiter', id: number) { return this.http.get<Interview[]>(`/api/interviews/${who}/${id}`); }
  scheduleInterview(body: object) { return this.http.post<Interview>('/api/interviews', body); }
  notifications(candidateId: number) { return this.http.get<AppNotification[]>(`/api/notifications/recipient/${candidateId}`); }
  readNotification(id: number) { return this.http.patch(`/api/notifications/${id}/read`, {}); }

  /** Télécharge un CV avec le token : un simple lien n'enverrait pas l'en-tête Authorization. */
  openFile(url: string, fileName: string): Observable<void> {
    return this.http.get(url, { responseType: 'blob' }).pipe(map(blob => {
      const link = document.createElement('a');
      link.href = URL.createObjectURL(blob);
      link.download = fileName;
      link.click();
      setTimeout(() => URL.revokeObjectURL(link.href), 1000);
    }));
  }
}

export function errorMessage(err: unknown, fallback: string): string {
  if (err instanceof HttpErrorResponse) {
    if (typeof err.error?.message === 'string') return err.error.message;
    if (err.status === 0 || err.status >= 502) return 'Le service ne répond pas. Réessayez dans un instant.';
  }
  return fallback;
}
