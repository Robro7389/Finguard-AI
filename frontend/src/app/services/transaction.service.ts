import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { CreateTransactionPayload, Transaction } from '../transaction.model';

@Injectable({
  providedIn: 'root',
})
export class TransactionService {
  private http = inject(HttpClient);
  private apiUrl = 'http://localhost:8080/api/v1/transactions';

  getTransactionsByAccount(accountNumber: string): Observable<Transaction[]> {
    return this.http.get<Transaction[]>(`${this.apiUrl}/account/${accountNumber}`);
  }

  createTransaction(
    payload: CreateTransactionPayload,
    simulateCoreBankError = false,
  ): Observable<Transaction> {
    const endpoint = simulateCoreBankError ? `${this.apiUrl}/test-error` : this.apiUrl;
    return this.http.post<Transaction>(endpoint, payload);
  }

  raiseDispute(transactionRef: string, reason: string): Observable<Transaction> {
    return this.http.post<Transaction>(`${this.apiUrl}/${transactionRef}/dispute`, { reason });
  }
}
