import api from './api';

export interface NotificationDto {
  notificationId: number;
  userId: number;
  patientId: number | null;
  patientName: string | null;
  message: string;
  category: string;
  channel: string;
  severity: string;
  status: string;
  createdAt: string;
  readAt: string | null;
}

export async function getUserNotifications(): Promise<NotificationDto[]> {
  try {
    const response = await api.get<NotificationDto[]>('/api/v1/notifications');
    return response.data;
  } catch (err: any) {
    throw new Error(err.response?.data?.message || 'Failed to fetch notifications');
  }
}

export async function getUnreadCount(): Promise<number> {
  try {
    const response = await api.get<number>('/api/v1/notifications/unread-count');
    return response.data;
  } catch (err: any) {
    throw new Error(err.response?.data?.message || 'Failed to fetch unread notification count');
  }
}

export async function markAsRead(id: number): Promise<NotificationDto> {
  try {
    const response = await api.patch<NotificationDto>(`/api/v1/notifications/${id}/read`);
    return response.data;
  } catch (err: any) {
    throw new Error(err.response?.data?.message || `Failed to mark notification ${id} as read`);
  }
}

export async function markAllAsRead(): Promise<void> {
  try {
    await api.patch('/api/v1/notifications/read-all');
  } catch (err: any) {
    throw new Error(err.response?.data?.message || 'Failed to mark all notifications as read');
  }
}
