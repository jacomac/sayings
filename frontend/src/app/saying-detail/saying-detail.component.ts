import { Component, computed, DestroyRef, inject, signal, viewChild } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { catchError, of, skip, startWith, Subject, switchMap, takeUntil, tap } from 'rxjs';
import { CaptchaSolution, Language, SayingDetails } from '../models';
import { LanguageFilter } from '../language-filter/language-filter.component';
import { LanguageFlag } from '../language-flag/language-flag.component';
import { SayingsCaptcha } from '../captcha/captcha.component';
import { MatButtonModule } from '@angular/material/button';
import { MatCardModule } from '@angular/material/card';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { errorMessage, SayingsApi } from '../sayings-api.service';
import { SayingCard } from '../saying-card/saying-card.component';

@Component({
  selector: 'sayings-detail',
  imports: [
    RouterLink,
    ReactiveFormsModule,
    SayingCard,
    LanguageFilter,
    LanguageFlag,
    SayingsCaptcha,
    MatButtonModule,
    MatCardModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
  ],
  templateUrl: './saying-detail.component.html',
  styleUrl: './saying-detail.component.scss',
})
export class SayingDetail {
  private readonly api = inject(SayingsApi);
  private readonly route = inject(ActivatedRoute);
  private readonly destroyRef = inject(DestroyRef);
  private readonly reload = new Subject<void>();
  readonly details = signal<SayingDetails | null>(null);
  readonly languageIds = signal<number[]>([]);
  readonly relatedLanguages = computed(() => {
    const languages = new Map<number, Language>();
    for (const { language } of this.details()?.relatedSayings ?? []) {
      const count = languages.get(language.id)?.numberOfEntries ?? 0;
      languages.set(language.id, { ...language, numberOfEntries: count + 1 });
    }
    return [...languages.values()].sort((a, b) => a.name.localeCompare(b.name));
  });
  readonly related = computed(() => {
    const ids = this.languageIds();
    const sayings = this.details()?.relatedSayings ?? [];
    return ids.length ? sayings.filter((s) => ids.includes(s.language.id)) : sayings;
  });
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  readonly relationError = signal('');
  readonly success = signal('');
  readonly captchaSolution = signal<CaptchaSolution | null>(null);
  private readonly captchaComponent = viewChild(SayingsCaptcha);
  readonly relatedId = new FormControl<number | null>(null, [
    Validators.required,
    Validators.min(1),
  ]);
  readonly relationForm = new FormGroup({ relatedId: this.relatedId });

  constructor() {
    this.route.paramMap
      .pipe(
        switchMap((params) => {
          this.details.set(null);
          this.languageIds.set([]);
          this.relationError.set('');
          this.success.set('');
          this.captchaSolution.set(null);
          this.saving.set(false);
          this.relatedId.reset();
          const id = Number(params.get('id'));
          if (!Number.isSafeInteger(id) || id < 1) {
            this.error.set('Invalid saying ID.');
            this.loading.set(false);
            return of(null);
          }
          return this.reload.pipe(
            // Fetch once on navigation and again after connecting a saying.
            startWith(undefined),
            tap(() => {
              this.loading.set(true);
              this.error.set('');
            }),
            switchMap(() =>
              this.api.details(id).pipe(
                catchError((error: unknown) => {
                  this.error.set(errorMessage(error));
                  return of(null);
                }),
              ),
            ),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((details) => {
        this.details.set(details);
        this.loading.set(false);
      });
  }

  connect() {
    if (this.saving()) {
      return;
    }
    const details = this.details();
    const relatedId = this.relatedId.value;
    this.relatedId.markAsTouched();
    this.relationError.set('');
    this.success.set('');
    if (
      !details ||
      this.relatedId.invalid ||
      relatedId === null ||
      !Number.isSafeInteger(relatedId)
    ) {
      this.relationError.set('Enter a positive, whole-number saying ID.');
      return;
    }
    if (relatedId === details.saying.id) {
      this.relationError.set('A saying cannot be related to itself.');
      return;
    }
    const captcha = this.captchaSolution();
    if (!captcha) {
      this.relationError.set('Please enter all six characters from the verification image.');
      return;
    }
    this.saving.set(true);
    this.api
      .connect(details.saying.id, relatedId, captcha)
      .pipe(takeUntil(this.route.paramMap.pipe(skip(1))), takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: () => {
          this.saving.set(false);
          this.success.set('The sayings are now connected in both directions.');
          this.relatedId.reset();
          this.captchaSolution.set(null);
          this.captchaComponent()?.refresh();
          this.reload.next();
        },
        error: (error: unknown) => {
          this.saving.set(false);
          this.relationError.set(errorMessage(error));
          this.captchaSolution.set(null);
          this.captchaComponent()?.refresh();
        },
      });
  }
}
