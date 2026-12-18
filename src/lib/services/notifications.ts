import Constants from 'expo-constants';
import * as Notifications from 'expo-notifications';
import { Platform } from 'react-native';
import { requireSupabase } from '../supabase';

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: false,
  }),
});

export async function registerPushDevice(userId: string): Promise<boolean> {
  if (Platform.OS === 'web' || !userId) return false;
  const existing = await Notifications.getPermissionsAsync();
  const permission = existing.granted ? existing : await Notifications.requestPermissionsAsync();
  if (!permission.granted) return false;

  const projectId =
    Constants.easConfig?.projectId ??
    Constants.expoConfig?.extra?.eas?.projectId ??
    process.env.EXPO_PUBLIC_EAS_PROJECT_ID;
  if (!projectId) throw new Error('Missing EAS project ID. Set EXPO_PUBLIC_EAS_PROJECT_ID before registering push notifications.');

  if (Platform.OS === 'android') {
    await Notifications.setNotificationChannelAsync('worknow-updates', {
      name: 'WORKNOW updates',
      importance: Notifications.AndroidImportance.HIGH,
      vibrationPattern: [0, 250, 150, 250],
    });
  }

  const token = (await Notifications.getExpoPushTokenAsync({ projectId })).data;
  const client = requireSupabase();
  const { error } = await client.from('notification_devices').upsert({
    user_id: userId,
    expo_push_token: token,
    platform: Platform.OS,
    updated_at: new Date().toISOString(),
  }, { onConflict: 'expo_push_token' });
  if (error) throw error;
  return true;
}

export async function sendBookingNotification(input: {
  bookingId: string;
  title: string;
  body: string;
  kind: 'message' | 'booking_update' | 'payment_update' | 'dispute_update';
  messageId: string;
}) {
  const client = requireSupabase();
  const { error } = await client.functions.invoke('notify-booking-participant', {
    body: {
      booking_id: input.bookingId,
      title: input.title,
      body: input.body,
      kind: input.kind,
      message_id: input.messageId,
    },
  });
  if (error) throw error;
}
