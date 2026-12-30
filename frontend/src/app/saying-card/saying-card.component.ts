import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Saying } from '../models';
import { LanguageFlag } from '../language-flag/language-flag.component';
import { MatCardModule } from '@angular/material/card';
import { MatButtonModule } from '@angular/material/button';

@Component({
  selector: 'sayings-card',
  imports: [RouterLink, LanguageFlag, MatCardModule, MatButtonModule],
  templateUrl: './saying-card.component.html',
  styleUrl: './saying-card.component.scss',
})
export class SayingCard {
  readonly saying = input.required<Saying>();
}
