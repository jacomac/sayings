import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { CaptchaSolution } from '../models';
import { SayingsCaptcha } from './captcha.component';

describe('SayingsCaptcha', () => {
  let http: HttpTestingController;
  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [SayingsCaptcha],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  it('emits only complete solutions and clears them when refreshing', () => {
    const fixture = TestBed.createComponent(SayingsCaptcha);
    const solutions: (CaptchaSolution | null)[] = [];
    fixture.componentInstance.solution.subscribe((solution) => solutions.push(solution));
    http
      .expectOne('/api/captcha')
      .flush({ id: 'first', imageBase64: '', expiresAt: '2026-12-27T17:00:00Z' });
    fixture.componentInstance.answer.setValue('abc');
    expect(solutions.at(-1)).toBeNull();
    fixture.componentInstance.answer.setValue('aBC234');
    expect(solutions.at(-1)).toEqual({ id: 'first', answer: 'aBC234' });
    fixture.componentInstance.refresh();
    expect(solutions.at(-1)).toBeNull();
    expect(fixture.componentInstance.answer.value).toBe('');
    http
      .expectOne('/api/captcha')
      .flush({ id: 'second', imageBase64: '', expiresAt: '2026-12-27T17:00:00Z' });
    fixture.componentInstance.answer.setValue('DEF567');
    expect(solutions.at(-1)).toEqual({ id: 'second', answer: 'DEF567' });
  });

  it('cancels stale images and surfaces rate-limit failures', () => {
    const fixture = TestBed.createComponent(SayingsCaptcha);
    const first = http.expectOne('/api/captcha');
    fixture.componentInstance.refresh();
    expect(first.cancelled).toBe(true);
    http.expectOne('/api/captcha').flush({}, { status: 429, statusText: 'Too Many Requests' });
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain(
      'Too many requests',
    );
    expect(fixture.componentInstance.challenge()).toBeNull();
  });
});
