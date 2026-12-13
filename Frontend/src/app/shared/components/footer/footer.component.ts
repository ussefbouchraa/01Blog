// Purpose: Footer component.
// Displays copyright, project info, or additional links at the bottom of the page.

import { Component } from '@angular/core';

@Component({
  selector: 'app-footer',
  standalone: true,
  template: `
    <footer class="app-footer py-3 mt-auto">
      <div class="container d-flex flex-wrap justify-content-between align-items-center gap-2">
        <span class="app-footer-brand">01Blog</span>
        <span class="app-footer-note">&copy; {{ currentYear }} 01Blog</span>
      </div>
    </footer>
  `,
  styles: []
})
export class FooterComponent {
  currentYear = new Date().getFullYear();
}
