import 'dart:io';
import 'package:firebase_core/firebase_core.dart';
import 'package:firebase_messaging/firebase_messaging.dart';
import 'package:flutter/foundation.dart';
import 'api_client.dart';

class FcmService {
  static Future<void> initializeAndRegisterToken(ApiClient api) async {
    try {
      await Firebase.initializeApp();
      final messaging = FirebaseMessaging.instance;
      await messaging.requestPermission();
      final token = await messaging.getToken();
      if (token != null && token.isNotEmpty) {
        await api.post('/notifications/device-token', {
          'deviceToken': token,
          'platform': Platform.isIOS ? 'IOS' : 'ANDROID',
        });
      }
      messaging.onTokenRefresh.listen((newToken) async {
        try {
          await api.post('/notifications/device-token', {
            'deviceToken': newToken,
            'platform': Platform.isIOS ? 'IOS' : 'ANDROID',
          });
        } catch (_) {}
      });
    } catch (e) {
      // Runs gracefully when google-services.json / GoogleService-Info.plist is not yet configured
      debugPrint('FCM initialization skipped: $e');
    }
  }
}
