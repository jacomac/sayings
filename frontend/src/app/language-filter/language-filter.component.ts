import { Component, computed, input, model } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatSelectModule } from '@angular/material/select';
import { LanguageFlag } from '../language-flag/language-flag.component';
import { Language } from '../models';

@Component({
  selector: 'sayings-language-filter',
  imports: [LanguageFlag, MatButtonModule, MatFormFieldModule, MatSelectModule],
  templateUrl: './language-filter.component.html',
  styleUrl: './language-filter.component.scss',
})
export class LanguageFilter {
  readonly languages = input.required<Language[]>();
  readonly selected = model.required<number[]>();
  readonly chosen = computed(() => this.languages().filter((l) => this.selected().includes(l.id)));
}
