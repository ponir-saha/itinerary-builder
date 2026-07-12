import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { EmailLog, ItineraryDetail, ItineraryItem, ItineraryItemType, ItineraryVersion, SupplierItemStatus } from '../core/models';
import { ItineraryItemDraft } from './itinerary-item-draft';

interface SupplierActionModal {
  item: ItineraryItem;
  status: SupplierItemStatus;
}

@Component({
  selector: 'app-version-compare',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, RouterLink],
  template: `
    <main class="page" *ngIf="itinerary() as detail">
      <section class="page-heading">
        <div>
          <p class="eyebrow">{{ isAgent() ? 'Version comparison' : 'Booking detail' }}</p>
          <h1>{{ detail.title }}</h1>
        </div>
        <a class="secondary-action" routerLink="/itineraries">Back</a>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>

      <section class="summary-strip">
        <span>{{ detail.client.fullName }}</span>
        <span>WhatsApp {{ detail.client.phone }}</span>
        <span>{{ detail.agent.fullName }}</span>
        <span class="status-pill" [ngClass]="statusClass(detail.status)">{{ detail.status }}</span>
        <span *ngIf="activeVersion(detail) as currentVersion" class="status-pill" [ngClass]="supplierSummaryClass(currentVersion)">
          {{ supplierSummaryLabel(currentVersion) }}
        </span>
        <span>{{ detail.quoteCurrency }}</span>
      </section>

      <section class="panel admin-controls" *ngIf="isAdmin()">
        <div>
          <p class="eyebrow">Admin booking controls</p>
          <h2>Supplier progress and payment status</h2>
          <p class="muted">Confirm each service with its supplier code. The itinerary becomes confirmed automatically when every service is confirmed.</p>
        </div>
        <div class="supplier-item-actions">
          <button type="button" class="secondary-action" (click)="setPaymentStatus(detail, 'QUOTED')">Keep quoted</button>
          <button type="button" class="secondary-action" (click)="setPaymentStatus(detail, 'PAID')">Payment received</button>
          <button type="button" class="icon-action danger" (click)="setPaymentStatus(detail, 'CANCELLED')">Cancel</button>
          <button type="button" class="icon-action danger" (click)="setPaymentStatus(detail, 'REFUNDED')">Refunded</button>
        </div>
      </section>

      <section class="panel" *ngIf="isAgent() && detail.versions.length > 1">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Compare options</p>
            <h2>Choose two versions</h2>
            <p class="muted">Compare totals, item count, and change notes before selecting the final version for payment.</p>
          </div>
          <strong>Difference THB {{ compareDifference() }}</strong>
        </div>
        <div class="field-pair">
          <label>First version<select [value]="compareA()" (change)="setCompareA($event)">
              <option *ngFor="let version of detail.versions" [value]="version.id">Version {{ version.versionNumber }} · THB {{ version.sellingTotal }}</option>
            </select></label>
          <label>Second version<select [value]="compareB()" (change)="setCompareB($event)">
              <option *ngFor="let version of detail.versions" [value]="version.id">Version {{ version.versionNumber }} · THB {{ version.sellingTotal }}</option>
            </select></label>
        </div>
        <div class="metric-grid compact-metrics">
          <div class="metric-card"><span>First total</span><strong>THB {{ compareVersion(compareA())?.sellingTotal || 0 }}</strong></div>
          <div class="metric-card"><span>Second total</span><strong>THB {{ compareVersion(compareB())?.sellingTotal || 0 }}</strong></div>
          <div class="metric-card"><span>First services</span><strong>{{ compareVersion(compareA())?.items?.length || 0 }}</strong></div>
          <div class="metric-card"><span>Second services</span><strong>{{ compareVersion(compareB())?.items?.length || 0 }}</strong></div>
        </div>
      </section>

      <section class="version-grid">
        <article class="version-panel" *ngFor="let version of detail.versions">
          <header>
            <div>
              <p class="eyebrow">Version {{ version.versionNumber }}</p>
              <h2>THB {{ version.sellingTotal }}</h2>
              <span class="status-pill" *ngIf="detail.selectedVersionId === version.id">Final for payment</span>
            </div>
            <span class="row-actions">
              <button *ngIf="isAgent() && canAddVersion(detail)" type="button" (click)="copyVersionToDraft(version)">Copy to draft</button>
              <button *ngIf="isAgent() && canAddVersion(detail) && detail.selectedVersionId !== version.id" type="button" (click)="selectVersion(detail, version)">Select final</button>
              <button type="button" (click)="downloadDocument(detail.id, version, 'itinerary')">Itinerary</button>
              <button type="button" (click)="downloadDocument(detail.id, version, 'voucher')">Voucher</button>
              <button type="button" (click)="downloadDocument(detail.id, version, 'invoice')">Invoice</button>
            </span>
          </header>
          <dl class="summary-list">
            <div><dt>{{ isAgent() ? 'Client total' : 'Supplier' }}</dt><dd>{{ isAgent() ? version.sellingTotal : version.supplierTotal }}</dd></div>
            <div *ngIf="!isAgent()"><dt>Margin</dt><dd>{{ version.agentMarginPercent }}%</dd></div>
            <div><dt>Currency</dt><dd>THB</dd></div>
            <div *ngIf="isAgent()"><dt>Delta from V1</dt><dd>{{ delta(detail.versions, version) }}</dd></div>
          </dl>
          <p class="muted">{{ version.notes }}</p>
          <div class="compact-table">
            <div class="supplier-item-row" *ngFor="let item of version.items">
              <div class="supplier-item-main">
                <span>{{ item.itemType }} · {{ item.description }}</span>
                <small>{{ item.quantity }} × THB {{ item.supplierUnitPrice }} = THB {{ item.sellingTotal }}</small>
                <span class="status-pill" [ngClass]="supplierItemClass(item)">{{ supplierItemLabel(item) }}</span>
                <small class="supplier-confirmed-code" *ngIf="item.supplierStatus === 'CONFIRMED' && item.finalConfirmationCode">Supplier confirmation: {{ item.finalConfirmationCode }}</small>
                <small class="supplier-problem-note" *ngIf="supplierProblem(item)">{{ item.supplierConfirmationNote || 'Supplier could not confirm this service. Please revise this item.' }}</small>
              </div>
              <div class="supplier-item-actions">
                <button
                  *ngIf="isAgent() && supplierProblem(item) && canAddVersion(detail)"
                  type="button"
                  class="secondary-action"
                  (click)="copyVersionToDraft(version, item)">
                  Revise this item
                </button>
                <ng-container *ngIf="isAdmin()">
                  <button type="button" class="icon-action" (click)="setSupplierRequested(item)">Request</button>
                  <button type="button" class="icon-action" (click)="confirmSupplier(item)">Confirm</button>
                  <button type="button" class="icon-action danger" (click)="rejectSupplier(item)">Reject</button>
                  <button type="button" class="icon-action danger" (click)="markUnavailable(item)">Unavailable</button>
                </ng-container>
              </div>
            </div>
          </div>
        </article>
      </section>

      <section class="split-grid">
        <div class="panel" *ngIf="isAgent() && canAddVersion(detail)">
          <h2>New version</h2>
          <p class="muted">Copy a previous version, then change dates, hotels, tours, transport, or passenger quantity before saving the next version.</p>
          <form [formGroup]="versionForm" class="form-stack labeled-form">
            <label>Revision notes<textarea placeholder="What changed from the previous version" formControlName="notes"></textarea></label>
            <p class="hint">Each version keeps its own contract cost, margin, and client selling total for comparison.</p>
          </form>
          <form [formGroup]="itemForm" (ngSubmit)="addItem()" class="form-stack labeled-form">
            <label>Item type<select formControlName="itemType">
                <option *ngFor="let type of itemTypes" [ngValue]="type">{{ type }}</option>
              </select></label>
            <label>Service date<input type="date" formControlName="serviceDate"></label>
            <label>City<input placeholder="City" formControlName="cityName"></label>
            <label>Description<input placeholder="Description" formControlName="description"></label>
            <div class="field-pair">
              <label>Quantity<input type="number" min="1" placeholder="Qty" formControlName="quantity"></label>
              <label>Unit price (THB)<input type="number" min="0" step="0.01" placeholder="Supplier unit price" formControlName="supplierUnitPrice"></label>
            </div>
            <label>Cancellation policy<input placeholder="Cancellation policy" formControlName="cancellationPolicy"></label>
            <button type="submit" class="secondary-action" [disabled]="itemForm.invalid">Add item</button>
          </form>
          <div class="draft-list">
            <div class="draft-item-card" *ngFor="let item of items(); let index = index">
              <div class="form-stack labeled-form">
                <label>Type
                  <select [value]="item.itemType" (change)="updateDraftItem(index, 'itemType', textValue($event))">
                    <option *ngFor="let type of itemTypes" [value]="type">{{ type }}</option>
                  </select>
                </label>
                <label>Date<input type="date" [value]="item.serviceDate || ''" (input)="updateDraftItem(index, 'serviceDate', nullableTextValue($event))"></label>
                <label>City<input [value]="item.cityName" (input)="updateDraftItem(index, 'cityName', textValue($event))"></label>
                <label>Description<input [value]="item.description" (input)="updateDraftItem(index, 'description', textValue($event))"></label>
                <div class="field-pair">
                  <label>Quantity<input type="number" min="1" [value]="item.quantity" (input)="updateDraftItem(index, 'quantity', numberValue($event))"></label>
                  <label>Unit price (THB)<input type="number" min="0" step="0.01" [value]="item.supplierUnitPrice" (input)="updateDraftItem(index, 'supplierUnitPrice', numberValue($event))"></label>
                </div>
                <label>Policy<input [value]="item.cancellationPolicy" (input)="updateDraftItem(index, 'cancellationPolicy', textValue($event))"></label>
              </div>
              <div class="draft-item-footer">
                <span>{{ item.quantity }} × THB {{ item.supplierUnitPrice }}</span>
                <button type="button" class="icon-action danger" (click)="removeItem(index)">Remove</button>
              </div>
            </div>
          </div>
          <button class="primary-action" type="button" (click)="saveVersion(detail)" [disabled]="versionForm.invalid || items().length === 0">
            Save new version
          </button>
        </div>

        <div class="panel">
          <h2>Email itinerary</h2>
          <form [formGroup]="emailForm" (ngSubmit)="sendEmail(detail)" class="form-stack labeled-form">
            <label>Version to send<select formControlName="versionId">
                <option *ngFor="let version of detail.versions" [ngValue]="version.id">Version {{ version.versionNumber }}</option>
              </select></label>
            <label>Recipients<input placeholder="Recipients, comma separated" formControlName="recipients"></label>
            <label>Subject<input placeholder="Subject" formControlName="subject"></label>
            <label>Message<textarea placeholder="Message" formControlName="message"></textarea></label>
            <button class="primary-action" type="submit" [disabled]="emailForm.invalid">Send email</button>
          </form>

          <h2>Email history</h2>
          <div class="compact-table">
            <div *ngFor="let log of emailLogs()">
              <span>{{ log.recipient }}</span>
              <small>{{ log.status }} · {{ log.sentAt }}</small>
            </div>
          </div>
        </div>
      </section>

      <div class="modal-backdrop" *ngIf="supplierModal() as modal" (click)="closeSupplierModal()">
        <section class="modal-card supplier-modal" role="dialog" aria-modal="true" (click)="$event.stopPropagation()">
          <header class="modal-header">
            <div>
              <p class="eyebrow">Supplier action</p>
              <h2>{{ supplierModalTitle(modal.status) }}</h2>
              <p class="muted">{{ modal.item.description }}</p>
            </div>
            <button type="button" class="modal-close" aria-label="Close supplier action" title="Close" (click)="closeSupplierModal()">×</button>
          </header>
          <form [formGroup]="supplierActionForm" (ngSubmit)="submitSupplierAction()" class="form-stack labeled-form">
            <label *ngIf="modal.status === 'CONFIRMED'">Final confirmation code<input placeholder="CONFIRMED-78429" formControlName="confirmationCode" autofocus></label>
            <label>{{ modal.status === 'CONFIRMED' ? 'Supplier note' : 'Reason or supplier note' }}<textarea [placeholder]="modal.status === 'REQUESTED' ? 'Optional note for the supplier request' : 'Add a short note for the agent'" formControlName="note"></textarea></label>
            <p class="validation-note" *ngIf="supplierActionError()">{{ supplierActionError() }}</p>
            <div class="modal-actions">
              <button type="button" class="secondary-action" (click)="closeSupplierModal()">Cancel</button>
              <button type="submit" class="primary-action">{{ supplierModalActionLabel(modal.status) }}</button>
            </div>
          </form>
        </section>
      </div>
    </main>
  `
})
export class VersionCompareComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly itinerary = signal<ItineraryDetail | null>(null);
  readonly emailLogs = signal<EmailLog[]>([]);
  readonly items = signal<ItineraryItemDraft[]>([]);
  readonly message = signal('');
  readonly supplierModal = signal<SupplierActionModal | null>(null);
  readonly supplierActionError = signal('');
  readonly compareA = signal(0);
  readonly compareB = signal(0);
  readonly itemTypes: ItineraryItemType[] = ['HOTEL', 'TOUR', 'TRANSPORT', 'CUSTOM'];

  readonly versionForm = this.fb.nonNullable.group({
    exchangeRateToQuote: [1, Validators.min(0.000001)],
    notes: ['']
  });

  readonly itemForm = this.fb.nonNullable.group({
    itemType: ['HOTEL' as ItineraryItemType, Validators.required],
    serviceDate: [''],
    cityName: [''],
    description: ['', Validators.required],
    quantity: [1, Validators.min(1)],
    supplierCurrency: ['THB', Validators.required],
    supplierUnitPrice: [0, Validators.min(0)],
    cancellationPolicy: ['']
  });

  readonly emailForm = this.fb.nonNullable.group({
    versionId: [0, Validators.min(1)],
    recipients: ['', Validators.required],
    subject: [''],
    message: ['']
  });

  readonly supplierActionForm = this.fb.nonNullable.group({
    confirmationCode: [''],
    note: ['']
  });

  private itineraryId = 0;

  ngOnInit(): void {
    this.itineraryId = Number(this.route.snapshot.paramMap.get('id'));
    this.load();
  }

  load(): void {
    forkJoin({
      itinerary: this.api.itinerary(this.itineraryId),
      emailLogs: this.api.emailLogs(this.itineraryId)
    }).subscribe((data) => {
      this.itinerary.set(data.itinerary);
      this.emailLogs.set(data.emailLogs);
      if (data.itinerary.versions.length > 0 && this.emailForm.controls.versionId.value === 0) {
        this.emailForm.patchValue({ versionId: data.itinerary.versions[0].id });
      }
      if (data.itinerary.versions.length > 0 && this.compareA() === 0) {
        this.compareA.set(data.itinerary.versions[data.itinerary.versions.length - 1].id);
        this.compareB.set(data.itinerary.versions[0].id);
      }
      const latest = data.itinerary.versions[0];
      if (latest) {
        this.versionForm.patchValue({ exchangeRateToQuote: 1 });
      }
    });
  }

  addItem(): void {
    const value = this.itemForm.getRawValue();
    this.items.update((items) => [...items, { ...value, supplierCurrency: 'THB', catalogItemId: null, serviceDate: value.serviceDate || null, sourceItemId: null }]);
    this.itemForm.patchValue({ description: '', quantity: 1, supplierUnitPrice: 0, cancellationPolicy: '' });
  }

  removeItem(index: number): void {
    this.items.update((items) => items.filter((_, itemIndex) => itemIndex !== index));
  }

  updateDraftItem(index: number, field: keyof ItineraryItemDraft, value: unknown): void {
    this.items.update((items) => items.map((item, itemIndex) => (
      itemIndex === index ? { ...item, [field]: value } as ItineraryItemDraft : item
    )));
  }

  textValue(event: Event): string {
    return (event.target as HTMLInputElement | HTMLSelectElement).value;
  }

  nullableTextValue(event: Event): string | null {
    const value = this.textValue(event);
    return value || null;
  }

  numberValue(event: Event): number {
    return Number((event.target as HTMLInputElement).value || 0);
  }

  saveVersion(detail: ItineraryDetail): void {
    this.api.addItineraryVersion(detail.id, {
      ...this.versionForm.getRawValue(),
      exchangeRateToQuote: 1,
      items: this.items().map((item) => ({ ...item, supplierCurrency: 'THB' }))
    }).subscribe(() => {
      this.items.set([]);
      this.message.set('Version saved.');
      this.load();
    });
  }

  copyVersionToDraft(version: ItineraryVersion, focusItem?: ItineraryItem): void {
    this.versionForm.patchValue({
      exchangeRateToQuote: 1,
      notes: `Revision based on version ${version.versionNumber}`
    });
    this.items.set(version.items.map((item) => ({
      itemType: item.itemType,
      catalogItemId: item.catalogItemId,
      serviceDate: item.serviceDate,
      cityName: item.cityName || '',
      description: item.description,
      quantity: item.quantity,
      supplierCurrency: 'THB',
      supplierUnitPrice: Number(item.supplierUnitPrice),
      roomCount: item.roomCount,
      passengerCount: item.passengerCount,
      pickupLocation: item.pickupLocation,
      dropoffLocation: item.dropoffLocation,
      pickupTime: item.pickupTime,
      serviceEndTime: item.serviceEndTime,
      couponCode: item.couponCode,
      discountAmount: item.discountAmount,
      cancellationPolicy: item.cancellationPolicy || '',
      sourceItemId: item.id
    })));
    this.message.set(focusItem
      ? `${focusItem.itemType} revision started. Keep the other items unchanged and only this service will need a new supplier response.`
      : `Version ${version.versionNumber} copied into the new version draft.`);
  }

  selectVersion(detail: ItineraryDetail, version: ItineraryVersion): void {
    this.api.selectItineraryVersion(detail.id, version.id).subscribe((updated) => {
      this.itinerary.set(updated);
      this.message.set(`Version ${version.versionNumber} selected for payment.`);
    });
  }

  setPaymentStatus(detail: ItineraryDetail, status: 'QUOTED' | 'PAID' | 'CANCELLED' | 'REFUNDED'): void {
    this.api.updatePaymentStatus(detail.id, status).subscribe({
      next: (updated) => {
        this.itinerary.set(updated);
        this.message.set(`Itinerary marked ${status.toLowerCase()}.`);
      },
      error: () => this.message.set('Itinerary status could not be updated.')
    });
  }

  setSupplierRequested(item: ItineraryItem): void {
    this.openSupplierModal(item, 'REQUESTED');
  }

  confirmSupplier(item: ItineraryItem): void {
    this.openSupplierModal(item, 'CONFIRMED');
  }

  rejectSupplier(item: ItineraryItem): void {
    this.openSupplierModal(item, 'REJECTED');
  }

  markUnavailable(item: ItineraryItem): void {
    this.openSupplierModal(item, 'UNAVAILABLE');
  }

  openSupplierModal(item: ItineraryItem, status: SupplierItemStatus): void {
    this.supplierModal.set({ item, status });
    this.supplierActionError.set('');
    this.supplierActionForm.reset({
      confirmationCode: status === 'CONFIRMED' ? item.finalConfirmationCode || '' : '',
      note: item.supplierConfirmationNote || ''
    });
  }

  closeSupplierModal(): void {
    this.supplierModal.set(null);
    this.supplierActionError.set('');
  }

  submitSupplierAction(): void {
    const modal = this.supplierModal();
    if (!modal) {
      return;
    }
    const value = this.supplierActionForm.getRawValue();
    const code = value.confirmationCode.trim();
    const note = value.note.trim();
    if (modal.status === 'CONFIRMED' && !code) {
      this.supplierActionError.set('Enter the final supplier confirmation code before confirming this item.');
      return;
    }
    if ((modal.status === 'REJECTED' || modal.status === 'UNAVAILABLE') && !note) {
      this.supplierActionError.set('Add a short reason so the agent knows what needs to change.');
      return;
    }
    const successMessage = modal.status === 'CONFIRMED'
      ? 'Supplier item confirmed.'
      : modal.status === 'REJECTED'
        ? 'Supplier rejected this item.'
        : modal.status === 'UNAVAILABLE'
          ? 'Supplier marked this item unavailable.'
          : 'Supplier confirmation requested.';
    this.updateSupplierStatus(modal.item, modal.status, code || null, note || null, successMessage);
  }

  supplierModalTitle(status: SupplierItemStatus): string {
    return status === 'CONFIRMED'
      ? 'Confirm supplier service'
      : status === 'REJECTED'
        ? 'Reject supplier service'
        : status === 'UNAVAILABLE'
          ? 'Mark service unavailable'
          : 'Request supplier confirmation';
  }

  supplierModalActionLabel(status: SupplierItemStatus): string {
    return status === 'CONFIRMED' ? 'Confirm item' : status === 'REQUESTED' ? 'Send request' : 'Save status';
  }

  private updateSupplierStatus(
    item: ItineraryItem,
    status: SupplierItemStatus,
    confirmationCode: string | null,
    note: string | null,
    successMessage: string
  ): void {
    this.api.updateItineraryItemSupplierStatus(item.id, {
      status,
      confirmationCode,
      note
    }).subscribe({
      next: (updated) => {
        this.itinerary.set(updated);
        this.closeSupplierModal();
        this.message.set(successMessage);
      },
      error: () => this.message.set('Supplier status could not be updated. Please try again.')
    });
  }

  sendEmail(detail: ItineraryDetail): void {
    const value = this.emailForm.getRawValue();
    const recipients = value.recipients.split(',').map((recipient) => recipient.trim()).filter(Boolean);
    this.api.emailVersion(detail.id, value.versionId, {
      recipients,
      subject: value.subject,
      message: value.message
    }).subscribe(() => {
      this.message.set('Email request completed.');
      this.load();
    });
  }

  downloadDocument(itineraryId: number, version: ItineraryVersion, documentType: 'itinerary' | 'voucher' | 'invoice'): void {
    this.api.downloadDocument(itineraryId, version.id, documentType).subscribe((blob) => {
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = `${documentType}-${itineraryId}-v${version.versionNumber}.pdf`;
      link.click();
      URL.revokeObjectURL(url);
    });
  }

  delta(versions: ItineraryVersion[], version: ItineraryVersion): string {
    const first = versions.find((candidate) => candidate.versionNumber === 1);
    if (!first || first.id === version.id) {
      return '0.00';
    }
    return (version.sellingTotal - first.sellingTotal).toFixed(2);
  }

  setCompareA(event: Event): void {
    this.compareA.set(Number((event.target as HTMLSelectElement).value));
  }

  setCompareB(event: Event): void {
    this.compareB.set(Number((event.target as HTMLSelectElement).value));
  }

  compareVersion(versionId: number): ItineraryVersion | undefined {
    return this.itinerary()?.versions.find((version) => version.id === versionId);
  }

  compareDifference(): string {
    const first = this.compareVersion(this.compareA());
    const second = this.compareVersion(this.compareB());
    if (!first || !second) {
      return '0.00';
    }
    return (Number(second.sellingTotal) - Number(first.sellingTotal)).toFixed(2);
  }

  canAddVersion(detail: ItineraryDetail): boolean {
    return !['PAID', 'CANCELLED', 'REFUNDED'].includes(detail.status);
  }

  activeVersion(detail: ItineraryDetail): ItineraryVersion | undefined {
    return detail.versions.find((version) => version.id === detail.selectedVersionId) || detail.versions[0];
  }

  statusClass(status: string): string {
    return `status-${status.toLowerCase().replace('_', '-')}`;
  }

  supplierItemLabel(item: ItineraryItem): string {
    return item.supplierStatus === 'CONFIRMED'
      ? 'Supplier confirmed'
      : item.supplierStatus === 'REJECTED'
        ? 'Supplier rejected'
        : item.supplierStatus === 'UNAVAILABLE'
          ? 'Supplier unavailable'
          : 'Supplier requested';
  }

  supplierItemClass(item: ItineraryItem): string {
    return `supplier-status-${item.supplierStatus.toLowerCase()}`;
  }

  supplierProblem(item: ItineraryItem): boolean {
    return item.supplierStatus === 'REJECTED' || item.supplierStatus === 'UNAVAILABLE';
  }

  supplierSummaryLabel(version: ItineraryVersion): string {
    return version.problemItemCount > 0
      ? `${version.problemItemCount} supplier action required`
      : version.allItemsConfirmed
        ? 'All services confirmed'
        : `${version.pendingItemCount} awaiting supplier`;
  }

  supplierSummaryClass(version: ItineraryVersion): string {
    return version.problemItemCount > 0
      ? 'supplier-status-rejected'
      : version.allItemsConfirmed
        ? 'supplier-status-confirmed'
        : 'supplier-status-requested';
  }

  isAgent(): boolean {
    return this.auth.hasAnyRole(['AGENT']);
  }

  isAdmin(): boolean {
    return this.auth.hasAnyRole(['SUPER_ADMIN', 'ADMIN']);
  }
}
