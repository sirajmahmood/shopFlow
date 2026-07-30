import { ChangeDetectionStrategy, Component, OnInit, inject } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatBadgeModule } from '@angular/material/badge';

import { AuthService } from '../../../core/services/auth.service';
import { CartService } from '../../../core/services/cart.service';

@Component({
  selector: 'app-header',
  standalone: true,
  imports: [
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatBadgeModule,
  ],
  templateUrl: './header.component.html',
  styleUrl: './header.component.scss',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HeaderComponent implements OnInit {
  protected readonly authService = inject(AuthService);
  protected readonly cartService = inject(CartService);

  ngOnInit(): void {
    // Best-effort initial cart load so the header badge reflects the
    // current cart as soon as the shell renders. Errors are already
    // surfaced globally by the error interceptor, so we swallow here.
    this.cartService.loadCart().subscribe({ error: () => undefined });
  }

  logout(): void {
    this.authService.logout();
  }
}
