import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { User } from '../core/models';

@Component({
  selector: 'app-agents',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Users</p>
          <h1>Agents and admins</h1>
        </div>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>
      <div class="action-toast" *ngIf="actionToast()">
        <span>Updated</span>
        <strong>{{ actionToast() }}</strong>
      </div>

      <section class="split-grid">
        <div class="panel">
          <h2>Create agent</h2>
          <form [formGroup]="agentForm" (ngSubmit)="createAgent()" class="form-stack labeled-form">
            <label>Full name<input placeholder="Full name" formControlName="fullName"></label>
            <label>Email<input type="email" placeholder="Email" formControlName="email"></label>
            <label>Password<input type="password" placeholder="Password" formControlName="password"></label>
            <label>Agent margin<input type="number" min="0" max="100" step="0.01" placeholder="Margin %" formControlName="agentMarginPercent"></label>
            <button class="primary-action" type="submit" [disabled]="agentForm.invalid">Create agent</button>
          </form>
        </div>

        <div class="panel" *ngIf="isSuperAdmin()">
          <h2>Create admin</h2>
          <form [formGroup]="adminForm" (ngSubmit)="createAdmin()" class="form-stack labeled-form">
            <label>Full name<input placeholder="Full name" formControlName="fullName"></label>
            <label>Email<input type="email" placeholder="Email" formControlName="email"></label>
            <label>Password<input type="password" placeholder="Password" formControlName="password"></label>
            <button class="primary-action" type="submit" [disabled]="adminForm.invalid">Create admin</button>
          </form>
        </div>
      </section>

      <section class="panel">
        <h2>Agents</h2>
        <div class="data-table">
          <div class="table-row table-head agent-row">
            <span>Name</span><span>Email</span><span>Margin</span><span>Status</span><span>Actions</span>
          </div>
          <div class="table-row agent-row" *ngFor="let agent of agents()">
            <span>{{ agent.fullName }}</span>
            <span>{{ agent.email }}</span>
            <span>
              <input
                *ngIf="isSuperAdmin(); else readonlyMargin"
                type="number"
                min="0"
                max="100"
                step="0.01"
                [value]="agent.agentMarginPercent || 0"
                (change)="updateMargin(agent, $event)">
              <ng-template #readonlyMargin>{{ agent.agentMarginPercent || 0 }}%</ng-template>
            </span>
            <span class="status-pill" [class.status-active]="agent.active" [class.status-inactive]="!agent.active">{{ agent.active ? 'Active' : 'Inactive' }}</span>
            <span class="row-actions">
              <button class="icon-action" type="button" *ngIf="isSuperAdmin()" (click)="toggleAgent(agent)">
                {{ agent.active ? 'Deactivate' : 'Activate' }}
              </button>
            </span>
          </div>
        </div>
      </section>

      <section class="panel" *ngIf="isSuperAdmin()">
        <h2>Admins</h2>
        <div class="compact-table">
          <div *ngFor="let admin of admins()">
            <span>{{ admin.fullName }}</span>
            <small>{{ admin.email }} · {{ admin.role }}</small>
          </div>
        </div>
      </section>
    </main>
  `
})
export class AgentsComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly agents = signal<User[]>([]);
  readonly admins = signal<User[]>([]);
  readonly message = signal('');
  readonly actionToast = signal('');
  private toastTimer: ReturnType<typeof setTimeout> | null = null;

  readonly agentForm = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
    agentMarginPercent: [10, [Validators.min(0), Validators.max(100)]]
  });

  readonly adminForm = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
    agentMarginPercent: [0]
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    forkJoin({
      agents: this.api.agents(),
      admins: this.isSuperAdmin() ? this.api.admins().pipe(catchError(() => of([]))) : of([])
    }).subscribe((data) => {
      this.agents.set(data.agents);
      this.admins.set(data.admins);
    });
  }

  createAgent(): void {
    this.api.createAgent(this.agentForm.getRawValue()).subscribe(() => {
      this.agentForm.reset({ fullName: '', email: '', password: '', agentMarginPercent: 10 });
      this.done('Agent created.');
    });
  }

  createAdmin(): void {
    this.api.createAdmin(this.adminForm.getRawValue()).subscribe(() => {
      this.adminForm.reset({ fullName: '', email: '', password: '', agentMarginPercent: 0 });
      this.done('Admin created.');
    });
  }

  updateMargin(agent: User, event: Event): void {
    const input = event.target as HTMLInputElement;
    this.api.updateAgentMargin(agent.id, Number(input.value)).subscribe(() => this.done('Margin updated.'));
  }

  toggleAgent(agent: User): void {
    this.api.updateAgentActive(agent.id, !agent.active).subscribe(() => this.done('Agent status updated.'));
  }

  isSuperAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN']);
  }

  private done(message: string): void {
    this.message.set(message);
    this.actionToast.set(message);
    if (this.toastTimer) {
      clearTimeout(this.toastTimer);
    }
    this.toastTimer = setTimeout(() => this.actionToast.set(''), 2600);
    this.load();
  }
}
