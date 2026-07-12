import { CommonModule, DatePipe } from '@angular/common';
import { Component, ElementRef, OnDestroy, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { debounceTime, distinctUntilChanged, Subject, Subscription } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ChatConversationSummary, ChatMessage, ChatThread } from '../core/models';
import { environment } from '../../environments/environment';

@Component({
  selector: 'app-chat',
  standalone: true,
  imports: [CommonModule, FormsModule, DatePipe],
  template: `
    <main class="page">
      <section class="page-heading">
        <div>
          <p class="eyebrow">Live chat</p>
          <h1>{{ isAdmin() ? 'Agent conversations' : 'Admin support chat' }}</h1>
          <p class="muted">{{ isAdmin() ? 'Reply to agent questions and booking coordination from one workspace.' : 'Message the admin team about bookings, supplier confirmation, or package changes.' }}</p>
        </div>
        <button class="secondary-action" type="button" (click)="load()">Refresh</button>
      </section>

      <p class="notice" *ngIf="message()">{{ message() }}</p>

      <section class="chat-shell" [class.agent-chat-shell]="!isAdmin()">
        <aside class="chat-sidebar panel" *ngIf="isAdmin()">
          <div class="section-title-row compact-title">
            <div>
              <p class="eyebrow">Threads</p>
              <h2>Conversations</h2>
            </div>
            <span class="status-pill" [class.status-active]="connected()" [class.status-inactive]="!connected()">{{ connected() ? 'Live' : 'Offline' }}</span>
          </div>

          <label class="chat-history-search">
            Search conversation history
            <input
              [(ngModel)]="historyQuery"
              name="historyQuery"
              placeholder="Search messages, subject, agent..."
              (ngModelChange)="onHistoryQueryChange($event)">
          </label>

          <p class="chat-search-caption" *ngIf="historyQuery.trim()">
            {{ conversations().length }} result(s) for "{{ historyQuery.trim() }}"
          </p>

          <div class="chat-thread-list">
            <button
              class="chat-thread-button"
              type="button"
              *ngFor="let conversation of conversations()"
              [class.active]="selectedId() === conversation.id"
              (click)="selectConversation(conversation.id)">
              <span class="status-pill" [ngClass]="statusClass(conversation.status)">{{ statusText(conversation.status) }}</span>
              <strong>{{ conversation.subject }}</strong>
              <small>{{ isAdmin() ? conversation.agent.fullName : (conversation.assignedAdmin?.fullName || 'Admin team') }}</small>
              <small>{{ conversation.lastMessage || 'No messages yet' }}</small>
              <span class="chat-thread-meta">
                <time>{{ conversation.lastMessageAt | date:'short' }}</time>
                <b class="chat-unread-badge" *ngIf="conversation.unreadCount">{{ conversation.unreadCount }}</b>
              </span>
            </button>
            <p class="empty-state" *ngIf="conversations().length === 0">No chat conversations yet.</p>
          </div>
        </aside>

        <section class="chat-panel panel">
          <ng-container *ngIf="thread(); else emptyThread">
            <header class="chat-panel-header">
              <div>
                <p class="eyebrow">Conversation</p>
                <h2>{{ thread()?.conversation?.subject }}</h2>
                <p class="muted">{{ participantLabel(thread()?.conversation) }}</p>
              </div>
              <span class="status-pill" [ngClass]="statusClass(thread()?.conversation?.status || 'OPEN')">{{ statusText(thread()?.conversation?.status || 'OPEN') }}</span>
            </header>

            <div #messageList class="chat-message-list" aria-live="polite">
              <article
                class="chat-message"
                *ngFor="let item of thread()?.messages"
                [class.mine]="isMine(item)"
                [class.unread-message]="isUnread(item)">
                <div class="chat-bubble">
                  <div class="chat-reply-preview" *ngIf="item.replyTo">
                    <strong>{{ item.replyTo.senderName }}</strong>
                    <span>{{ item.replyTo.body || item.replyTo.attachmentFileName || 'Shared attachment' }}</span>
                  </div>
                  <ng-container *ngIf="item.attachmentUrl">
                    <img
                      *ngIf="item.imageAttachment"
                      class="chat-image-attachment"
                      [src]="attachmentUrl(item)"
                      [alt]="item.attachmentFileName || 'Shared image'">
                    <a
                      *ngIf="!item.imageAttachment"
                      class="chat-file-attachment"
                      [href]="attachmentUrl(item)"
                      target="_blank"
                      rel="noopener">
                      <span>File</span>
                      <strong>{{ item.attachmentFileName || 'Shared file' }}</strong>
                      <small>{{ fileSize(item.attachmentSize) }}</small>
                    </a>
                  </ng-container>
                  <p *ngIf="!item.attachmentUrl || item.body">{{ item.body }}</p>
                  <div class="chat-bubble-footer">
                    <time>{{ item.createdAt | date:'shortTime' }}</time>
                    <span class="chat-delivery-status" *ngIf="isMine(item)" [attr.title]="deliveryLabel(item)">
                      {{ deliveryIcon(item) }}
                    </span>
                    <button class="chat-reply-action" type="button" (click)="replyTo(item)">Reply</button>
                  </div>
                </div>
              </article>
            </div>

            <form class="chat-composer" (ngSubmit)="sendMessage()">
              <input
                #attachmentInput
                class="sr-only"
                type="file"
                (change)="uploadAttachment($event)">
              <div class="chat-reply-banner" *ngIf="replyingTo() as quoted">
                <div><small>Replying to {{ quoted.sender.fullName }}</small><strong>{{ quoted.body || quoted.attachmentFileName || 'Shared attachment' }}</strong></div>
                <button type="button" class="chat-reply-close" aria-label="Cancel reply" title="Cancel reply" (click)="clearReply()">×</button>
              </div>
              <div class="chat-composer-row">
                <button
                  class="chat-attach-button"
                  type="button"
                  aria-label="Attach file or image"
                  title="Attach file or image"
                  [disabled]="!selectedId() || uploadingAttachment()"
                  (click)="attachmentInput.click()">
                  <span *ngIf="!uploadingAttachment(); else uploadingIcon" class="chat-button-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" focusable="false">
                      <path d="M21.4 11.6 12 21a6.2 6.2 0 0 1-8.8-8.8l9.9-9.9a4.2 4.2 0 0 1 5.9 5.9l-9.9 9.9a2.2 2.2 0 0 1-3.1-3.1l9.4-9.4" />
                    </svg>
                  </span>
                  <ng-template #uploadingIcon>
                    <span class="chat-upload-spinner" aria-hidden="true"></span>
                  </ng-template>
                </button>
                <button class="chat-emoji-button" type="button" aria-label="Add emoji" title="Add emoji" (click)="toggleEmoji()">☺</button>
                <div class="chat-composer-field">
                  <textarea [(ngModel)]="messageText" name="messageText" placeholder="Write a message..." rows="1" (keydown)="handleMessageKeydown($event)"></textarea>
                </div>
                <button class="chat-send-button" type="submit" aria-label="Send message" title="Send message" [disabled]="!messageText.trim()">
                  <span class="chat-button-icon" aria-hidden="true">
                    <svg viewBox="0 0 24 24" focusable="false">
                      <path d="M22 2 11 13" />
                      <path d="m22 2-7 20-9-4Z" />
                    </svg>
                  </span>
                </button>
              </div>
              <div class="chat-emoji-tray" *ngIf="emojiOpen()">
                <button type="button" *ngFor="let emoji of emojis" (click)="addEmoji(emoji)">{{ emoji }}</button>
              </div>
            </form>
          </ng-container>

          <ng-template #emptyThread>
            <div class="chat-empty">
              <h2>{{ isAdmin() ? 'Select an agent thread' : 'Start a chat with admin' }}</h2>
              <p class="muted">{{ isAdmin() ? 'Choose a conversation from the left to reply in real time.' : 'Open the admin support chat to message the admin team.' }}</p>
              <button *ngIf="!isAdmin()" class="primary-action" type="button" (click)="load()">Open admin chat</button>
            </div>
          </ng-template>
        </section>
      </section>
    </main>
  `
})
export class ChatComponent implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);

  readonly user = this.auth.currentUser;
  readonly conversations = signal<ChatConversationSummary[]>([]);
  readonly thread = signal<ChatThread | null>(null);
  readonly selectedId = signal<number | null>(null);
  readonly connected = signal(false);
  readonly message = signal('');
  readonly uploadingAttachment = signal(false);
  readonly emojiOpen = signal(false);
  readonly replyingTo = signal<ChatMessage | null>(null);
  readonly isAdmin = computed(() => this.auth.hasAnyRole(['SUPER_ADMIN', 'ADMIN']));
  readonly emojis = ['😀', '👍', '❤️', '😂', '🎉', '🙏', '✅', '👏'];

  @ViewChild('messageList') private messageList?: ElementRef<HTMLDivElement>;

  newSubject = '';
  newMessage = '';
  messageText = '';
  historyQuery = '';
  private socket: WebSocket | null = null;
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null;
  private destroyed = false;
  private readonly historySearch$ = new Subject<string>();
  private historySearchSubscription: Subscription | null = null;

  ngOnInit(): void {
    this.historySearchSubscription = this.historySearch$
      .pipe(debounceTime(220), distinctUntilChanged())
      .subscribe((query) => this.searchHistory(query));
    this.load();
    this.connect();
  }

  ngOnDestroy(): void {
    this.destroyed = true;
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer);
    }
    this.socket?.close();
    this.historySearchSubscription?.unsubscribe();
  }

  load(): void {
    this.historyQuery = '';
    if (!this.isAdmin()) {
      this.api.adminChatThread().subscribe({
        next: (thread) => this.applyThread(thread, ''),
        error: () => this.message.set('Chat service is not reachable. Please make sure the backend is running on port 9090.')
      });
      return;
    }
    this.api.chatConversations().subscribe({
      next: (items) => this.conversations.set(items),
      error: () => this.message.set('Chat history could not be loaded. Check the backend connection and refresh.')
    });
  }

  onHistoryQueryChange(query: string): void {
    this.historySearch$.next(query);
  }

  startConversation(): void {
    const payload = {
      subject: this.newSubject.trim() || 'Agent support chat',
      message: this.newMessage.trim()
    };
    if (!payload.message) {
      return;
    }
    this.newMessage = '';
    if (this.socket?.readyState === WebSocket.OPEN) {
      this.socket.send(JSON.stringify({ type: 'start', ...payload }));
      return;
    }
    this.api.createChatConversation(payload).subscribe((thread) => this.applyThread(thread, 'Chat started.'));
  }

  selectConversation(conversationId: number): void {
    this.selectedId.set(conversationId);
    if (this.socket?.readyState === WebSocket.OPEN) {
      this.socket.send(JSON.stringify({ type: 'join', conversationId }));
    }
    this.api.chatThread(conversationId).subscribe({
      next: (thread) => this.applyThread(thread, ''),
      error: () => this.message.set('This conversation could not be opened. Please refresh and try again.')
    });
  }

  sendMessage(): void {
    const conversationId = this.selectedId();
    const text = this.messageText.trim();
    if (!text) {
      return;
    }
    if (!conversationId) {
      this.sendAgentMessageAfterThreadLoads(text);
      return;
    }
    const replyToMessageId = this.replyingTo()?.id || null;
    this.messageText = '';
    this.clearReply();
    if (this.socket?.readyState === WebSocket.OPEN) {
      this.socket.send(JSON.stringify({ type: 'message', conversationId, message: text, replyToMessageId }));
      return;
    }
    this.api.sendChatMessage(conversationId, text, replyToMessageId).subscribe((thread) => this.applyThread(thread, 'Message sent.'));
  }

  uploadAttachment(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    const conversationId = this.selectedId();
    input.value = '';
    if (!file) {
      return;
    }
    if (!conversationId) {
      this.uploadAgentAttachmentAfterThreadLoads(file);
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.message.set('File size must be 10 MB or less.');
      return;
    }
    this.uploadingAttachment.set(true);
    this.api.uploadChatAttachment(conversationId, file).subscribe({
      next: (thread) => {
        this.uploadingAttachment.set(false);
        this.applyThread(thread, 'File shared.');
      },
      error: () => {
        this.uploadingAttachment.set(false);
        this.message.set('Could not share this file. Please try again.');
      }
    });
  }

  attachmentUrl(item: ChatMessage): string {
    if (!item.attachmentUrl) {
      return '';
    }
    const token = this.auth.accessToken || '';
    const base = this.absoluteApiUrl(item.attachmentUrl);
    const separator = base.includes('?') ? '&' : '?';
    return `${base}${separator}token=${encodeURIComponent(token)}`;
  }

  fileSize(bytes: number | null): string {
    if (!bytes) {
      return '';
    }
    if (bytes < 1024) {
      return `${bytes} B`;
    }
    if (bytes < 1024 * 1024) {
      return `${Math.round(bytes / 1024)} KB`;
    }
    return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
  }

  handleMessageKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.sendMessage();
    }
  }

  handleStartKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey) {
      event.preventDefault();
      this.startConversation();
    }
  }

  isMine(item: ChatMessage): boolean {
    return item.sender.id === this.user()?.id;
  }

  isUnread(item: ChatMessage): boolean {
    return !this.isMine(item) && !item.readAt;
  }

  deliveryLabel(item: ChatMessage): string {
    return item.deliveryStatus === 'READ' ? 'Read' : item.deliveryStatus === 'DELIVERED' ? 'Delivered' : 'Sent';
  }

  deliveryIcon(item: ChatMessage): string {
    return item.deliveryStatus === 'READ' ? '✓✓' : item.deliveryStatus === 'DELIVERED' ? '✓✓' : '✓';
  }

  replyTo(item: ChatMessage): void {
    this.replyingTo.set(item);
    this.emojiOpen.set(false);
    setTimeout(() => document.querySelector<HTMLTextAreaElement>('.chat-composer textarea')?.focus());
  }

  clearReply(): void {
    this.replyingTo.set(null);
  }

  addEmoji(emoji: string): void {
    this.messageText = `${this.messageText}${emoji}`;
    this.emojiOpen.set(false);
    setTimeout(() => document.querySelector<HTMLTextAreaElement>('.chat-composer textarea')?.focus());
  }

  toggleEmoji(): void {
    this.emojiOpen.update((open) => !open);
  }

  statusClass(status: string): string {
    return `status-${status.toLowerCase().replace('_', '-')}`;
  }

  statusText(status: string): string {
    return status.replace('_', ' ');
  }

  participantLabel(conversation: ChatConversationSummary | null | undefined): string {
    if (!conversation) {
      return '';
    }
    return this.isAdmin()
      ? `${conversation.agent.fullName} · ${conversation.agent.email}`
      : conversation.assignedAdmin?.fullName || 'Admin team';
  }

  private connect(): void {
    const token = this.auth.accessToken;
    if (!token) {
      return;
    }
    this.socket = new WebSocket(`${this.websocketBaseUrl()}/ws/chat?token=${encodeURIComponent(token)}`);
    this.socket.onopen = () => {
      this.connected.set(true);
      this.socket?.send(JSON.stringify({ type: 'list' }));
      const conversationId = this.selectedId();
      if (conversationId) {
        this.socket?.send(JSON.stringify({ type: 'join', conversationId }));
      }
    };
    this.socket.onclose = () => {
      this.connected.set(false);
      if (!this.destroyed) {
        this.reconnectTimer = setTimeout(() => this.connect(), 2200);
      }
    };
    this.socket.onerror = () => this.connected.set(false);
    this.socket.onmessage = (event) => {
      const payload = JSON.parse(event.data);
      if (payload.type === 'connected' || payload.type === 'conversation-list') {
        if (!this.historyQuery.trim()) {
          this.conversations.set(payload.data || []);
        }
      }
      if (payload.type === 'thread') {
        this.applyThread(payload.data, '');
      }
    };
  }

  private searchHistory(query: string): void {
    if (!this.isAdmin()) {
      return;
    }
    const trimmed = query.trim();
    if (!trimmed) {
      this.api.chatConversations().subscribe((items) => this.conversations.set(items));
      return;
    }
    this.api.searchChatConversations(trimmed).subscribe((items) => this.conversations.set(items));
  }

  private applyThread(thread: ChatThread, message: string): void {
    this.thread.set(thread);
    this.selectedId.set(thread.conversation.id);
    this.upsertConversation(thread.conversation);
    this.focusLatestUnread();
    this.api.markChatRead(thread.conversation.id).subscribe({
      next: (readThread) => {
        this.thread.set(readThread);
        this.upsertConversation(readThread.conversation);
      }
    });
    if (message) {
      this.message.set(message);
    }
  }

  private sendAgentMessageAfterThreadLoads(text: string): void {
    if (this.isAdmin()) {
      return;
    }
    this.messageText = '';
    this.api.adminChatThread().subscribe({
      next: (thread) => {
        this.applyThread(thread, '');
        this.api.sendChatMessage(thread.conversation.id, text).subscribe((updatedThread) => this.applyThread(updatedThread, 'Message sent.'));
      },
      error: () => this.message.set('Chat service is not reachable. Please make sure the backend is running on port 9090.')
    });
  }

  private uploadAgentAttachmentAfterThreadLoads(file: File): void {
    if (this.isAdmin()) {
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.message.set('File size must be 10 MB or less.');
      return;
    }
    this.uploadingAttachment.set(true);
    this.api.adminChatThread().subscribe({
      next: (thread) => {
        this.applyThread(thread, '');
        this.api.uploadChatAttachment(thread.conversation.id, file).subscribe({
          next: (updatedThread) => {
            this.uploadingAttachment.set(false);
            this.applyThread(updatedThread, 'File shared.');
          },
          error: () => {
            this.uploadingAttachment.set(false);
            this.message.set('Could not share this file. Please try again.');
          }
        });
      },
      error: () => {
        this.uploadingAttachment.set(false);
        this.message.set('Chat service is not reachable. Please make sure the backend is running on port 9090.');
      }
    });
  }

  private upsertConversation(conversation: ChatConversationSummary): void {
    this.conversations.update((items) => {
      const without = items.filter((item) => item.id !== conversation.id);
      return [conversation, ...without].sort((a, b) => b.lastMessageAt.localeCompare(a.lastMessageAt));
    });
  }

  private focusLatestUnread(): void {
    setTimeout(() => {
      const list = this.messageList?.nativeElement;
      if (!list) {
        return;
      }
      const firstUnread = list.querySelector<HTMLElement>('.unread-message');
      if (firstUnread) {
        firstUnread.scrollIntoView({ block: 'center', behavior: 'smooth' });
      } else {
        list.scrollTop = list.scrollHeight;
      }
    });
  }

  private websocketBaseUrl(): string {
    const apiUrl = environment.apiUrl;
    if (apiUrl.startsWith('/')) {
      return `${window.location.protocol === 'https:' ? 'wss' : 'ws'}://${window.location.host}`;
    }
    return apiUrl.replace(/^http/, 'ws').replace(/\/api$/, '');
  }

  private absoluteApiUrl(path: string): string {
    if (/^https?:\/\//.test(path)) {
      return path;
    }
    if (environment.apiUrl.startsWith('/')) {
      return path;
    }
    const apiHost = environment.apiUrl.replace(/\/api$/, '');
    return `${apiHost}${path}`;
  }
}
