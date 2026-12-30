import { Component, DestroyRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { CaptchaSolution, Language } from '../models';
import { SayingsCaptcha } from '../captcha/captcha.component';
import { LanguageFlag } from '../language-flag/language-flag.component';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { errorMessage, SayingsApi } from '../sayings-api.service';

@Component({
  selector: 'sayings-form',
  imports: [
    ReactiveFormsModule,
    RouterLink,
    SayingsCaptcha,
    LanguageFlag,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatSelectModule,
    MatProgressBarModule,
  ],
  templateUrl: './saying-form.component.html',
  styleUrl: './saying-form.component.scss',
})
export class SayingForm {
  private readonly api = inject(SayingsApi);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  readonly languages = signal<Language[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly isEnglish = signal(false);
  readonly captchaSolution = signal<CaptchaSolution | null>(null);
  private readonly captchaComponent = viewChild(SayingsCaptcha);
  readonly form = new FormGroup({
    originalText: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(11), Validators.maxLength(499)],
    }),
    translatedText: new FormControl('', { nonNullable: true }),
    languageId: new FormControl<number | null>(null, Validators.required),
    meaning: new FormControl('', {
      nonNullable: true,
      validators: [Validators.required, Validators.minLength(21), Validators.maxLength(64999)],
    }),
    email: new FormControl('', {
      nonNullable: true,
      validators: [Validators.email, Validators.maxLength(244)],
    }),
    relatedSayingId: new FormControl<number | null>(null, Validators.min(1)),
  });

  constructor() {
    this.updateTranslationValidation();
    this.form.controls.languageId.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => this.updateTranslationValidation());
    this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((params) => {
      const rawId = params.get('relatedSayingId');
      const id = rawId === null ? null : Number(rawId);
      if (id !== null && (!Number.isSafeInteger(id) || id < 1)) {
        this.error.set('Invalid related saying ID. Please enter a valid ID or leave it empty.');
        this.form.controls.relatedSayingId.setValue(null);
      } else {
        this.form.controls.relatedSayingId.setValue(id);
      }
    });
    this.api
      .languages()
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (languages) => {
          this.languages.set(languages);
          this.loading.set(false);
        },
        error: (error: unknown) => {
          this.error.set(errorMessage(error));
          this.loading.set(false);
        },
      });
  }

  private updateTranslationValidation() {
    const english = this.form.controls.languageId.value === 1;
    this.isEnglish.set(english);
    this.form.controls.originalText.setValidators([
      Validators.required,
      Validators.minLength(11),
      Validators.maxLength(english ? 255 : 499),
    ]);
    this.form.controls.originalText.updateValueAndValidity({ emitEvent: false });
    this.form.controls.translatedText.setValidators(
      english ? [] : [Validators.required, Validators.minLength(11), Validators.maxLength(255)],
    );
    this.form.controls.translatedText.updateValueAndValidity({ emitEvent: false });
  }

  invalid(field: keyof typeof this.form.controls) {
    const control = this.form.controls[field];
    return control.touched && control.invalid;
  }

  submit() {
    if (this.saving()) {
      return;
    }
    this.error.set('');
    const controls = this.form.controls;
    for (const name of ['originalText', 'translatedText', 'meaning', 'email'] as const) {
      controls[name].setValue(controls[name].value.trim());
    }
    this.form.markAllAsTouched();
    const value = this.form.getRawValue();
    if (
      this.form.invalid ||
      value.languageId === null ||
      (value.relatedSayingId !== null && !Number.isSafeInteger(value.relatedSayingId))
    ) {
      this.error.set('Please check the highlighted fields and enter whole-number IDs.');
      return;
    }
    const captcha = this.captchaSolution();
    if (!captcha) {
      this.error.set('Please enter all six characters from the verification image.');
      return;
    }
    this.saving.set(true);
    this.api
      .create({
        ...value,
        languageId: value.languageId,
        translatedText: this.isEnglish() ? null : value.translatedText,
        email: value.email || null,
        captcha,
      })
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (created) => {
          this.saving.set(false);
          void this.router.navigate(['/sayings', created.saying.id]);
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.error.set(errorMessage(error));
          this.captchaSolution.set(null);
          this.captchaComponent()?.refresh();
        },
      });
  }
}
