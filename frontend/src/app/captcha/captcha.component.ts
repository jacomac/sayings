import { Component, DestroyRef, inject, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { MatProgressBarModule } from '@angular/material/progress-bar';
import { catchError, of, startWith, Subject, switchMap } from 'rxjs';
import { CaptchaChallenge, CaptchaSolution } from '../models';
import { errorMessage, SayingsApi } from '../sayings-api.service';

@Component({
  selector: 'sayings-captcha',
  imports: [
    ReactiveFormsModule,
    MatButtonModule,
    MatFormFieldModule,
    MatInputModule,
    MatProgressBarModule,
  ],
  templateUrl: './captcha.component.html',
  styleUrl: './captcha.component.scss',
})
export class SayingsCaptcha {
  private readonly api = inject(SayingsApi);
  private readonly destroyRef = inject(DestroyRef);
  private readonly refreshRequests = new Subject<void>();
  readonly solution = output<CaptchaSolution | null>();
  readonly challenge = signal<CaptchaChallenge | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly answer = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.pattern(/^[a-zA-Z2-9]{6}$/)],
  });

  constructor() {
    this.refreshRequests
      .pipe(
        startWith(undefined),
        switchMap(() => {
          this.loading.set(true);
          this.error.set('');
          this.challenge.set(null);
          this.answer.reset();
          this.solution.emit(null);
          return this.api.captcha().pipe(
            catchError((error: unknown) => {
              this.error.set(errorMessage(error));
              return of(null);
            }),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((challenge) => {
        this.challenge.set(challenge);
        this.loading.set(false);
      });
    this.answer.valueChanges.pipe(takeUntilDestroyed(this.destroyRef)).subscribe((answer) => {
      const challenge = this.challenge();
      this.solution.emit(challenge && this.answer.valid ? { id: challenge.id, answer } : null);
    });
  }

  refresh() {
    this.refreshRequests.next();
  }
}
