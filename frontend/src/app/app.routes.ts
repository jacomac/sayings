import { Routes } from '@angular/router';
import { SayingList } from './saying-list/saying-list.component';
import { SayingDetail } from './saying-detail/saying-detail.component';
import { SayingForm } from './saying-form/saying-form.component';

export const routes: Routes = [
  { path: '', component: SayingList, title: 'European Sayings' },
  { path: 'sayings', component: SayingList, title: 'Explore | European Sayings' },
  { path: 'sayings/:id', component: SayingDetail, title: 'Saying | European Sayings' },
  { path: 'contribute', component: SayingForm, title: 'Contribute | European Sayings' },
  { path: '**', redirectTo: '' },
];
