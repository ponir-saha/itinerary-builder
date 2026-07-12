import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { Client, ItineraryStatus, ItinerarySummary } from '../core/models';

@Component({
  selector: 'app-clients',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Client desk</p>
          <h1>Client quote records</h1>
        </div>
        <button class="secondary-action" type="button" (click)="search()">Refresh</button>
      </section>

      <section class="split-grid">
        <div class="panel">
          <div class="section-title-row">
            <div>
              <p class="eyebrow">Client directory</p>
              <h2>Search clients</h2>
            </div>
            <span class="status-pill">{{ clients().length }} result(s)</span>
          </div>
          <form [formGroup]="clientSearchForm" (ngSubmit)="search()" class="toolbar-grid labeled-form">
            <label>Client search<input placeholder="Name, WhatsApp, or passport" formControlName="query"></label>
            <button class="primary-action" type="submit">Search clients</button>
          </form>
          <div class="compact-table">
            <div *ngFor="let client of clients()">
              <span>{{ client.fullName }}</span>
              <small>{{ client.phone || 'No phone' }} · {{ client.passportNumber || 'No passport' }}</small>
            </div>
            <p class="empty-state" *ngIf="clients().length === 0">No clients match this search.</p>
          </div>
        </div>

        <div class="panel">
          <div class="section-title-row">
            <div>
              <p class="eyebrow">New client</p>
              <h2>Create client</h2>
            </div>
          </div>
          <form [formGroup]="clientForm" (ngSubmit)="create()" class="form-stack labeled-form">
            <label>Full name<input placeholder="Full name" formControlName="fullName"></label>
            <div class="field-pair">
              <label>WhatsApp number<input placeholder="WhatsApp number" formControlName="phone"></label>
              <label>Passport number<input placeholder="Passport number" formControlName="passportNumber"></label>
            </div>
            <label>Email<input type="email" placeholder="Email" formControlName="email"></label>
            <button class="primary-action" type="submit" [disabled]="clientForm.invalid">Create client</button>
          </form>
        </div>
      </section>

      <section class="panel">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Open packages</p>
            <h2>{{ filteredItineraries().length }} package(s) match your filters</h2>
            <p class="muted">{{ isAdmin() ? 'Review every agent booking, supplier progress, and payment state.' : 'Open a client package to compare versions and continue the itinerary.' }}</p>
          </div>
          <span class="status-pill">{{ filteredItineraries().length }} shown · {{ itineraries().length }} total</span>
        </div>

        <form [formGroup]="packageFilterForm" class="itinerary-filter-grid labeled-form">
          <label>Search packages<input placeholder="Client, WhatsApp, passport, title, or agent" formControlName="query"></label>
          <label>Status<select formControlName="status">
              <option value="ALL">All statuses</option>
              <option *ngFor="let status of itineraryStatuses" [value]="status">{{ status }}</option>
            </select></label>
          <label>Travel from<input type="date" formControlName="travelFrom"></label>
          <label>Travel to<input type="date" formControlName="travelTo"></label>
          <button class="secondary-action filter-clear-action" type="button" (click)="clearPackageFilters()">Clear filters</button>
        </form>

        <div class="data-table itinerary-table">
          <div class="table-row table-head itinerary-table-row">
            <span>Package</span><span>Client</span><span>Travel dates</span><span>Status</span><span>Action</span>
          </div>
          <a class="table-row itinerary-table-row clickable-row" *ngFor="let itinerary of pagedItineraries()" [routerLink]="['/itineraries', itinerary.id]">
            <span><strong>{{ itinerary.title }}</strong><small>{{ itinerary.agent.fullName }} · {{ itinerary.quoteCurrency }}</small></span>
            <span><strong>{{ itinerary.client.fullName }}</strong><small>{{ itinerary.client.phone || 'No WhatsApp' }} · {{ itinerary.client.passportNumber || 'No passport' }}</small></span>
            <span><strong>{{ itinerary.travelStartDate || 'No start date' }}</strong><small>to {{ itinerary.travelEndDate || 'No end date' }}</small></span>
            <span><span class="status-pill" [ngClass]="statusClass(itinerary.status)">{{ itinerary.status }}</span><small>{{ itinerary.selectedVersionId ? 'Final version selected' : 'Quote in progress' }}</small></span>
            <span class="row-actions"><span class="icon-action">Open</span></span>
          </a>
          <p class="empty-state" *ngIf="filteredItineraries().length === 0">No itinerary records match these filters.</p>
        </div>

        <div class="pagination-row itinerary-pagination" *ngIf="filteredItineraries().length > 0">
          <button class="secondary-action" type="button" (click)="previousPage()" [disabled]="page() === 1">Previous</button>
          <span>Page {{ page() }} of {{ totalPages() }}</span>
          <button class="secondary-action" type="button" (click)="nextPage()" [disabled]="page() >= totalPages()">Next</button>
        </div>
      </section>
    </main>
  `
})
export class ClientsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly clients = signal<Client[]>([]);
  readonly itineraries = signal<ItinerarySummary[]>([]);
  readonly page = signal(1);
  readonly pageSize = 5;
  readonly itineraryStatuses: ItineraryStatus[] = ['UNPAID', 'QUOTED', 'CONFIRMED', 'PAID', 'CANCELLED', 'REFUNDED'];

  readonly clientSearchForm = this.fb.nonNullable.group({
    query: ['']
  });

  readonly packageFilterForm = this.fb.nonNullable.group({
    query: [''],
    status: ['ALL'],
    travelFrom: [''],
    travelTo: ['']
  });

  readonly clientForm = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    phone: ['', Validators.required],
    passportNumber: [''],
    email: ['', Validators.email]
  });

  ngOnInit(): void {
    this.packageFilterForm.valueChanges.subscribe(() => this.page.set(1));
    this.search();
  }

  search(): void {
    this.page.set(1);
    this.api.clients(this.clientSearchForm.controls.query.value).subscribe((clients) => this.clients.set(clients));
    this.api.itineraries().subscribe((itineraries) => this.itineraries.set(itineraries));
  }

  create(): void {
    this.api.createClient(this.clientForm.getRawValue()).subscribe(() => {
      this.clientForm.reset({ fullName: '', phone: '', passportNumber: '', email: '' });
      this.search();
    });
  }

  filteredItineraries(): ItinerarySummary[] {
    const filters = this.packageFilterForm.getRawValue();
    const query = filters.query.trim().toLowerCase();
    return this.itineraries().filter((itinerary) => {
      const searchable = [
        itinerary.title,
        itinerary.client.fullName,
        itinerary.client.phone || '',
        itinerary.client.passportNumber || '',
        itinerary.agent.fullName,
        itinerary.agent.email,
        itinerary.status
      ].join(' ').toLowerCase();
      const matchesQuery = !query || searchable.includes(query);
      const matchesStatus = filters.status === 'ALL' || itinerary.status === filters.status;
      const matchesFrom = !filters.travelFrom || !itinerary.travelStartDate || itinerary.travelStartDate >= filters.travelFrom;
      const matchesTo = !filters.travelTo || !itinerary.travelEndDate || itinerary.travelEndDate <= filters.travelTo;
      return matchesQuery && matchesStatus && matchesFrom && matchesTo;
    });
  }

  pagedItineraries(): ItinerarySummary[] {
    const start = (this.page() - 1) * this.pageSize;
    return this.filteredItineraries().slice(start, start + this.pageSize);
  }

  totalPages(): number {
    return Math.max(1, Math.ceil(this.filteredItineraries().length / this.pageSize));
  }

  previousPage(): void {
    this.page.update((page) => Math.max(1, page - 1));
  }

  nextPage(): void {
    this.page.update((page) => Math.min(this.totalPages(), page + 1));
  }

  clearPackageFilters(): void {
    this.packageFilterForm.reset({ query: '', status: 'ALL', travelFrom: '', travelTo: '' });
    this.page.set(1);
  }

  statusClass(status: ItineraryStatus): string {
    return `status-${status.toLowerCase()}`;
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN', 'ADMIN']);
  }
}
