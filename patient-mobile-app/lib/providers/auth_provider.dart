import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../services/fcm_service.dart';

class AuthProvider extends ChangeNotifier {
  final ApiClient api = ApiClient();

  Map<String, dynamic>? user;
  List<dynamic> connectedClinics = [];
  bool loading = true;

  bool get isAuthenticated => user != null;

  Future<void> init() async {
    final token = await api.getAccessToken();
    if (token != null) {
      try {
        await refreshProfile();
      } catch (_) {
        await api.clearTokens();
      }
    }
    loading = false;
    notifyListeners();
  }

  Future<void> login(String email, String password) async {
    final data = await api.post('/auth/login', {'email': email, 'password': password});
    await api.saveTokens(data['accessToken'], data['refreshToken']);
    user = data['user'];
    await refreshClinics();
    await FcmService.initializeAndRegisterToken(api);
    notifyListeners();
  }

  Future<void> register({
    required String fullName,
    required String email,
    required String phone,
    required String password,
    String? clinicCode,
  }) async {
    final data = await api.post('/auth/register/patient', {
      'fullName': fullName,
      'email': email,
      'phone': phone,
      'password': password,
      if (clinicCode != null && clinicCode.trim().isNotEmpty) 'clinicCode': clinicCode.trim(),
    });
    await api.saveTokens(data['accessToken'], data['refreshToken']);
    user = data['user'];
    await refreshClinics();
    await FcmService.initializeAndRegisterToken(api);
    notifyListeners();
  }

  Future<void> connectClinic(String clinicCode) async {
    await api.post('/patient/clinics/connect', {'clinicCode': clinicCode.trim()});
    await refreshClinics();
    notifyListeners();
  }

  Future<void> refreshProfile() async {
    user = await api.get('/auth/me');
    await refreshClinics();
    notifyListeners();
  }

  Future<void> refreshClinics() async {
    connectedClinics = (await api.get('/patient/clinics')) as List<dynamic>;
  }

  Future<void> logout() async {
    try {
      await api.post('/auth/logout', {});
    } catch (_) {}
    await api.clearTokens();
    user = null;
    connectedClinics = [];
    notifyListeners();
  }
}
