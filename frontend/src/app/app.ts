import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CurrencyPipe, DatePipe } from '@angular/common';
import { TransactionService } from './services/transaction.service';
import { AuthService } from './services/auth.service';
import { Transaction } from './transaction.model';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [FormsModule, CurrencyPipe, DatePipe],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private txService = inject(TransactionService);
  authService = inject(AuthService);

  // Auth state
  loginUsername = 'customer';
  loginPassword = 'pass123';
  loginError = signal('');
  authToast = signal<string | null>(null);

  // Customer state
  accountNumber = '123456789012';
  merchantName = 'Zomato';
  amount = 300;
  simulateError = false;
  transactions = signal<Transaction[]>([]);
  loading = signal(false);
  disputingRef = signal<string | null>(null);
  disputeReasons: Record<string, string> = {};

  // Analyst workbench state
  escalatedDisputes = signal<Transaction[]>([]);
  analystNotesMap: Record<string, string> = {};
  resolvingRef = signal<string | null>(null);

  // Shared error state
  errorMessage = signal<string | null>(null);

  ngOnInit(): void {
    if (this.authService.getToken()) {
      this.loadRoleWorkspace();
    }
  }

  isAnalyst(): boolean {
    const role = (this.authService.currentUser()?.role || '').toUpperCase();
    return role === 'ROLE_ANALYST' || role === 'ANALYST';
  }

  selectDemoRole(role: 'analyst' | 'customer'): void {
    this.loginUsername = role;
    this.loginPassword = 'pass123';
    this.loginError.set('');
  }

  onLogin(): void {
    this.loginError.set('');
    this.authService.login(this.loginUsername, this.loginPassword).subscribe({
      next: (res) => {
        const cleanRole = res.role.replace('ROLE_', '');
        this.authToast.set(`Logged in as ${res.username} (${cleanRole})`);
        setTimeout(() => this.authToast.set(null), 3500);
        this.loadRoleWorkspace();
      },
      error: () => this.loginError.set('Invalid username or password'),
    });
  }

  onLogout(): void {
    this.authService.logout();
    this.transactions.set([]);
    this.escalatedDisputes.set([]);
    this.errorMessage.set(null);
    this.authToast.set(null);
  }

  loadRoleWorkspace(): void {
    if (this.isAnalyst()) {
      this.loadEscalatedDisputes();
    } else {
      this.loadTransactions();
    }
  }

  // --- Customer Methods ---
  loadTransactions(): void {
    if (!this.accountNumber.trim()) return;
    this.errorMessage.set(null);
    this.txService.getTransactionsByAccount(this.accountNumber).subscribe({
      next: (data) => this.transactions.set(data),
      error: (err) => {
        if (err.status === 401 || err.status === 403) {
          this.onLogout();
        } else {
          this.errorMessage.set('Could not reach Spring Boot backend on port 8080.');
        }
      },
    });
  }

  createTransaction(): void {
    this.loading.set(true);
    this.errorMessage.set(null);
    this.txService
      .createTransaction(
        {
          accountNumber: this.accountNumber,
          merchantName: this.merchantName,
          amount: Number(this.amount),
        },
        this.simulateError,
      )
      .subscribe({
        next: () => {
          this.loading.set(false);
          this.loadTransactions();
        },
        error: (err) => {
          this.loading.set(false);
          this.errorMessage.set(
            err.status === 403
              ? 'Only customers can create transactions.'
              : err?.error?.error || 'Failed to create transaction.',
          );
        },
      });
  }

  submitDispute(tx: Transaction): void {
    const reason = (this.disputeReasons[tx.transactionRef] || '').trim();
    if (!reason) {
      this.errorMessage.set('Please enter a dispute reason before submitting.');
      return;
    }

    this.disputingRef.set(tx.transactionRef);
    this.errorMessage.set(null);

    this.txService.raiseDispute(tx.transactionRef, reason).subscribe({
      next: () => {
        this.disputingRef.set(null);
        this.loadTransactions();
      },
      error: (err) => {
        this.disputingRef.set(null);
        this.errorMessage.set(
          err.status === 403 && this.isAnalyst()
            ? 'Only customers can raise disputes.'
            : err?.error?.message || err?.error?.error || 'Dispute request failed.',
        );
      },
    });
  }

  // --- Analyst Methods ---
  loadEscalatedDisputes(): void {
    this.errorMessage.set(null);
    this.txService.getEscalatedDisputes().subscribe({
      next: (data) => this.escalatedDisputes.set(data),
      error: (err) => {
        if (err.status === 401 || err.status === 403) {
          this.onLogout();
        } else {
          this.errorMessage.set('Failed to load escalated dispute queue.');
        }
      },
    });
  }

  handleAnalystDecision(tx: Transaction, decision: 'RESOLVED' | 'REJECTED'): void {
    const notes =
      (this.analystNotesMap[tx.transactionRef] || '').trim() ||
      (decision === 'RESOLVED'
        ? 'Verified duplicate charge — manual refund approved.'
        : 'Policy criteria not met — dispute rejected.');

    this.resolvingRef.set(tx.transactionRef);
    this.errorMessage.set(null);

    this.txService.resolveDispute(tx.transactionRef, decision, notes).subscribe({
      next: () => {
        this.resolvingRef.set(null);
        this.loadEscalatedDisputes();
      },
      error: (err) => {
        this.resolvingRef.set(null);
        this.errorMessage.set(err?.error?.error || 'Failed to submit analyst resolution.');
      },
    });
  }
}
