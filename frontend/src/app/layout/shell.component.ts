import { CommonModule } from '@angular/common';
import { Component, computed, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-shell',
  standalone: true,
  imports: [CommonModule, RouterLink, RouterLinkActive, RouterOutlet],
  template: `
    <div class="app-shell">
      <aside class="sidebar">
        <a routerLink="/dashboard" class="brand">
          <img *ngIf="brandLogo(); else brandInitialsTpl" class="brand-logo" [src]="brandLogo() || ''" [alt]="brandName() + ' logo'">
          <ng-template #brandInitialsTpl>
            <span class="brand-mark">{{ brandInitials() }}</span>
          </ng-template>
          <span class="brand-copy">
            <strong>{{ brandName() }}</strong>
            <small *ngIf="brandTagline()">{{ brandTagline() }}</small>
          </span>
        </a>

        <nav class="nav-list">
          <a routerLink="/dashboard" routerLinkActive="active">
            <svg viewBox="0 0 24 24"><rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/></svg>
            Dashboard
          </a>
          <a routerLink="/catalog" routerLinkActive="active" *ngIf="canManageCatalog()">
            <svg viewBox="0 0 24 24"><path d="M21 8 12 3 3 8l9 5 9-5Z"/><path d="M3 8v8l9 5 9-5V8"/><path d="M12 13v8"/></svg>
            Catalog
          </a>
          <a routerLink="/agents" routerLinkActive="active" *ngIf="canManageCatalog()">
            <svg viewBox="0 0 24 24"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c0-3.6 2.9-6.5 6.5-6.5s6.5 2.9 6.5 6.5"/><circle cx="17.5" cy="8.5" r="2.75"/><path d="M15 13.6c2.9.4 5 2.9 5 6.4"/></svg>
            Agents
          </a>
          <a routerLink="/approvals" routerLinkActive="active" *ngIf="canManageCatalog()">
            <svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="9"/><path d="m8 12.5 2.6 2.6L16 9.5"/></svg>
            Approvals
          </a>
          <a routerLink="/clients" routerLinkActive="active">
            <svg viewBox="0 0 24 24"><circle cx="12" cy="8" r="3.75"/><path d="M4.5 20c0-4.14 3.36-7.5 7.5-7.5s7.5 3.36 7.5 7.5"/></svg>
            Clients
          </a>
          <a routerLink="/itineraries" routerLinkActive="active" *ngIf="isAgent()">
            <svg viewBox="0 0 24 24"><path d="M9 3 3 5.5v15L9 18l6 2.5 6-2.5v-15L15 5.5 9 3Z"/><path d="M9 3v15M15 5.5v15"/></svg>
            Itineraries
          </a>
          <a routerLink="/chat" routerLinkActive="active">
            <svg viewBox="0 0 24 24"><path d="M4 5.5h16v11H8.5L4 20.5v-4H4z"/></svg>
            Chat
          </a>
        </nav>
      </aside>

      <section class="workspace">
        <header class="topbar">
          <div>
            <strong>{{ topbarTitle() }}</strong>
            <span>{{ topbarSubtitle() }}</span>
          </div>
          <button class="secondary-action" type="button" (click)="logout()">Logout</button>
        </header>
        <router-outlet />
      </section>
    </div>
  `
})
export class ShellComponent {
  private readonly auth = inject(AuthService);
  readonly user = this.auth.currentUser;
  readonly canManageCatalog = computed(() => this.auth.hasAnyRole(['SUPER_ADMIN', 'ADMIN']));
  readonly isAgent = computed(() => this.auth.hasAnyRole(['AGENT']));

  brandLogo(): string | null {
    const current = this.user();
    return current?.role === 'AGENT' ? current.companyLogoUrl : null;
  }

  brandName(): string {
    const current = this.user();
    if (current?.role === 'AGENT' && current.businessName?.trim()) {
      return current.businessName.trim();
    }
    return 'Itinerary Builder';
  }

  brandTagline(): string {
    const current = this.user();
    if (current?.role !== 'AGENT') {
      return 'Travel operations';
    }
    return current.businessPhone?.trim() || current.businessAddress?.trim() || 'Agent portal';
  }

  brandInitials(): string {
    return this.brandName()
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((word) => word.charAt(0).toUpperCase())
      .join('') || 'IB';
  }

  topbarTitle(): string {
    const current = this.user();
    if (current?.role === 'AGENT' && current.businessName?.trim()) {
      return current.businessName.trim();
    }
    return current?.fullName || '';
  }

  topbarSubtitle(): string {
    const current = this.user();
    if (!current) {
      return '';
    }
    if (current.role === 'AGENT') {
      const businessDetails = [current.businessPhone, current.businessAddress]
        .map((item) => item?.trim())
        .filter(Boolean)
        .join(' · ');
      return businessDetails || `${current.fullName} · Agent portal`;
    }
    return current.role;
  }

  logout(): void {
    this.auth.logout();
  }
}
