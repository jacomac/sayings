import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { SayingList } from './saying-list.component';

describe('SayingList', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'sayings', component: SayingList }]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('restores filters from the URL and cancels stale searches on navigation', async () => {
    const harness = await RouterTestingHarness.create();
    await harness.navigateByUrl('/sayings?q=oil&languageId=6', SayingList);
    const oldLanguages = http.expectOne('/api/languages');
    const oldSearch = http.expectOne(
      (req) => req.url === '/api/sayings' && req.params.get('q') === 'oil',
    );
    const list = await harness.navigateByUrl(
      '/sayings?q=Bäume&languageId=2&languageId=0&page=1&size=20',
      SayingList,
    );
    expect(oldLanguages.cancelled).toBe(true);
    expect(oldSearch.cancelled).toBe(true);
    http.expectOne('/api/languages').flush([]);
    const search = http.expectOne(
      (req) => req.url === '/api/sayings' && req.params.get('q') === 'Bäume',
    );
    expect(search.request.params.getAll('languageId')).toEqual(['2', '0']);
    expect(list.languageIds()).toEqual([2, 0]);
    expect(search.request.params.get('page')).toBe('1');
    expect(search.request.params.get('size')).toBe('20');
    search.flush({ items: [], totalElements: 0, page: 1, size: 10, totalPages: 0 });
    harness.detectChanges();
    expect(harness.routeNativeElement?.textContent).toContain('No sayings found');
  });

  it('shows an error instead of sending invalid URL IDs', async () => {
    const harness = await RouterTestingHarness.create('/sayings?languageId=2&languageId=abc');
    expect(harness.routeNativeElement?.textContent).toContain('Invalid search parameters');
    http.expectNone((req) => req.url.startsWith('/api/'));
  });
});
