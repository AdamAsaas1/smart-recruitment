import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { CvAnalysisPage } from './cv-analysis';

const report = (percent: number | null) => ({
  mode: 'LOCAL', summary: 'Résumé', limits: percent === null ? ['Offre trop peu détaillée'] : [], notes: [], notEvaluated: [],
  coverage: { total: 2, documented: 1, toClarify: 0, notMentioned: 1, percent },
  criteria: [{ label: 'Java', source: 'Java', priority: 'REQUIRED', conclusion: 'DOCUMENTED', quote: 'API en Java', advice: 'Rien à changer.' }],
  improvements: []
});

describe('CvAnalysisPage', () => {
  function setup() {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: '3' }) } } }]
    });
    window.scrollTo = () => {};
    const fixture = TestBed.createComponent(CvAnalysisPage);
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/jobs/3').flush({ id: 3, title: 'Dev', requiredSkills: [] });
    http.expectOne('/api/candidates/me/cvs').flush([{ id: 8, fileName: 'cv.pdf', uploadedAt: '2026-12-28T10:00:00Z' }]);
    http.expectOne('/api/candidates/me/analyses?offerId=3').flush([]);
    http.expectOne('/api/candidates/me/assistant').flush({ name: null });
    return { fixture, http, page: fixture.componentInstance };
  }
  const answer = (http: HttpTestingController, percent: number | null) =>
    http.expectOne('/api/candidates/me/analyses').flush({ id: 1, offerId: 3, cvId: 8, cvFileName: 'cv.pdf', createdAt: '2026-12-28T10:00:00Z', report: report(percent) });

  it('affiche les extraits et garde le CV pour postuler', async () => {
    const { fixture, http, page } = setup();
    page.analyze();
    answer(http, 50);
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    expect(html.textContent).toContain('« API en Java »');
    expect(html.textContent).toContain('Couverture des critères de l\'offre : 50 %');
    expect(html.querySelector('a.btn')?.getAttribute('href')).toBe('/offres/3?cv=8');
    http.verify(); // aucune candidature envoyée
  });

  it('cache le pourcentage quand l\'offre est trop vague', async () => {
    const { fixture, http, page } = setup();
    page.analyze();
    answer(http, null);
    await fixture.whenStable();
    const text = (fixture.nativeElement as HTMLElement).textContent;
    expect(text).toContain('Offre trop peu détaillée');
    expect(text).not.toContain('%');
  });

  it('explique un fichier illisible', () => {
    const { http, page } = setup();
    page.analyze();
    http.expectOne('/api/candidates/me/analyses').flush({ message: 'Aucun texte lisible' }, { status: 422, statusText: 'Unprocessable Entity' });
    expect(page.error()).toBe('Aucun texte lisible');
    expect(page.loading()).toBe('');
  });

  it('propose une ligne modifiable sans envoyer la réponse à une IA', async () => {
    const { fixture, http, page } = setup();
    page.analyze();
    http.expectOne('/api/candidates/me/analyses').flush({ id: 1, offerId: 3, cvId: 8, cvFileName: 'cv.pdf', createdAt: '2026-12-28T10:00:00Z',
      report: { ...report(50), improvements: [{ label: 'Kafka', asked: 'Kafka', inCv: null, action: 'Ajoutez un exemple.', question: null, kind: 'SKILL', ifNone: 'Apprenez Kafka.' }] } });
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    const click = async (text: string) => {
      [...html.querySelectorAll('button')].find(b => b.textContent?.includes(text))!.click();
      await fixture.whenStable();
    };
    await click('pas cette expérience');
    expect(html.textContent).toContain('Apprenez Kafka.');

    await click('Répondre');
    const what = html.querySelectorAll<HTMLInputElement>('app-improvement input')[1];
    what.value = 'envoi avec Kafka';
    what.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    await click('Proposer une ligne');
    const request = http.expectOne('/api/candidates/me/reformulations');
    expect(request.request.body).toEqual({ criterion: 'Kafka', what: 'envoi avec Kafka', where: '', result: '', useAi: false });
    request.flush({ text: 'Envoi avec Kafka', mode: 'LOCAL', warning: null, notice: null });
    await fixture.whenStable();
    expect(html.querySelector('textarea')?.value).toBe('Envoi avec Kafka');
  });

  it('compare la dernière analyse avec celle du CV précédent', async () => {
    const { fixture, http, page } = setup();
    const analysis = (id: number, cvId: number) => ({ id, offerId: 3, cvId, cvFileName: `v${cvId}.pdf`, createdAt: '2026-12-28T10:00:00Z', report: report(50) });
    page.history.set([analysis(3, 9), analysis(2, 9), analysis(1, 8)]);
    await fixture.whenStable();
    const html = fixture.nativeElement as HTMLElement;
    [...html.querySelectorAll('button')].find(b => b.textContent === 'Comparer')!.click();
    http.expectOne('/api/candidates/me/analyses/compare?before=1&after=3').flush({ before: analysis(1, 8), after: analysis(3, 9), comparable: true,
      documented: [{ label: 'Docker', before: 'TO_CLARIFY', after: 'DOCUMENTED' }], remaining: [], lost: [] });
    await fixture.whenStable();
    expect(html.textContent).toContain('Docker : À préciser → Documenté');
  });
});
