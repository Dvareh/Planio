import { ChangeDetectorRef, Component, OnInit } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { User } from '../../models/user';
import { AdminStats } from '../../models/admin';
import { AdminService } from '../../services/admin';
import { Auth } from '../../services/auth';

@Component({
  imports: [FormsModule],
  selector: 'app-admin',
  styleUrl: './admin.css',
  templateUrl: './admin.html',
})
export class Admin implements OnInit {
  users: User[] = [];
  stats: AdminStats | null = null;

  selectedRoles: Record<number, string> = {};

  search = '';
  role = '';
  page = 0;
  size = 10;

  totalElements = 0;
  totalPages = 0;

  isLoading = false;
  isStatsLoading = false;

  savingId: number | null = null;
  deletingId: number | null = null;

  deleteCandidate: User | null = null;
  deleteEmail = '';

  errorMessage = '';
  statsError = '';
  successMessage = '';

  private appliedSearch = '';

  constructor(
    private adminService: AdminService,
    public auth: Auth,
    private changeDetectorRef: ChangeDetectorRef,
  ) {}

  get isBusy(): boolean {
    return this.isLoading || this.savingId !== null || this.deleteCandidate !== null;
  }

  ngOnInit(): void {
    this.loadUsers();
    this.loadStats();
  }

  loadStats(): void {
    if (this.isStatsLoading) return;

    this.isStatsLoading = true;
    this.statsError = '';

    this.adminService.getStats().subscribe({
      next: stats => {
        this.stats = stats;
        this.isStatsLoading = false;
        this.changeDetectorRef.detectChanges();
      },
      error: () => {
        this.stats = null;
        this.statsError = 'Failed to load application statistics.';
        this.isStatsLoading = false;
        this.changeDetectorRef.detectChanges();
      },
    });
  }

  loadUsers(): void {
    if (this.isBusy) return;

    this.isLoading = true;
    this.errorMessage = '';

    this.adminService.getUsers(this.appliedSearch, this.role, this.page, this.size,).subscribe({
      next: result => {
        this.isLoading = false;

        if (result.totalPages > 0 && this.page >= result.totalPages) {
          this.page = result.totalPages - 1;
          this.loadUsers();
          return;
        }

        this.users = result.content;
        this.totalElements = result.totalElements;
        this.totalPages = result.totalPages;

        this.selectedRoles = {};

        for (const user of this.users) {
          this.selectedRoles[user.id] = user.role;
        }

        this.changeDetectorRef.detectChanges();
      },
      error: () => {
        this.users = [];
        this.totalElements = 0;
        this.totalPages = 0;
        this.errorMessage = 'Failed to load users. Please try again.';
        this.isLoading = false;
        this.changeDetectorRef.detectChanges();
      },
    });
  }

  applyFilters(): void {
    if (this.isBusy) return;

    this.appliedSearch = this.search.trim();
    this.page = 0;
    this.successMessage = '';

    this.loadUsers();
  }

  resetFilters(): void {
    if (this.isBusy) return;

    this.search = '';
    this.role = '';

    this.applyFilters();
  }

  changePage(offset: number): void {
    const nextPage = this.page + offset;

    if (this.isBusy || nextPage < 0 || nextPage >= this.totalPages) {
      return;
    }

    this.page = nextPage;
    this.loadUsers();
  }

  canSave(user: User): boolean {
    return !this.isBusy
      && user.id !== this.auth.currentUser?.id
      && ['USER', 'ADMIN'].includes(this.selectedRoles[user.id])
      && this.selectedRoles[user.id] !== user.role;
  }

  saveRole(user: User): void {
    if (!this.canSave(user)) return;

    this.savingId = user.id;
    this.successMessage = '';
    this.errorMessage = '';

    this.adminService.updateRole(user.id, this.selectedRoles[user.id],).subscribe({
      next: updated => {
        this.savingId = null;
        this.successMessage = `Role updated for ${updated.username}.`;

        this.loadUsers();
      },
      error: error => {
        this.savingId = null;
        this.selectedRoles[user.id] = user.role;
        this.errorMessage = error.error?.message || 'Failed to update the role. Please try again.';

        this.changeDetectorRef.detectChanges();
      },
    });
  }

  canDelete(user: User): boolean {
    return !this.isBusy && user.id !== this.auth.currentUser?.id;
  }

  requestDelete(user: User): void {
    if (!this.canDelete(user)) return;

    this.deleteCandidate = user;
    this.deleteEmail = '';
    this.errorMessage = '';
    this.successMessage = '';
  }

  cancelDelete(): void {
    if (this.deletingId !== null) return;

    this.deleteCandidate = null;
    this.deleteEmail = '';
  }

  deleteUser(): void {
    const user = this.deleteCandidate;

    if (
      !user
      || this.deletingId !== null
      || this.isLoading
      || this.savingId !== null
      || user.id === this.auth.currentUser?.id
      || this.deleteEmail.trim() !== user.email
    ) {
      return;
    }

    this.deletingId = user.id;
    this.errorMessage = '';

    this.adminService.deleteUser(user.id, this.deleteEmail.trim(),).subscribe({
      next: () => {
        this.deletingId = null;
        this.deleteCandidate = null;
        this.deleteEmail = '';
        this.successMessage = `Account deleted for ${user.username}.`;

        this.loadUsers();
        this.loadStats();
      },
      error: error => {
        this.deletingId = null;
        this.errorMessage = error.error?.message || 'Failed to delete the account. Please try again.';

        this.changeDetectorRef.detectChanges();
      },
    });
  }
}
