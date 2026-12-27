import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { SayingDetail } from './saying-detail.component';

describe('SayingDetail', () => {
  let http: HttpTestingController;
  const saying = {
    id: 1,
    originalText: 'A familiar proverb.',
    translatedText: 'A familiar proverb.',
    language: { id: 1, name: 'English', numberOfEntries: 1 },
    meaning: '',
  };
  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([{ path: 'sayings/:id', component: SayingDetail }]),
      ],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  function flushCaptcha(harness: RouterTestingHarness) {
    harness.detectChanges();
    http
      .expectOne('/api/captcha')
      .flush({ id: 'initial-image', imageBase64: '', expiresAt: '2026-12-27T17:00:00Z' });
  }

  it('fetches the new saying when navigating between details', async () => {
    const harness = await RouterTestingHarness.create('/sayings/1');
    http.expectOne('/api/sayings/1').flush({ saying, relatedSayings: [] });
    flushCaptcha(harness);
    await harness.navigateByUrl('/sayings/3', SayingDetail);
    http.expectOne('/api/sayings/3').flush({
      saying: { ...saying, id: 3, originalText: 'Another familiar proverb.' },
      relatedSayings: [],
    });
    flushCaptcha(harness);
    harness.detectChanges();
    expect(harness.routeNativeElement?.querySelector('h1')?.textContent).toBe(
      'Another familiar proverb.',
    );
  });

  it('rejects self-links and refreshes related sayings after connecting', async () => {
    const harness = await RouterTestingHarness.create();
    const component = await harness.navigateByUrl('/sayings/1', SayingDetail);
    http.expectOne('/api/sayings/1').flush({ saying, relatedSayings: [] });
    flushCaptcha(harness);
    component.relatedId.setValue(1);
    component.connect();
    expect(component.relationError()).toContain('itself');
    http.expectNone('/api/sayings/1/relations/1');
    component.relatedId.setValue(3);
    component.captchaSolution.set({ id: 'initial-image', answer: 'ABC234' });
    harness.detectChanges();
    const form = harness.routeNativeElement?.querySelector('form');
    const submit = new Event('submit', { bubbles: true, cancelable: true });
    form?.dispatchEvent(submit);
    expect(submit.defaultPrevented).toBe(true);
    const request = http.expectOne('/api/sayings/1/relations/3');
    expect(request.request.method).toBe('PUT');
    expect(request.request.body).toEqual({ id: 'initial-image', answer: 'ABC234' });
    request.flush(null);
    http
      .expectOne('/api/captcha')
      .flush({ id: 'fresh-image', imageBase64: '', expiresAt: '2026-12-27T17:00:00Z' });
    http.expectOne('/api/sayings/1').flush({
      saying,
      relatedSayings: [{ ...saying, id: 3 }],
    });
    expect(component.details()?.relatedSayings.length).toBe(1);
    expect(component.success()).toContain('both directions');
  });

  it('cancels a pending connection and clears verification when navigating to another saying', async () => {
    const harness = await RouterTestingHarness.create();
    const component = await harness.navigateByUrl('/sayings/1', SayingDetail);
    http.expectOne('/api/sayings/1').flush({ saying, relatedSayings: [] });
    flushCaptcha(harness);
    component.relatedId.setValue(3);
    component.captchaSolution.set({ id: 'initial-image', answer: 'ABC234' });
    component.connect();
    const pending = http.expectOne('/api/sayings/1/relations/3');
    await harness.navigateByUrl('/sayings/3', SayingDetail);
    expect(pending.cancelled).toBe(true);
    http.expectOne('/api/sayings/3').flush({ saying: { ...saying, id: 3 }, relatedSayings: [] });
    flushCaptcha(harness);
    expect(component.captchaSolution()).toBeNull();
    expect(component.saving()).toBe(false);
    expect(component.success()).toBe('');
  });
});
