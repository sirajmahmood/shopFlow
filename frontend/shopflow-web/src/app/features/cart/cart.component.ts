import { ChangeDetectionStrategy, Component, OnInit, computed, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatCardModule } from '@angular/material/card';
import { MatTableModule } from '@angular/material/table';

import { CartService } from '../../core/services/cart.service';
import { NotificationService } from '../../core/services/notification.service';
import { LoadingSpinnerComponent } from '../../shared/components/loading-spinner/loading-spinner.component';

@Component({
  selector: 'app-cart',
  standalone: true,
  imports: [
    DecimalPipe,
    RouterLink,
    MatButtonModule,
    MatIconModule,
    MatCardModule,
    MatTableModule,
    LoadingSpinnerComponent,
  ],
  templateUrl: './cart.component.html',
  styleUrl: './cart.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CartComponent implements OnInit {
  private readonly cartService = inject(CartService);
  private readonly notification = inject(NotificationService);

  readonly cart = this.cartService.cart;
  readonly isLoading = signal(false);
  readonly isEmpty = computed(() => (this.cart()?.items.length ?? 0) === 0);

  readonly displayedColumns = ['product', 'unitPrice', 'quantity', 'lineTotal', 'actions'];

  ngOnInit(): void {
    this.isLoading.set(true);
    this.cartService.loadCart().subscribe({
      next: () => this.isLoading.set(false),
      error: () => this.isLoading.set(false),
    });
  }

  updateQuantity(productId: string, quantity: number): void {
    if (quantity < 1) {
      return;
    }
    this.cartService.updateItemQuantity(productId, quantity).subscribe();
  }

  removeItem(productId: string): void {
    this.cartService.removeItem(productId).subscribe({
      next: () => this.notification.info('Item removed from cart.'),
    });
  }
}
