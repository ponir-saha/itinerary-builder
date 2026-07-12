import { CommonModule } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { DemoDataStatus, SalesReport } from '../core/models';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">{{ isAdmin() ? 'Admin operations' : 'Agent sales desk' }}</p>
          <h1>{{ isAdmin() ? 'Bookings, contracts, and reports' : 'Quotes, clients, and sales' }}</h1>
        </div>
      </section>

      <section class="command-center">
        <div>
          <p class="eyebrow">Today</p>
          <h2>{{ isAdmin() ? 'Manage supplier contracts and booking confirmations' : 'Create client options with your margin applied' }}</h2>
          <p class="muted">{{ isAdmin() ? 'Keep hotel, tour, and transport net rates accurate, then monitor confirmed and paid packages.' : 'Search contracted services, build multiple quote versions, and move the winning version to payment.' }}</p>
        </div>
        <div class="command-actions">
          <a class="primary-action" [routerLink]="isAdmin() ? '/clients' : '/itineraries'">{{ isAdmin() ? 'Review bookings' : 'Build package' }}</a>
          <a class="secondary-action" routerLink="/catalog" *ngIf="isAdmin()">Manage contracts</a>
          <a class="secondary-action" routerLink="/clients" *ngIf="!isAdmin()">Find client</a>
        </div>
      </section>

      <section class="metric-grid">
        <a class="metric-card" routerLink="/itineraries">
          <span>Itineraries</span>
          <strong>{{ metrics().itineraries }}</strong>
        </a>
        <a class="metric-card" routerLink="/clients">
          <span>Clients</span>
          <strong>{{ metrics().clients }}</strong>
        </a>
        <a class="metric-card" routerLink="/catalog" *ngIf="isAdmin()" >
          <span>Catalog cities</span>
          <strong>{{ metrics().cities }}</strong>
        </a>
        <a class="metric-card" routerLink="/approvals" *ngIf="isAdmin()">
          <span>Pending approvals</span>
          <strong>{{ metrics().approvals }}</strong>
        </a>
      </section>

      <section class="metric-grid sales-grid" *ngIf="salesReport() as report">
        <div class="metric-card premium-metric">
          <span>{{ isAdmin() ? 'Total selected sales' : 'My selected sales' }}</span>
          <strong>{{ money(report.selectedTotal) }}</strong>
        </div>
        <div class="metric-card premium-metric">
          <span>Confirmed bookings</span>
          <strong>{{ money(report.confirmedTotal) }}</strong>
        </div>
        <div class="metric-card premium-metric">
          <span>Paid bookings</span>
          <strong>{{ money(report.paidTotal) }}</strong>
        </div>
        <div class="metric-card premium-metric">
          <span>Clients quoted</span>
          <strong>{{ report.clientCount }}</strong>
        </div>
      </section>

      <section class="panel data-recovery-panel" *ngIf="isAdmin() && demoData() as data">
        <div>
          <p class="eyebrow">Data connection</p>
          <h2>{{ data.hotels + data.tours + data.transports > 0 ? 'Demo inventory is available' : 'Inventory needs a repair' }}</h2>
          <p class="muted">{{ data.cities }} cities · {{ data.hotels }} hotels · {{ data.tours }} tours · {{ data.transports }} transport options</p>
          <p class="success" *ngIf="dataMessage()">{{ dataMessage() }}</p>
        </div>
        <button class="secondary-action" type="button" (click)="restoreDemoData()" [disabled]="restoringData()">
          {{ restoringData() ? 'Restoring...' : 'Restore demo inventory' }}
        </button>
      </section>

      <section class="split-grid">
        <div class="panel">
          <h2>{{ isAdmin() ? 'Admin workflow' : 'Agent workflow' }}</h2>
          <div class="action-list">
            <a routerLink="/catalog" *ngIf="isAdmin()">Update supplier contract rates</a>
            <a routerLink="/clients" *ngIf="isAdmin()">Review booking status</a>
            <a routerLink="/approvals" *ngIf="isAdmin()">Approve catalog changes</a>
            <a routerLink="/agents" *ngIf="isAdmin()">Manage agent margins</a>
            <a routerLink="/clients" *ngIf="!isAdmin()">Find or add client</a>
            <a routerLink="/itineraries" *ngIf="!isAdmin()">Build quote version</a>
            <a routerLink="/itineraries" *ngIf="!isAdmin()">Compare package versions</a>
          </div>
        </div>
        <div class="panel">
          <h2>Signed in as</h2>
          <dl class="summary-list">
            <div><dt>Name</dt><dd>{{ auth.currentUser()?.fullName }}</dd></div>
            <div><dt>Email</dt><dd>{{ auth.currentUser()?.email }}</dd></div>
            <div><dt>Role</dt><dd>{{ auth.currentUser()?.role }}</dd></div>
          </dl>
        </div>
      </section>

      <section class="panel" *ngIf="!isAdmin()">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Agent portal branding</p>
            <h2>Business profile for vouchers, invoices, and itineraries</h2>
          </div>
          <button class="primary-action" type="button" (click)="saveBusinessProfile()">Save profile</button>
        </div>
        <form [formGroup]="businessProfileForm" class="form-stack labeled-form">
          <label>Business name<input placeholder="Your agency name" formControlName="businessName"></label>
          <label>Business phone<input placeholder="+66..." formControlName="businessPhone"></label>
          <label>Business address<textarea placeholder="Company address shown on documents" formControlName="businessAddress"></textarea></label>
          <label>Company logo
            <input type="file" accept="image/*" (change)="uploadLogo($event)">
          </label>
          <div class="brand-preview" *ngIf="auth.currentUser()?.companyLogoUrl">
            <img [src]="auth.currentUser()?.companyLogoUrl || ''" alt="Company logo">
            <small>Logo will appear on itinerary, voucher, and invoice PDFs.</small>
          </div>
        </form>
      </section>

      <section class="split-grid" *ngIf="salesReport() as report">
        <div class="panel">
          <h2>Sales by status</h2>
          <div class="compact-table">
            <div *ngFor="let status of report.byStatus">
              <span>{{ status.status }}</span>
              <small>{{ status.count }} package(s) · {{ money(status.selectedTotal) }}</small>
            </div>
          </div>
        </div>
        <div class="panel">
          <h2>{{ isAdmin() ? 'Sales by agent' : 'Monthly sales' }}</h2>
          <div class="compact-table" *ngIf="isAdmin(); else monthList">
            <div *ngFor="let agent of report.byAgent">
              <span>{{ agent.agentName }}</span>
              <small>{{ agent.count }} package(s) · {{ money(agent.selectedTotal) }}</small>
            </div>
          </div>
          <ng-template #monthList>
            <div class="compact-table">
              <div *ngFor="let month of report.byMonth">
                <span>{{ month.month }}</span>
                <small>{{ month.count }} package(s) · {{ money(month.selectedTotal) }}</small>
              </div>
            </div>
          </ng-template>
        </div>
      </section>
    </main>
  `
})
export class DashboardComponent implements OnInit {
  readonly metrics = signal({ itineraries: 0, clients: 0, cities: 0, approvals: 0 });
  readonly salesReport = signal<SalesReport | null>(null);
  readonly demoData = signal<DemoDataStatus | null>(null);
  readonly dataMessage = signal('');
  readonly restoringData = signal(false);

  readonly businessProfileForm;

  constructor(readonly auth: AuthService, private readonly api: ApiService, fb: FormBuilder) {
    this.businessProfileForm = fb.nonNullable.group({
      businessName: [''],
      businessAddress: [''],
      businessPhone: [''],
      companyLogoUrl: ['']
    });
  }

  ngOnInit(): void {
    forkJoin({
      itineraries: this.api.itineraries().pipe(catchError(() => of([]))),
      clients: this.api.clients('').pipe(catchError(() => of([]))),
      cities: this.isAdmin() ? this.api.cities().pipe(catchError(() => of([]))) : of([]),
      approvals: this.isAdmin() ? this.api.changeRequests(false).pipe(catchError(() => of([]))) : of([]),
      sales: this.api.salesReport().pipe(catchError(() => of(null))),
      demoData: this.isAdmin() ? this.api.demoDataStatus().pipe(catchError(() => of(null))) : of(null)
    }).subscribe((result) => {
      this.metrics.set({
        itineraries: result.itineraries.length,
        clients: result.clients.length,
        cities: result.cities.length,
        approvals: result.approvals.length
      });
      this.salesReport.set(result.sales);
      this.demoData.set(result.demoData);
      if (result.demoData && (result.demoData.hotels === 0 || result.demoData.tours === 0 || result.demoData.transports === 0)) {
        this.restoreDemoData(true);
      }
      const user = this.auth.currentUser();
      if (user) {
        this.businessProfileForm.patchValue({
          businessName: user.businessName || '',
          businessAddress: user.businessAddress || '',
          businessPhone: user.businessPhone || '',
          companyLogoUrl: user.companyLogoUrl || ''
        });
      }
    });
  }

  restoreDemoData(silent = false): void {
    if (this.restoringData()) {
      return;
    }
    this.restoringData.set(true);
    this.api.restoreDemoData().subscribe({
      next: (status) => {
        this.demoData.set(status);
        this.restoringData.set(false);
        this.dataMessage.set(silent ? 'Missing demo rows were repaired automatically.' : 'Demo inventory restored and ready to use.');
      },
      error: () => {
        this.restoringData.set(false);
        this.dataMessage.set('The data repair could not finish. Check the backend connection and try again.');
      }
    });
  }

  saveBusinessProfile(): void {
    this.api.updateBusinessProfile({
      ...this.businessProfileForm.getRawValue(),
      companyLogoUrl: this.auth.currentUser()?.companyLogoUrl || ''
    }).subscribe((user) => {
      this.auth.replaceCurrentUser(user);
    });
  }

  uploadLogo(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    this.api.uploadBusinessLogo(file).subscribe((user) => {
      this.auth.replaceCurrentUser(user);
      this.businessProfileForm.patchValue({ companyLogoUrl: user.companyLogoUrl || '' });
    });
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN', 'ADMIN']);
  }

  money(value: number): string {
    return `THB ${Number(value || 0).toFixed(2)}`;
  }
}
