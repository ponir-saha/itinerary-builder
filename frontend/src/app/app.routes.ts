import { Routes } from '@angular/router';
import { LoginComponent } from './auth/login.component';
import { authGuard, roleGuard } from './core/auth.guard';
import { ShellComponent } from './layout/shell.component';
import { DashboardComponent } from './dashboard/dashboard.component';
import { CatalogComponent } from './catalog/catalog.component';
import { AgentsComponent } from './dashboard/agents.component';
import { ApprovalsComponent } from './dashboard/approvals.component';
import { ClientsComponent } from './itineraries/clients.component';
import { ItinerariesComponent } from './itineraries/itineraries.component';
import { VersionCompareComponent } from './itineraries/version-compare.component';
import { ChatComponent } from './chat/chat.component';

export const routes: Routes = [
  { path: 'login', component: LoginComponent },
  {
    path: '',
    component: ShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      { path: 'dashboard', component: DashboardComponent },
      {
        path: 'catalog',
        component: CatalogComponent,
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN'] }
      },
      {
        path: 'agents',
        component: AgentsComponent,
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN'] }
      },
      {
        path: 'approvals',
        component: ApprovalsComponent,
        canActivate: [roleGuard],
        data: { roles: ['SUPER_ADMIN', 'ADMIN'] }
      },
      { path: 'clients', component: ClientsComponent },
      { path: 'chat', component: ChatComponent },
      { path: 'itineraries', component: ItinerariesComponent },
      { path: 'itineraries/:id', component: VersionCompareComponent }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
