import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { OfferDetail } from './offer-detail';

describe('OfferDetail', () => {
  it('envoie le CV choisi seulement après confirmation', () => {
    localStorage.setItem('token', `x.${btoa(JSON.stringify({ role: 'CANDIDATE', exp: Date.now() / 1000 + 60 }))}.y`);
    TestBed.configureTestingModule({
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting(),
        { provide: ActivatedRoute, useValue: { snapshot: { paramMap: convertToParamMap({ id: '3' }), queryParamMap: convertToParamMap({}) } } }]
    });
    const page = TestBed.createComponent(OfferDetail).componentInstance;
    const http = TestBed.inject(HttpTestingController);
    http.expectOne('/api/jobs/3').flush({ id: 3, title: 'Dev', requiredSkills: [], status: 'PUBLISHED' });
    http.expectOne('/api/applications/me').flush([]);

    page.startApply();
    http.expectOne('/api/candidates/me').flush({ id: 5 });
    http.expectOne('/api/candidates/me/cvs').flush([{ id: 8, fileName: 'v2.pdf' }, { id: 7, fileName: 'v1.pdf' }]);

    page.confirmed.set(true);
    page.select(7); // changer de CV annule la confirmation
    page.send();
    http.expectNone('/api/applications');

    page.confirmed.set(true);
    page.send();
    const request = http.expectOne('/api/applications');
    expect(request.request.body).toEqual({ offerId: 3, candidateId: 5, cvId: 7, coverLetter: '' });
    http.verify();
    localStorage.clear();
  });
});
