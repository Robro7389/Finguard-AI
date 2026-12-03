export interface Transaction {
  transactionRef: string;
  accountNumber: string;
  merchantName: string;
  amount: number;
  status: 'COMPLETED' | 'UNDER_REVIEW' | 'REFUNDED' | 'RESOLVED' | 'REJECTED';
  disputeReason?: string;
  analystNotes?: string;
  createdAt: string;
}

export interface TransactionRequest {
  accountNumber: string;
  merchantName: string;
  amount: number;
}
