import { Component, input } from '@angular/core';

@Component({
  selector: 'sayings-language-flag',
  templateUrl: './language-flag.component.html',
  styleUrl: './language-flag.component.scss',
})
export class LanguageFlag {
  readonly id = input.required<number>();
}
