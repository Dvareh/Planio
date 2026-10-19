import { User } from './user';

export interface AdminStats {
  totalUsers: number;
  totalBoards: number;
  totalTasks: number;
  overdueTasks: number;
}

export interface UserPage {
  content: User[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
