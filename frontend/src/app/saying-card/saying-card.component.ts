import { Component, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { Saying } from '../models';

@Component({
  selector: 'sayings-card',
  imports: [RouterLink],
  templateUrl: './saying-card.component.html',
  styleUrl: './saying-card.component.scss',
})
export class SayingCard {
  readonly saying = input.required<Saying>();
}
