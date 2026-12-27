export interface LanguageReference {
  id: number;
  name: string;
}

export interface Language extends LanguageReference {
  numberOfEntries: number;
}

export interface Saying {
  id: number;
  originalText: string;
  translatedText: string;
  language: LanguageReference;
  meaning: string;
}

export interface SayingDetails {
  saying: Saying;
  relatedSayings: Saying[];
}

export interface SayingPage {
  items: Saying[];
  totalElements: number;
  page: number;
  size: number;
  totalPages: number;
}

export interface CreateSaying {
  originalText: string;
  translatedText: string | null;
  languageId: number;
  meaning: string;
  email: string | null;
  relatedSayingId: number | null;
  captcha: CaptchaSolution;
}

export interface CaptchaChallenge {
  id: string;
  imageBase64: string;
  expiresAt: string;
}

export interface CaptchaSolution {
  id: string;
  answer: string;
}
