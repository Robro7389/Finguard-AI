export interface Transaction {
  transactionRef: string;
  accountNumber: string;
  merchantName: string;
  amount: number;
  status: 'COMPLETED' | 'DISPUTED' | 'REFUNDED' | 'UNDER_REVIEW' | 'REJECTED';
  disputeReason: string | null;
  createdAt: string;
}

export interface CreateTransactionPayload {
  accountNumber: string;
  merchantName: string;
  amount: number;
}
