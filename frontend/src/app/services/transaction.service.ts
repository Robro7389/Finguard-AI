import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Transaction, TransactionRequest } from '../transaction.model';

@Injectable({
  providedIn: 'root',
})
export class TransactionService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8080/api/v1/transactions';

  createTransaction(request: TransactionRequest, simulateError = false): Observable<Transaction> {
    const endpoint = simulateError ? `${this.apiUrl}/test-error` : this.apiUrl;
    return this.http.post<Transaction>(endpoint, request);
  }

  getTransactionsByAccount(accountNumber: string): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`${this.apiUrl}/account/${accountNumber}`);
  }

  raiseDispute(transactionRef: string, reason: string): Observable<Transaction> {
    return this.http.post<Transaction>(`${this.apiUrl}/${transactionRef}/dispute`, { reason });
  }

  // --- Analyst Workbench Endpoints ---
  getEscalatedDisputes(): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`${this.apiUrl}/escalated`);
  }

  resolveDispute(
    transactionRef: string,
    decision: 'RESOLVED' | 'REJECTED',
    analystNotes: string,
  ): Observable<Transaction> {
    return this.http.put<Transaction>(`${this.apiUrl}/${transactionRef}/resolve`, {
      decision,
      analystNotes,
    });
  }
}
