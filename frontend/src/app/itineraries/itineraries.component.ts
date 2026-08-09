import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { forkJoin, of, switchMap } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { City, Client, DiscountCoupon, Hotel, HotelRoom, ItineraryItemType, ItinerarySummary, Tour, Transport } from '../core/models';
import { ItineraryItemDraft } from './itinerary-item-draft';

type BuilderStep = 'DATES' | 'HOTELS' | 'TOURS' | 'TRANSPORT' | 'REVIEW';
type TransportMode = 'ALL' | 'AIRPORT_TO_HOTEL' | 'HOTEL_TO_AIRPORT' | 'INTERCITY' | 'HOURLY';

@Component({
  selector: 'app-itineraries',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Agent booking desk</p>
          <h1>Build client packages</h1>
        </div>
        <button class="secondary-action" type="button" (click)="load()">Refresh</button>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>
      <div class="action-toast" [class.error]="actionToastType() === 'error'" *ngIf="actionToast()">
        <span>{{ actionToastType() === 'error' ? 'Check dates' : 'Added' }}</span>
        <strong>{{ actionToast() }}</strong>
      </div>

      <section class="panel">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Quote records</p>
            <h2>Search itineraries</h2>
            <p class="muted">Search by client name, WhatsApp number, passport number, title, or status.</p>
          </div>
          <span class="status-pill">{{ filteredItineraries().length }} record(s)</span>
        </div>
        <form [formGroup]="itinerarySearchForm" class="toolbar-grid labeled-form">
          <label>Search records<input placeholder="Client WhatsApp, name, passport, package title..." formControlName="query"></label>
        </form>
        <div class="data-table">
          <div class="table-row table-head itinerary-row">
            <span>Client</span><span>Package</span><span>Status</span><span>Total version</span><span>Action</span>
          </div>
          <button class="table-row itinerary-row clickable-row" type="button" *ngFor="let itinerary of pagedItineraries()" (click)="openItinerary(itinerary)">
            <span><strong>{{ itinerary.client.fullName }}</strong><small>WhatsApp {{ itinerary.client.phone }} · {{ itinerary.client.passportNumber || 'No passport' }}</small></span>
            <span><strong>{{ itinerary.title }}</strong><small>{{ itinerary.travelStartDate || 'No start' }} to {{ itinerary.travelEndDate || 'No end' }}</small></span>
            <span><span class="status-pill">{{ itinerary.status }}</span></span>
            <span>{{ itinerary.selectedVersionId ? 'Final selected' : 'Not selected' }}</span>
            <span class="row-actions"><span class="icon-action">Open</span></span>
          </button>
          <p class="empty-state" *ngIf="filteredItineraries().length === 0">No itinerary records found.</p>
        </div>
        <div class="pagination-row">
          <button class="secondary-action" type="button" (click)="previousPage()" [disabled]="itineraryPage() === 1">Previous</button>
          <span>Page {{ itineraryPage() }} of {{ totalItineraryPages() }}</span>
          <button class="secondary-action" type="button" (click)="nextPage()" [disabled]="itineraryPage() >= totalItineraryPages()">Next</button>
        </div>
      </section>

      <section class="panel" *ngIf="isAgent()">
        <div class="section-title-row">
          <div>
            <p class="eyebrow">Step {{ stepNumber() }} of 5</p>
            <h2>{{ stepTitle() }}</h2>
            <p class="muted">Book any one service or combine hotels, tours, and transport across multiple cities.</p>
          </div>
          <div class="stepper">
            <button type="button" [class.active]="currentStep() === 'DATES'" (click)="setStep('DATES')">Dates</button>
            <button type="button" [class.active]="currentStep() === 'HOTELS'" (click)="setStep('HOTELS')">Hotels</button>
            <button type="button" [class.active]="currentStep() === 'TOURS'" (click)="setStep('TOURS')">Tours</button>
            <button type="button" [class.active]="currentStep() === 'TRANSPORT'" (click)="setStep('TRANSPORT')">Transport</button>
            <button type="button" [class.active]="currentStep() === 'REVIEW'" (click)="setStep('REVIEW')">Review</button>
          </div>
        </div>

        <section *ngIf="currentStep() === 'DATES'" class="builder-section workspace-page">
          <form [formGroup]="itineraryForm" class="form-stack labeled-form">
            <label>Package title<input placeholder="Bangkok and Phuket family trip" formControlName="title"></label>
            <div class="field-pair">
              <label>Travel start<input type="date" formControlName="travelStartDate"></label>
              <label>Travel end<input type="date" formControlName="travelEndDate"></label>
            </div>
            <label>Internal notes<input placeholder="Budget, preferences, special requests" formControlName="notes"></label>
            <p class="validation-note" *ngIf="!dateRangeValid()">Enter a valid travel start and end date before searching services.</p>
            <div class="next-row">
              <button class="primary-action" type="button" (click)="setStep('HOTELS')" [disabled]="!dateRangeValid()">Start hotel search</button>
            </div>
          </form>
        </section>

        <div class="pricing-ribbon">
          <div><span>Selected services</span><strong>{{ items().length }}</strong></div>
          <div><span>Discount applied</span><strong>THB {{ discountTotal() }}</strong></div>
          <div><span>Client total</span><strong>THB {{ reviewSellingTotal() }}</strong></div>
        </div>

        <section *ngIf="currentStep() === 'HOTELS'" class="builder-section">
          <form [formGroup]="hotelSearchForm" (ngSubmit)="loadHotelsByFilter()" class="form-stack labeled-form">
            <label>City<select formControlName="cityId">
                <option [ngValue]="0">Any city</option>
                <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
              </select></label>
            <div class="field-pair">
              <label>Check-in<input type="date" formControlName="checkInDate"></label>
              <label>Check-out<input type="date" formControlName="checkOutDate"></label>
            </div>
            <label>Hotel star<select formControlName="starRating">
                <option [ngValue]="0">Any star</option>
                <option *ngFor="let star of stars" [ngValue]="star">{{ star }} star</option>
              </select></label>
            <div class="field-pair">
              <label>Rooms<input type="number" min="1" formControlName="roomCount"></label>
              <label>Passengers<input type="number" min="1" formControlName="passengerCount"></label>
            </div>
            <div class="form-actions">
              <button class="primary-action" type="submit">Search hotels</button>
              <button class="secondary-action" type="button" (click)="prepareAnotherCity()">Add more city</button>
            </div>
          </form>
          <div class="inventory-results">
            <p class="empty-state" *ngIf="!hotels().length">Choose a city and stay dates above, then search to see hotels.</p>
            <article class="inventory-card clickable-result" *ngFor="let hotel of hotels()" [class.selected]="selectedHotel()?.id === hotel.id" (click)="selectHotel(hotel)">
              <header>
                <div>
                  <strong>{{ hotel.name }}</strong>
                  <small>{{ hotel.cityName }} · {{ hotel.starRating }} star · {{ hotel.location || 'Central area' }}</small>
                </div>
                <span>{{ hotelSellingLabel(hotel) }}</span>
              </header>
              <p>{{ hotel.breakfastIncluded ? 'Breakfast included' : 'Breakfast not included' }} · {{ hotel.childPolicy || 'Child policy on request' }}</p>
              <dl class="detail-grid" *ngIf="selectedHotel()?.id === hotel.id">
                <div><dt>Address</dt><dd>{{ hotel.address || 'On request' }}</dd></div>
                <div><dt>Extra bed</dt><dd>{{ hotel.extraBedPolicy || 'On request' }}</dd></div>
                <div><dt>Cancellation</dt><dd>{{ hotel.cancellationPolicy || 'On request' }}</dd></div>
              </dl>
              <label *ngIf="selectedHotel()?.id === hotel.id && hotel.rooms.length" class="room-picker">
                Room type
                <select [value]="hotelSearchForm.controls.roomId.value" (change)="selectHotelRoom($event)">
                  <option *ngFor="let room of hotel.rooms" [value]="room.id">
                    {{ room.roomType }} · {{ room.maxPersons }} pax · {{ roomSellingLabel(room) }}
                  </option>
                </select>
              </label>
              <button type="button" class="secondary-action" (click)="$event.stopPropagation(); addHotel(hotel)" [disabled]="!hotelPriceLabel(hotel)">Add stay</button>
            </article>
          </div>
          <div class="next-row">
            <button class="primary-action" type="button" (click)="setStep('TOURS')">Skip or continue to tours</button>
          </div>
        </section>

        <section *ngIf="currentStep() === 'TOURS'" class="builder-section">
          <form [formGroup]="tourSearchForm" (ngSubmit)="loadToursByFilter()" class="form-stack labeled-form">
            <label>City<select formControlName="cityId">
                <option [ngValue]="0">Any city</option>
                <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
              </select></label>
            <label>Tour date<input type="date" formControlName="serviceDate"></label>
            <div class="field-pair">
              <label>Adults<input type="number" min="0" placeholder="2" formControlName="adults"></label>
              <label>Children<input type="number" min="0" placeholder="0" formControlName="children"></label>
            </div>
            <button class="primary-action" type="submit">Search tours</button>
          </form>
          <div class="inventory-results">
            <p class="empty-state" *ngIf="!tours().length">Choose a city and tour date above, then search to see tours.</p>
            <article class="inventory-card clickable-result" *ngFor="let tour of tours()" [class.selected]="selectedTour()?.id === tour.id" (click)="selectTour(tour)">
              <header>
                <div>
                  <strong>{{ tour.name }}</strong>
                  <small>{{ tour.cityName }}</small>
                </div>
                <span>{{ sellingPrice(tour.adultPrice) }} / adult</span>
              </header>
              <p>{{ tour.description || 'Tour details available on request.' }}</p>
              <small>{{ tour.entryTime || '09:00' }} to {{ tour.exitTime || '17:00' }} · Child {{ sellingPrice(tour.childPrice) }}</small>
              <dl class="detail-grid" *ngIf="selectedTour()?.id === tour.id">
                <div><dt>Entry</dt><dd>{{ sellingPrice(tour.entryTicketPrice || tour.adultPrice) }}</dd></div>
                <div><dt>Shared</dt><dd>{{ sellingPrice(tour.sharedTransferPrice || tour.adultPrice) }}</dd></div>
                <div><dt>Private</dt><dd>{{ sellingPrice(tour.privateCarPrice || tour.adultPrice) }}</dd></div>
                <div><dt>Cancellation</dt><dd>{{ tour.cancellationPolicy || 'On request' }}</dd></div>
              </dl>
              <div [formGroup]="tourSearchForm" class="selected-service-options labeled-form" *ngIf="selectedTour()?.id === tour.id" (click)="$event.stopPropagation()">
                <label>Tour package<select formControlName="priceOption">
                    <option value="ENTRY">Entry ticket only · {{ sellingPrice(tour.entryTicketPrice || tour.adultPrice) }}</option>
                    <option value="SHARED">Ticket with shared pickup/drop · {{ sellingPrice(tour.sharedTransferPrice || tour.adultPrice) }}</option>
                    <option value="PRIVATE">Ticket with private car · {{ sellingPrice(tour.privateCarPrice || tour.adultPrice) }}</option>
                  </select></label>
                <div class="field-pair" *ngIf="needsTourTransfer()">
                  <label>Pickup from<input placeholder="Hotel lobby" formControlName="pickupLocation"></label>
                  <label>Drop to<input placeholder="Hotel lobby" formControlName="dropoffLocation"></label>
                </div>
                <div class="field-pair" *ngIf="needsTourTransfer()">
                  <label>Pickup time<input type="time" formControlName="pickupTime"></label>
                  <label>End time<input type="time" formControlName="serviceEndTime"></label>
                </div>
                <button type="button" class="secondary-action" (click)="addTour(tour)">Add tour</button>
              </div>
            </article>
          </div>
          <div class="next-row">
            <button class="secondary-action" type="button" (click)="setStep('HOTELS')">Back to hotels</button>
            <button class="primary-action" type="button" (click)="setStep('TRANSPORT')">Skip or continue to transport</button>
          </div>
        </section>

        <section *ngIf="currentStep() === 'TRANSPORT'" class="builder-section">
          <form [formGroup]="transportSearchForm" (ngSubmit)="loadTransportsByFilter()" class="form-stack labeled-form">
            <label>City<select formControlName="cityId">
                <option [ngValue]="0">Any city</option>
                <option *ngFor="let city of cities()" [ngValue]="city.id">{{ city.name }}</option>
              </select></label>
            <label>Transport type<select formControlName="mode">
                <option value="ALL">All transport</option>
                <option value="AIRPORT_TO_HOTEL">Airport to hotel</option>
                <option value="HOTEL_TO_AIRPORT">Hotel to airport</option>
                <option value="INTERCITY">City to city</option>
                <option value="HOURLY">Book a car hourly</option>
              </select></label>
            <label>Pickup date<input type="date" formControlName="serviceDate"></label>
            <button class="primary-action" type="submit">Search transport</button>
          </form>
          <div class="inventory-results">
            <p class="empty-state" *ngIf="!transports().length">Choose a city and pickup date above, then search to see transport options.</p>
            <article class="inventory-card clickable-result" *ngFor="let transport of transports()" [class.selected]="selectedTransport()?.id === transport.id" (click)="selectTransport(transport)">
              <header>
                <div>
                  <strong>{{ transport.routeName }}</strong>
                  <small>{{ transport.cityName }} · {{ transport.fromLocation }} to {{ transport.toLocation }}</small>
                </div>
                <span>{{ sellingPrice(transport.price) }}</span>
              </header>
              <p>{{ transport.vehicleType }} · {{ transport.passengerCapacity }} pax · {{ transport.luggageCapacity }} bags · {{ transport.durationOption || 'Transfer' }}</p>
              <dl class="detail-grid" *ngIf="selectedTransport()?.id === transport.id">
                <div><dt>From</dt><dd>{{ transport.fromLocation }}</dd></div>
                <div><dt>To</dt><dd>{{ transport.toLocation }}</dd></div>
                <div><dt>Cancellation</dt><dd>{{ transport.cancellationPolicy || 'On request' }}</dd></div>
              </dl>
              <button type="button" class="secondary-action" (click)="$event.stopPropagation(); addTransport(transport)">Add transport</button>
            </article>
          </div>
          <div class="next-row">
            <button class="secondary-action" type="button" (click)="setStep('TOURS')">Back to tours</button>
            <button class="primary-action" type="button" (click)="setStep('REVIEW')">Review package</button>
          </div>
        </section>

        <section *ngIf="currentStep() === 'REVIEW'" class="builder-section review-section">
          <div class="section-title-row">
            <div>
              <p class="eyebrow">Review</p>
              <h2>Selected booking options</h2>
            </div>
            <strong>THB {{ reviewSellingTotal() }}</strong>
          </div>
          <div class="compact-table selected-items">
            <div *ngFor="let item of items(); let index = index">
              <span>{{ item.itemType }} · {{ item.cityName || 'Custom' }} · {{ item.description }}</span>
              <small>{{ item.quantity }} item(s) · Client total THB {{ itemSellingTotal(item) }}</small>
              <button type="button" class="icon-action danger" (click)="removeItem(index)">Remove</button>
            </div>
          </div>

          <form [formGroup]="itemForm" (ngSubmit)="addItem()" class="form-stack item-entry labeled-form">
            <label>Item type<select formControlName="itemType">
                <option *ngFor="let type of itemTypes" [ngValue]="type">{{ type }}</option>
              </select></label>
            <label>Service date<input type="date" formControlName="serviceDate"></label>
            <label>City<input placeholder="Bangkok" formControlName="cityName"></label>
            <label>Description<input placeholder="Manual description" formControlName="description"></label>
            <div class="field-pair">
              <label>Quantity<input type="number" min="1" placeholder="1" formControlName="quantity"></label>
              <label>Unit price (THB)<input type="number" min="0" step="0.01" placeholder="0.00" formControlName="supplierUnitPrice"></label>
            </div>
            <label>Cancellation policy<input placeholder="Policy note" formControlName="cancellationPolicy"></label>
            <label>Coupon<select formControlName="couponCode">
                <option value="">No coupon</option>
                <option *ngFor="let coupon of coupons()" [value]="coupon.code">{{ coupon.code }}</option>
              </select></label>
            <p class="hint">Coupon codes are created by admin. Select one here for custom items, or apply one to the full package below.</p>
            <button class="secondary-action" type="submit" [disabled]="itemForm.invalid">Add custom</button>
          </form>

          <form [formGroup]="packageCouponForm" class="mini-panel labeled-form">
            <h3>Apply coupon to invoice</h3>
            <label>Coupon code<select formControlName="couponCode">
                <option value="">Choose coupon</option>
                <option *ngFor="let coupon of coupons()" [value]="coupon.code">
                  {{ coupon.code }} · {{ coupon.discountAmount ? 'THB ' + coupon.discountAmount : coupon.discountPercent + '%' }}
                </option>
              </select></label>
            <button class="secondary-action" type="button" (click)="applyPackageCoupon()" [disabled]="!packageCouponForm.controls.couponCode.value">Apply discount</button>
          </form>

          <div class="split-grid">
            <div class="mini-panel">
              <h3>Find client</h3>
              <form [formGroup]="clientSearchForm" (ngSubmit)="searchClients()" class="inline-form labeled-inline">
                <label>Client search<input placeholder="Name, WhatsApp, passport" formControlName="query"></label>
                <button class="secondary-action" type="submit">Search</button>
              </form>
              <label>Existing client
                <select [formControl]="itineraryForm.controls.clientId">
                  <option [ngValue]="0">No existing client selected</option>
                  <option *ngFor="let client of clients()" [ngValue]="client.id">
                    {{ client.fullName }} · WhatsApp {{ client.phone }}
                  </option>
                </select>
              </label>
            </div>

            <div class="mini-panel">
              <h3>New client</h3>
              <form [formGroup]="clientForm" class="form-stack labeled-form">
                <label>Full name<input placeholder="Client name" formControlName="fullName"></label>
                <div class="field-pair">
                  <label>WhatsApp number<input placeholder="+880..." formControlName="phone"></label>
                  <label>Passport number<input placeholder="Passport number" formControlName="passportNumber"></label>
                </div>
                <label>Email<input type="email" placeholder="client@example.com" formControlName="email"></label>
              </form>
            </div>
          </div>

          <div class="next-row">
            <button class="secondary-action" type="button" (click)="setStep('TRANSPORT')">Back to transport</button>
            <button class="primary-action" type="button" (click)="createItinerary()" [disabled]="!canCreateItinerary()">
              Create quote version
            </button>
          </div>
        </section>
      </section>
    </main>
  `
})
export class ItinerariesComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly clients = signal<Client[]>([]);
  readonly itineraries = signal<ItinerarySummary[]>([]);
  readonly cities = signal<City[]>([]);
  readonly hotels = signal<Hotel[]>([]);
  readonly tours = signal<Tour[]>([]);
  readonly transports = signal<Transport[]>([]);
  readonly coupons = signal<DiscountCoupon[]>([]);
  readonly selectedHotel = signal<Hotel | null>(null);
  readonly selectedTour = signal<Tour | null>(null);
  readonly selectedTransport = signal<Transport | null>(null);
  readonly items = signal<ItineraryItemDraft[]>([]);
  readonly message = signal('');
  readonly actionToast = signal('');
  readonly actionToastType = signal<'success' | 'error'>('success');
  readonly currentStep = signal<BuilderStep>('DATES');
  readonly itineraryPage = signal(1);
  private toastTimer: ReturnType<typeof setTimeout> | null = null;
  readonly itemTypes: ItineraryItemType[] = ['HOTEL', 'TOUR', 'TRANSPORT', 'CUSTOM'];
  readonly stars = [3, 4, 5];

  readonly itineraryForm = this.fb.nonNullable.group({
    clientId: [0],
    title: ['', Validators.required],
    travelStartDate: [''],
    travelEndDate: [''],
    quoteCurrency: ['THB', Validators.required],
    exchangeRateToQuote: [1, Validators.min(0.000001)],
    notes: ['']
  });

  readonly clientSearchForm = this.fb.nonNullable.group({
    query: ['']
  });

  readonly itinerarySearchForm = this.fb.nonNullable.group({
    query: ['']
  });

  readonly clientForm = this.fb.nonNullable.group({
    fullName: ['', Validators.required],
    phone: ['', Validators.required],
    passportNumber: [''],
    email: ['', Validators.email]
  });

  readonly itemForm = this.fb.nonNullable.group({
    itemType: ['CUSTOM' as ItineraryItemType, Validators.required],
    serviceDate: [''],
    cityName: [''],
    description: ['', Validators.required],
    quantity: [1, Validators.min(1)],
    supplierCurrency: ['THB', Validators.required],
    supplierUnitPrice: [0, Validators.min(0)],
    roomCount: [1, Validators.min(1)],
    passengerCount: [1, Validators.min(1)],
    pickupLocation: [''],
    dropoffLocation: [''],
    pickupTime: [''],
    serviceEndTime: [''],
    couponCode: [''],
    discountAmount: [0, Validators.min(0)],
    cancellationPolicy: ['']
  });

  readonly hotelSearchForm = this.fb.nonNullable.group({
    cityId: [0, Validators.min(1)],
    starRating: [0],
    checkInDate: [''],
    checkOutDate: [''],
    roomId: [0],
    roomCount: [1, Validators.min(1)],
    passengerCount: [2, Validators.min(1)]
  });

  readonly tourSearchForm = this.fb.nonNullable.group({
    cityId: [0],
    serviceDate: [''],
    adults: [2, Validators.min(0)],
    children: [0, Validators.min(0)],
    priceOption: ['ENTRY'],
    pickupLocation: ['Hotel lobby'],
    dropoffLocation: ['Hotel lobby'],
    pickupTime: ['07:00'],
    serviceEndTime: ['17:00']
  });

  readonly transportSearchForm = this.fb.nonNullable.group({
    cityId: [0],
    mode: ['ALL' as TransportMode],
    serviceDate: ['']
  });

  readonly packageCouponForm = this.fb.nonNullable.group({
    couponCode: ['']
  });

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    forkJoin({
      clients: this.api.clients(this.clientSearchForm.controls.query.value),
      itineraries: this.api.itineraries(),
      cities: this.api.cities(),
      coupons: this.api.coupons(false)
    }).subscribe((data) => {
      this.clients.set(data.clients);
      this.itineraries.set(data.itineraries);
      this.cities.set(data.cities);
      this.coupons.set(data.coupons);
    });
  }

  filteredItineraries(): ItinerarySummary[] {
    const query = this.itinerarySearchForm.controls.query.value.trim().toLowerCase();
    const records = this.itineraries();
    if (!query) {
      return records;
    }
    return records.filter((itinerary) => [
      itinerary.title,
      itinerary.status,
      itinerary.client.fullName,
      itinerary.client.phone || '',
      itinerary.client.passportNumber || '',
      itinerary.client.email || '',
      itinerary.agent.fullName
    ].join(' ').toLowerCase().includes(query));
  }

  pagedItineraries(): ItinerarySummary[] {
    const pageSize = 8;
    const start = (this.itineraryPage() - 1) * pageSize;
    return this.filteredItineraries().slice(start, start + pageSize);
  }

  totalItineraryPages(): number {
    return Math.max(1, Math.ceil(this.filteredItineraries().length / 8));
  }

  previousPage(): void {
    this.itineraryPage.update((page) => Math.max(1, page - 1));
  }

  nextPage(): void {
    this.itineraryPage.update((page) => Math.min(this.totalItineraryPages(), page + 1));
  }

  openItinerary(itinerary: ItinerarySummary): void {
    this.router.navigate(['/itineraries', itinerary.id]);
  }

  setStep(step: BuilderStep): void {
    if (step !== 'DATES' && !this.dateRangeValid()) {
      this.showError('Add a valid travel start and end date first.');
      this.currentStep.set('DATES');
      return;
    }
    this.currentStep.set(step);
  }

  stepNumber(): number {
    return { DATES: 1, HOTELS: 2, TOURS: 3, TRANSPORT: 4, REVIEW: 5 }[this.currentStep()];
  }

  stepTitle(): string {
    return {
      DATES: 'Start with travel dates',
      HOTELS: 'Search hotels by city and stay date',
      TOURS: 'Choose city tours',
      TRANSPORT: 'Choose fixed transfer or hourly car',
      REVIEW: 'Review services and client information'
    }[this.currentStep()];
  }

  searchClients(): void {
    this.api.clients(this.clientSearchForm.controls.query.value).subscribe((clients) => {
      this.clients.set(clients);
      this.message.set(`${clients.length} client result(s) found.`);
    });
  }

  selectHotel(hotel: Hotel): void {
    const nextHotel = this.selectedHotel()?.id === hotel.id ? null : hotel;
    this.selectedHotel.set(nextHotel);
    this.hotelSearchForm.patchValue({ roomId: nextHotel?.rooms[0]?.id || 0 });
    this.message.set(nextHotel ? `Selected ${nextHotel.name}. Choose room type, rooms, and passengers before adding.` : 'Hotel selection cleared.');
  }

  selectTour(tour: Tour): void {
    const nextTour = this.selectedTour()?.id === tour.id ? null : tour;
    this.selectedTour.set(nextTour);
    this.message.set(nextTour ? `Selected ${nextTour.name}.` : 'Tour selection cleared.');
  }

  selectTransport(transport: Transport): void {
    const nextTransport = this.selectedTransport()?.id === transport.id ? null : transport;
    this.selectedTransport.set(nextTransport);
    this.message.set(nextTransport ? `Selected ${nextTransport.routeName}.` : 'Transport selection cleared.');
  }

  selectHotelRoom(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.hotelSearchForm.patchValue({ roomId: Number(select.value || 0) });
    this.message.set('Room type selected.');
  }

  loadHotelsByFilter(): void {
    const value = this.hotelSearchForm.getRawValue();
    if (!this.dateRangeValid()) {
      this.showError('Travel start and end date are required before hotel search.');
      this.currentStep.set('DATES');
      this.hotels.set([]);
      this.selectedHotel.set(null);
      return;
    }
    const dateError = this.hotelStayDateError(value.checkInDate, value.checkOutDate);
    if (dateError) {
      this.showError(dateError);
      this.hotels.set([]);
      this.selectedHotel.set(null);
      return;
    }
    this.api.hotels(value.cityId || undefined, value.starRating || undefined)
      .subscribe((hotels) => {
        this.hotels.set(hotels);
        this.selectedHotel.set(hotels[0] || null);
        this.hotelSearchForm.patchValue({ roomId: hotels[0]?.rooms[0]?.id || 0 });
        this.message.set(`${hotels.length} hotel result(s) found.`);
      });
  }

  prepareAnotherCity(): void {
    this.hotelSearchForm.patchValue({ cityId: 0, starRating: 0, checkInDate: '', checkOutDate: '', roomId: 0 });
    this.hotels.set([]);
    this.selectedHotel.set(null);
    this.message.set('Select another city and date range, then search hotels again.');
  }

  loadToursByFilter(): void {
    const date = this.tourSearchForm.controls.serviceDate.value;
    if (!this.dateWithinTravel(date)) {
      this.showError('Tour date must be between travel start and travel end dates.');
      this.tours.set([]);
      this.selectedTour.set(null);
      return;
    }
    const cityId = this.tourSearchForm.controls.cityId.value || undefined;
    this.api.tours(cityId).subscribe((tours) => {
      this.tours.set(tours);
      this.selectedTour.set(tours[0] || null);
      this.message.set(`${tours.length} tour result(s) found.`);
    });
  }

  loadTransportsByFilter(): void {
    const value = this.transportSearchForm.getRawValue();
    if (!this.dateWithinTravel(value.serviceDate)) {
      this.showError('Transport date must be between travel start and travel end dates.');
      this.transports.set([]);
      this.selectedTransport.set(null);
      return;
    }
    this.api.transports(value.cityId || undefined)
      .subscribe((transports) => {
        const filtered = transports.filter((transport) => this.matchesTransportMode(transport, value.mode));
        this.transports.set(filtered);
        this.selectedTransport.set(filtered[0] || null);
        this.message.set(`${filtered.length} transport result(s) found.`);
      });
  }

  addItem(): void {
    const value = this.itemForm.getRawValue();
    this.items.update((items) => [...items, {
      ...value,
      supplierCurrency: 'THB',
      catalogItemId: null,
      serviceDate: value.serviceDate || null,
      discountAmount: this.discountForCoupon(value.couponCode) || value.discountAmount || 0
    }]);
    this.itemForm.patchValue({ description: '', quantity: 1, supplierUnitPrice: 0, cancellationPolicy: '', couponCode: '', discountAmount: 0 });
    this.showAction('Custom item added to review.');
  }

  removeItem(index: number): void {
    this.items.update((items) => items.filter((_, itemIndex) => itemIndex !== index));
    this.message.set('Item removed from the review.');
  }

  addHotel(hotel: Hotel): void {
    const selectedRoomId = this.hotelSearchForm.controls.roomId.value;
    const room = hotel.rooms.find((candidate) => candidate.id === selectedRoomId) || hotel.rooms[0];
    const price = room?.prices[0];
    if (!room || !price) {
      this.message.set('This hotel has no room price yet. Ask admin to add room pricing.');
      return;
    }
    const value = this.hotelSearchForm.getRawValue();
    const dateError = this.hotelStayDateError(value.checkInDate, value.checkOutDate);
    if (dateError) {
      this.showError(dateError);
      return;
    }
    const nights = this.nightsBetween(value.checkInDate, value.checkOutDate);
    this.items.update((items) => [...items, {
      itemType: 'HOTEL',
      catalogItemId: hotel.id,
      serviceDate: value.checkInDate || null,
      cityName: hotel.cityName,
      description: `${hotel.name} (${hotel.starRating} star) - ${room.roomType} - ${nights} night(s), ${value.checkInDate || 'check-in'} to ${value.checkOutDate || 'check-out'}`,
      quantity: nights * Math.max(1, value.roomCount),
      supplierCurrency: 'THB',
      supplierUnitPrice: Number(price.pricePerNight),
      roomCount: value.roomCount,
      passengerCount: value.passengerCount,
      discountAmount: 0,
      couponCode: null,
      cancellationPolicy: hotel.cancellationPolicy || ''
    }]);
    this.showAction(`${hotel.name} ${room.roomType} added to review.`);
  }

  addTour(tour: Tour): void {
    const value = this.tourSearchForm.getRawValue();
    const serviceDate = value.serviceDate || null;
    if (!this.dateWithinTravel(value.serviceDate)) {
      this.showError('Tour date must be between travel start and travel end dates.');
      return;
    }
    const additions: ItineraryItemDraft[] = [];
    const adultPrice = this.tourSupplierPrice(tour, value.priceOption);
    const childPrice = value.priceOption === 'ENTRY' ? Number(tour.childPrice) : adultPrice;
    const transfer = value.priceOption !== 'ENTRY';
    if (value.adults > 0) {
      additions.push({
        itemType: 'TOUR',
        catalogItemId: tour.id,
        serviceDate,
        cityName: tour.cityName,
        description: `${tour.name} - ${this.tourOptionLabel(value.priceOption)} - adult ticket`,
        quantity: value.adults,
        supplierCurrency: 'THB',
        supplierUnitPrice: adultPrice,
        passengerCount: value.adults + value.children,
        pickupLocation: transfer ? value.pickupLocation : null,
        dropoffLocation: transfer ? value.dropoffLocation : null,
        pickupTime: transfer ? value.pickupTime || null : null,
        serviceEndTime: transfer ? value.serviceEndTime || null : null,
        discountAmount: 0,
        couponCode: null,
        cancellationPolicy: tour.cancellationPolicy || ''
      });
    }
    if (value.children > 0) {
      additions.push({
        itemType: 'TOUR',
        catalogItemId: tour.id,
        serviceDate,
        cityName: tour.cityName,
        description: `${tour.name} - ${this.tourOptionLabel(value.priceOption)} - child ticket`,
        quantity: value.children,
        supplierCurrency: 'THB',
        supplierUnitPrice: childPrice,
        passengerCount: value.adults + value.children,
        pickupLocation: transfer ? value.pickupLocation : null,
        dropoffLocation: transfer ? value.dropoffLocation : null,
        pickupTime: transfer ? value.pickupTime || null : null,
        serviceEndTime: transfer ? value.serviceEndTime || null : null,
        discountAmount: 0,
        couponCode: null,
        cancellationPolicy: tour.cancellationPolicy || ''
      });
    }
    this.items.update((items) => [...items, ...additions]);
    if (additions.length) {
      this.showAction(`${tour.name} added to review.`);
    } else {
      this.message.set('Add at least one adult or child for this tour.');
    }
  }

  addTransport(transport: Transport): void {
    const value = this.transportSearchForm.getRawValue();
    if (!this.dateWithinTravel(value.serviceDate)) {
      this.showError('Transport date must be between travel start and travel end dates.');
      return;
    }
    this.items.update((items) => [...items, {
      itemType: 'TRANSPORT',
      catalogItemId: transport.id,
      serviceDate: value.serviceDate || null,
      cityName: transport.cityName,
      description: `${transport.routeName} - ${transport.vehicleType} (${transport.passengerCapacity} pax, ${transport.durationOption || 'transfer'})`,
      quantity: 1,
      supplierCurrency: 'THB',
      supplierUnitPrice: Number(transport.price),
      passengerCount: transport.passengerCapacity,
      pickupLocation: transport.fromLocation,
      dropoffLocation: transport.toLocation,
      discountAmount: 0,
      couponCode: null,
      cancellationPolicy: transport.cancellationPolicy || ''
    }]);
    this.showAction(`${transport.routeName} added to review.`);
  }

  hotelPriceLabel(hotel: Hotel): string {
    const room = hotel.rooms[0];
    const price = room?.prices[0];
    return room && price ? `${room.roomType} · THB ${price.pricePerNight}/night` : '';
  }

  hotelSellingLabel(hotel: Hotel): string {
    const room = hotel.rooms[0];
    const price = room?.prices[0];
    return room && price ? `${room.roomType} · ${this.sellingPrice(price.pricePerNight)}/night` : 'No active rate';
  }

  roomSellingLabel(room: HotelRoom): string {
    const price = room.prices[0];
    return price ? `${this.sellingPrice(price.pricePerNight)}/night` : 'No rate';
  }

  needsTourTransfer(): boolean {
    return this.tourSearchForm.controls.priceOption.value !== 'ENTRY';
  }

  sellingPrice(value: number): string {
    return `THB ${(Number(value || 0) * (1 + this.marginRate())).toFixed(2)}`;
  }

  marginPercent(): string {
    return Number(this.auth.currentUser()?.agentMarginPercent || 0).toFixed(0);
  }

  supplierTotal(): string {
    return this.items().reduce((total, item) => total + (Number(item.quantity) * Number(item.supplierUnitPrice)), 0).toFixed(2);
  }

  itemSellingTotal(item: ItineraryItemDraft): string {
    return Math.max(0, Number(item.quantity) * Number(item.supplierUnitPrice) * (1 + this.marginRate()) - Number(item.discountAmount || 0)).toFixed(2);
  }

  reviewSellingTotal(): string {
    const total = this.items().reduce((sum, item) => sum + Number(this.itemSellingTotal(item)), 0);
    return total.toFixed(2);
  }

  discountTotal(): string {
    return this.items().reduce((total, item) => total + Number(item.discountAmount || 0), 0).toFixed(2);
  }

  canCreateItinerary(): boolean {
    const hasExistingClient = this.itineraryForm.controls.clientId.value > 0;
    return this.itineraryForm.valid && this.dateRangeValid() && this.items().length > 0 && (hasExistingClient || this.clientForm.valid);
  }

  applyPackageCoupon(): void {
    const code = this.packageCouponForm.controls.couponCode.value;
    const discount = this.discountForCoupon(code, this.items().reduce((sum, item) => sum + Number(this.itemSellingTotal(item)), 0));
    if (!code || discount <= 0 || this.items().length === 0) {
      this.showError('Choose a valid coupon after adding at least one service.');
      return;
    }
    this.items.update((items) => items.map((item, index) => index === 0 ? {
      ...item,
      couponCode: code,
      discountAmount: discount
    } : item));
    this.showAction(`${code} applied to the invoice. Discount THB ${discount.toFixed(2)}.`);
  }

  createItinerary(): void {
    const value = this.itineraryForm.getRawValue();
    const clientRequest = value.clientId > 0 ? of({ id: value.clientId } as Client) : this.api.createClient(this.clientForm.getRawValue());
    clientRequest.pipe(
      switchMap((client) => this.api.createItinerary({
        ...value,
        clientId: client.id,
        quoteCurrency: 'THB',
        exchangeRateToQuote: 1,
        travelStartDate: value.travelStartDate || null,
        travelEndDate: value.travelEndDate || null,
        items: this.items().map((item) => ({ ...item, supplierCurrency: 'THB' }))
      }))
    ).subscribe((detail) => {
      this.items.set([]);
      this.itineraryForm.patchValue({ clientId: detail.client.id, title: '', notes: '' });
      this.clientForm.reset({ fullName: '', phone: '', passportNumber: '', email: '' });
      this.done('Version 1 created. Opening the itinerary now.');
      this.router.navigate(['/itineraries', detail.id]);
    });
  }

  isAgent(): boolean {
    return this.auth.hasAnyRole(['AGENT']);
  }

  private matchesTransportMode(transport: Transport, mode: TransportMode): boolean {
    const haystack = [transport.routeName, transport.fromLocation, transport.toLocation, transport.durationOption || ''].join(' ').toLowerCase();
    if (mode === 'ALL') {
      return true;
    }
    if (mode === 'AIRPORT_TO_HOTEL') {
      return transport.fromLocation.toLowerCase().includes('airport') && transport.toLocation.toLowerCase().includes('hotel');
    }
    if (mode === 'HOTEL_TO_AIRPORT') {
      return transport.fromLocation.toLowerCase().includes('hotel') && transport.toLocation.toLowerCase().includes('airport');
    }
    if (mode === 'INTERCITY') {
      return haystack.includes('intercity') || haystack.includes('pattaya') || haystack.includes('krabi');
    }
    return haystack.includes('hour') || haystack.includes('full day') || haystack.includes('charter');
  }

  private tourSupplierPrice(tour: Tour, option: string): number {
    if (option === 'PRIVATE') {
      return Number(tour.privateCarPrice || tour.adultPrice);
    }
    if (option === 'SHARED') {
      return Number(tour.sharedTransferPrice || tour.adultPrice);
    }
    return Number(tour.entryTicketPrice || tour.adultPrice);
  }

  private tourOptionLabel(option: string): string {
    if (option === 'PRIVATE') {
      return 'ticket with private car';
    }
    if (option === 'SHARED') {
      return 'ticket with shared pickup/drop';
    }
    return 'entry ticket only';
  }

  private discountForCoupon(code: string | null | undefined, baseTotal = 0): number {
    if (!code) {
      return 0;
    }
    const coupon = this.coupons().find((candidate) => candidate.code === code);
    if (!coupon) {
      return 0;
    }
    if (coupon.discountAmount) {
      return Number(coupon.discountAmount || 0);
    }
    return Number((baseTotal * Number(coupon.discountPercent || 0) / 100).toFixed(2));
  }

  dateRangeValid(): boolean {
    const start = this.itineraryForm.controls.travelStartDate.value;
    const end = this.itineraryForm.controls.travelEndDate.value;
    return Boolean(start && end && start <= end);
  }

  private hotelStayDateError(checkInDate: string, checkOutDate: string): string {
    const travelStart = this.itineraryForm.controls.travelStartDate.value;
    const travelEnd = this.itineraryForm.controls.travelEndDate.value;
    if (!checkInDate || !checkOutDate) {
      return 'Choose both hotel check-in and check-out dates.';
    }
    if (checkInDate >= checkOutDate) {
      return 'Hotel check-out date must be after check-in date.';
    }
    if (travelStart && checkInDate < travelStart) {
      return `Hotel check-in date is before the travel start date (${travelStart}).`;
    }
    if (travelEnd && checkOutDate > travelEnd) {
      return `You are choosing a hotel check-out date after the actual travel end date (${travelEnd}).`;
    }
    return '';
  }

  private dateWithinTravel(date: string): boolean {
    const start = this.itineraryForm.controls.travelStartDate.value;
    const end = this.itineraryForm.controls.travelEndDate.value;
    return Boolean(date && start && end && date >= start && date <= end);
  }

  private nightsBetween(checkInDate: string, checkOutDate: string): number {
    if (!checkInDate || !checkOutDate) {
      return 1;
    }
    const start = new Date(checkInDate).getTime();
    const end = new Date(checkOutDate).getTime();
    const days = Math.round((end - start) / 86400000);
    return Math.max(1, days);
  }

  private marginRate(): number {
    return Number(this.auth.currentUser()?.agentMarginPercent || 0) / 100;
  }

  private done(message: string): void {
    this.message.set(message);
    this.load();
  }

  private showAction(message: string): void {
    this.showToast(message, 'success');
  }

  private showError(message: string): void {
    this.showToast(message, 'error');
  }

  private showToast(message: string, type: 'success' | 'error'): void {
    this.message.set(message);
    this.actionToastType.set(type);
    this.actionToast.set(message);
    if (this.toastTimer) {
      clearTimeout(this.toastTimer);
    }
    this.toastTimer = setTimeout(() => this.actionToast.set(''), 2400);
  }
}
