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
          <a routerLink="/dashboard" routerLinkActive="active">Dashboard</a>
          <a routerLink="/catalog" routerLinkActive="active" *ngIf="canManageCatalog()">Catalog</a>
          <a routerLink="/agents" routerLinkActive="active" *ngIf="canManageCatalog()">Agents</a>
          <a routerLink="/approvals" routerLinkActive="active" *ngIf="canManageCatalog()">Approvals</a>
          <a routerLink="/clients" routerLinkActive="active">Clients</a>
          <a routerLink="/itineraries" routerLinkActive="active" *ngIf="isAgent()">Itineraries</a>
          <a routerLink="/chat" routerLinkActive="active">Chat</a>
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
