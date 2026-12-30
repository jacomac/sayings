import { provideHttpClient, HttpErrorResponse } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { errorMessage, SayingsApi } from './sayings-api.service';

describe('SayingsApi', () => {
  let api: SayingsApi;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    api = TestBed.inject(SayingsApi);
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('keeps Other (ID zero) in search filters and encodes Unicode keywords', () => {
    api.search('Bäume & trees', [0, 2], 2).subscribe();
    const request = http.expectOne((req) => req.url === '/api/sayings');
    expect(request.request.params.getAll('languageId')).toEqual(['0', '2']);
    expect(request.request.params.get('q')).toBe('Bäume & trees');
    expect(request.request.params.get('page')).toBe('2');
    request.flush({ items: [], totalElements: 0, page: 2, size: 10, totalPages: 0 });
  });

  it('surfaces API field validation and unavailable-service errors', () => {
    expect(
      errorMessage(
        new HttpErrorResponse({
          status: 400,
          error: { detail: 'Check input.', errors: { meaning: 'Too short.' } },
        }),
      ),
    ).toBe('Check input. Too short.');
    expect(errorMessage(new HttpErrorResponse({ status: 0 }))).toContain('unavailable');
  });
});
