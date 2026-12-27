import { HttpClient, HttpErrorResponse, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import {
  CaptchaChallenge,
  CaptchaSolution,
  CreateSaying,
  Language,
  SayingDetails,
  SayingPage,
} from './models';

@Injectable({ providedIn: 'root' })
export class SayingsApi {
  private readonly http = inject(HttpClient);

  languages() {
    return this.http.get<Language[]>('/api/languages');
  }

  search(query = '', languageId: number | null = null, page = 0, size = 10, sort = 'alphabetical') {
    let params = new HttpParams()
      .set('q', query)
      .set('page', page)
      .set('size', size)
      .set('sort', sort);
    if (languageId !== null) {
      params = params.set('languageId', languageId);
    }
    return this.http.get<SayingPage>('/api/sayings', { params });
  }

  details(id: number) {
    return this.http.get<SayingDetails>(`/api/sayings/${id}`);
  }

  create(saying: CreateSaying) {
    return this.http.post<SayingDetails>('/api/sayings', saying);
  }

  captcha() {
    return this.http.get<CaptchaChallenge>('/api/captcha');
  }

  connect(id: number, relatedId: number, captcha: CaptchaSolution) {
    return this.http.put<void>(`/api/sayings/${id}/relations/${relatedId}`, captcha);
  }
}

export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 429) {
      return 'Too many requests. Please wait a minute before trying again.';
    }
    if (error.status === 0) {
      return 'The service is unavailable. Please try again.';
    }
    const body: unknown = error.error;
    if (
      typeof body === 'object' &&
      body !== null &&
      'detail' in body &&
      typeof body.detail === 'string'
    ) {
      let message = body.detail;
      if ('errors' in body && typeof body.errors === 'object' && body.errors !== null) {
        message +=
          ' ' +
          Object.values(body.errors)
            .filter((value): value is string => typeof value === 'string')
            .join('; ');
      }
      return message;
    }
  }
  return 'The request failed. Please try again.';
}
