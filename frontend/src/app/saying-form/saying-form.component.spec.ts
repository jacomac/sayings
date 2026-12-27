import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting, HttpTestingController } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { SayingForm } from './saying-form.component';

describe('SayingForm', () => {
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [SayingForm],
      providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
  });
  afterEach(() => http.verify());

  function createForm() {
    const fixture = TestBed.createComponent(SayingForm);
    http.expectOne('/api/languages').flush([
      { id: 1, name: 'English', numberOfEntries: 1 },
      { id: 2, name: 'German', numberOfEntries: 5 },
    ]);
    return fixture;
  }

  it('requires a translation only for non-English contributions', () => {
    const fixture = createForm();
    const component = fixture.componentInstance;
    component.form.patchValue({
      originalText: 'A stitch in time saves nine.',
      languageId: 1,
      meaning: 'Acting promptly avoids much more work later.',
    });
    expect(component.form.valid).toBe(true);
    component.form.controls.languageId.setValue(2);
    expect(component.form.controls.translatedText.invalid).toBe(true);
    component.form.controls.translatedText.setValue('A stitch in time saves nine.');
    expect(component.form.valid).toBe(true);
  });

  it('submits trimmed data and prevents duplicate submissions while saving', () => {
    const fixture = createForm();
    const component = fixture.componentInstance;
    component.form.patchValue({
      originalText: '  A stitch in time saves nine.  ',
      languageId: 1,
      meaning: 'Acting promptly avoids much more work later.',
      relatedSayingId: 3,
    });
    component.submit();
    component.submit();
    const request = http.expectOne('/api/sayings');
    expect(request.request.body).toEqual({
      originalText: 'A stitch in time saves nine.',
      languageId: 1,
      translatedText: null,
      meaning: 'Acting promptly avoids much more work later.',
      email: null,
      relatedSayingId: 3,
    });
    request.flush(
      { detail: 'This saying already exists.' },
      { status: 409, statusText: 'Conflict' },
    );
    expect(component.error()).toBe('This saying already exists.');
    expect(component.saving()).toBe(false);
  });

  it('rejects whitespace-only original text and fractional relation IDs without sending', () => {
    const fixture = createForm();
    const component = fixture.componentInstance;
    component.form.patchValue({
      originalText: '                  ',
      languageId: 1,
      meaning: 'Acting promptly avoids much more work later.',
      relatedSayingId: 1.5,
    });
    component.submit();
    http.expectNone('/api/sayings');
    expect(component.error()).toContain('check');
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('check');
  });
});
