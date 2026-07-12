import { CommonModule } from '@angular/common';
import { Component, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ChangeRequest } from '../core/models';

@Component({
  selector: 'app-approvals',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Approval queue</p>
          <h1>Catalog change requests</h1>
        </div>
        <label class="check-line">
          <input type="checkbox" [(ngModel)]="showAll" (ngModelChange)="load()"> Show all
        </label>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>
      <div class="action-toast" [class.error]="actionToastType() === 'error'" *ngIf="actionToast()">
        <span>{{ actionToastType() === 'error' ? 'Rejected' : 'Updated' }}</span>
        <strong>{{ actionToast() }}</strong>
      </div>

      <section class="panel">
        <div class="data-table">
          <div class="table-row table-head approval-row">
            <span>Request</span><span>By</span><span>Status</span><span>Payload</span><span>Actions</span>
          </div>
          <div class="table-row tall approval-row" *ngFor="let request of requests()">
            <span>{{ request.action }} {{ request.entityType }} #{{ request.entityId }}</span>
            <span>{{ request.requestedBy.fullName }}</span>
            <span class="status-pill" [ngClass]="statusClass(request.status)">{{ request.status }}</span>
            <pre>{{ prettyPayload(request) }}</pre>
            <span class="row-actions" *ngIf="isSuperAdmin() && request.status === 'PENDING'">
              <button class="icon-action approve-action" type="button" (click)="approve(request)">Approve</button>
              <button class="icon-action danger" type="button" (click)="reject(request)">Reject</button>
            </span>
            <span class="muted" *ngIf="!isSuperAdmin() || request.status !== 'PENDING'">No action</span>
          </div>
        </div>
      </section>
    </main>
  `
})
export class ApprovalsComponent implements OnInit {
  readonly requests = signal<ChangeRequest[]>([]);
  readonly message = signal('');
  readonly actionToast = signal('');
  readonly actionToastType = signal<'success' | 'error'>('success');
  showAll = false;
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  constructor(private readonly api: ApiService, private readonly auth: AuthService) {}

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.api.changeRequests(this.showAll).subscribe((requests) => this.requests.set(requests));
  }

  approve(request: ChangeRequest): void {
    this.api.approveChangeRequest(request.id, 'Approved in admin console').subscribe(() => this.done('Request approved.'));
  }

  reject(request: ChangeRequest): void {
    this.api.rejectChangeRequest(request.id, 'Rejected in admin console').subscribe(() => this.done('Request rejected.', 'error'));
  }

  prettyPayload(request: ChangeRequest): string {
    if (!request.proposedPayload) {
      return '';
    }
    try {
      return JSON.stringify(JSON.parse(request.proposedPayload), null, 2);
    } catch {
      return request.proposedPayload;
    }
  }

  isSuperAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN']);
  }

  statusClass(status: string): string {
    return `status-${status.toLowerCase()}`;
  }

  private done(message: string, type: 'success' | 'error' = 'success'): void {
    this.message.set(message);
    this.actionToastType.set(type);
    this.actionToast.set(message);
    if (this.toastTimer) {
      clearTimeout(this.toastTimer);
    }
    this.toastTimer = setTimeout(() => this.actionToast.set(''), 2600);
    this.load();
  }
}
