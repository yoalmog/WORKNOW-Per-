declare module 'expo-location' {
  export const Accuracy: { Balanced: number };
  export function requestForegroundPermissionsAsync(): Promise<{ granted: boolean }>;
  export function getCurrentPositionAsync(options?: unknown): Promise<{
    coords: { latitude: number; longitude: number; accuracy: number | null };
  }>;
}
declare module 'expo-notifications' {
  export const AndroidImportance: { HIGH: number };
  export function setNotificationHandler(handler: unknown): void;
  export function getPermissionsAsync(): Promise<{ granted: boolean }>;
  export function requestPermissionsAsync(): Promise<{ granted: boolean }>;
  export function setNotificationChannelAsync(id: string, options: unknown): Promise<unknown>;
  export function getExpoPushTokenAsync(options: { projectId: string }): Promise<{ data: string }>;
}
