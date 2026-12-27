import { Component, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { catchError, forkJoin, of, switchMap } from 'rxjs';
import { Language, SayingPage } from '../models';
import { errorMessage, SayingsApi } from '../sayings-api.service';
import { SayingCard } from '../saying-card/saying-card.component';

@Component({
  selector: 'sayings-list',
  imports: [ReactiveFormsModule, RouterLink, SayingCard],
  templateUrl: './saying-list.component.html',
  styleUrl: './saying-list.component.scss',
})
export class SayingList {
  private readonly api = inject(SayingsApi);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  readonly isHome = this.route.snapshot.routeConfig?.path === '';
  readonly languages = signal<Language[]>([]);
  readonly result = signal<SayingPage | null>(null);
  readonly loading = signal(true);
  readonly error = signal('');
  readonly searchForm = new FormGroup({
    query: new FormControl('', { nonNullable: true }),
    languageId: new FormControl<number | null>(null),
  });

  constructor() {
    this.route.queryParamMap
      .pipe(
        switchMap((params) => {
          this.loading.set(true);
          this.error.set('');
          this.result.set(null);
          const rawLanguage = params.get('languageId');
          const rawPage = params.get('page');
          const languageId = rawLanguage === null ? null : Number(rawLanguage);
          const page = rawPage === null ? 0 : Number(rawPage);
          const query = params.get('q') ?? '';
          if (
            (languageId !== null && (!Number.isInteger(languageId) || languageId < 0)) ||
            !Number.isInteger(page) ||
            page < 0 ||
            page > 1000000
          ) {
            this.error.set('Invalid search parameters. Please start a new search.');
            return of(null);
          }
          this.searchForm.setValue({ query, languageId });
          return forkJoin({
            languages: this.api.languages(),
            result: this.api.search(
              query,
              languageId,
              this.isHome ? 0 : page,
              this.isHome ? 5 : 10,
              this.isHome ? 'latest' : 'alphabetical',
            ),
          }).pipe(
            catchError((error: unknown) => {
              this.error.set(errorMessage(error));
              return of(null);
            }),
          );
        }),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((data) => {
        if (data) {
          this.languages.set(data.languages);
          this.result.set(data.result);
        }
        this.loading.set(false);
      });
  }

  search() {
    const { query, languageId } = this.searchForm.getRawValue();
    void this.router.navigate(['/sayings'], {
      queryParams: { q: query.trim() || null, languageId },
    });
  }

  goToPage(page: number) {
    void this.router.navigate(['/sayings'], {
      queryParams: { page },
      queryParamsHandling: 'merge',
    });
  }
}
