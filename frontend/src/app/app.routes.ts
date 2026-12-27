import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    loadComponent: () => import('./saying-list/saying-list.component').then((m) => m.SayingList),
    title: 'European Sayings',
  },
  {
    path: 'sayings',
    loadComponent: () => import('./saying-list/saying-list.component').then((m) => m.SayingList),
    title: 'Explore | European Sayings',
  },
  {
    path: 'sayings/:id',
    loadComponent: () =>
      import('./saying-detail/saying-detail.component').then((m) => m.SayingDetail),
    title: 'Saying | European Sayings',
  },
  {
    path: 'contribute',
    loadComponent: () => import('./saying-form/saying-form.component').then((m) => m.SayingForm),
    title: 'Contribute | European Sayings',
  },
  { path: '**', redirectTo: '' },
];
