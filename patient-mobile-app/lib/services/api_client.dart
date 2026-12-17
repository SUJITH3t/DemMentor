import 'dart:convert';
import 'dart:typed_data';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import '../config/app_config.dart';

class ApiException implements Exception {
  final int statusCode;
  final String message;
  ApiException(this.statusCode, this.message);

  @override
  String toString() => message;
}

class ApiClient {
  static const _accessKey = 'dm_patient_access_token';
  static const _refreshKey = 'dm_patient_refresh_token';

  Future<String?> getAccessToken() async {
    final prefs = await SharedPreferences.getInstance();
    return prefs.getString(_accessKey);
  }

  Future<void> saveTokens(String accessToken, String refreshToken) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_accessKey, accessToken);
    await prefs.setString(_refreshKey, refreshToken);
  }

  Future<void> clearTokens() async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.remove(_accessKey);
    await prefs.remove(_refreshKey);
  }

  Future<dynamic> get(String path) async {
    final res = await _send(() async {
      final headers = await _headers();
      return http.get(Uri.parse('${AppConfig.apiBaseUrl}$path'), headers: headers);
    });
    return _unwrap(res);
  }

  Future<dynamic> post(String path, [Map<String, dynamic>? body]) async {
    final res = await _send(() async {
      final headers = await _headers();
      return http.post(
        Uri.parse('${AppConfig.apiBaseUrl}$path'),
        headers: headers,
        body: body != null ? jsonEncode(body) : null,
      );
    });
    return _unwrap(res);
  }

  Future<dynamic> put(String path, [Map<String, dynamic>? body]) async {
    final res = await _send(() async {
      final headers = await _headers();
      return http.put(
        Uri.parse('${AppConfig.apiBaseUrl}$path'),
        headers: headers,
        body: body != null ? jsonEncode(body) : null,
      );
    });
    return _unwrap(res);
  }

  Future<dynamic> patch(String path, [Map<String, dynamic>? body]) async {
    final res = await _send(() async {
      final headers = await _headers();
      return http.patch(
        Uri.parse('${AppConfig.apiBaseUrl}$path'),
        headers: headers,
        body: body != null ? jsonEncode(body) : null,
      );
    });
    return _unwrap(res);
  }

  Future<Uint8List> getBytes(String path) async {
    final res = await _send(() async {
      final headers = await _headers();
      return http.get(Uri.parse('${AppConfig.apiBaseUrl}$path'), headers: headers);
    });
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return res.bodyBytes;
    }
    throw ApiException(res.statusCode, 'Failed to download file');
  }

  Future<dynamic> uploadMultipart(String path, String filePath, {String? caption}) async {
    final token = await getAccessToken();
    final request = http.MultipartRequest('POST', Uri.parse('${AppConfig.apiBaseUrl}$path'));
    if (token != null) {
      request.headers['Authorization'] = 'Bearer $token';
    }
    if (caption != null) {
      request.fields['caption'] = caption;
    }
    request.files.add(await http.MultipartFile.fromPath('file', filePath));
    final streamed = await request.send();
    final res = await http.Response.fromStream(streamed);
    return _unwrap(res);
  }

  Future<http.Response> _send(Future<http.Response> Function() requestFn) async {
    var res = await requestFn();
    if (res.statusCode == 401) {
      final refreshed = await _tryRefresh();
      if (refreshed) {
        res = await requestFn();
      }
    }
    return res;
  }

  Future<bool> _tryRefresh() async {
    final prefs = await SharedPreferences.getInstance();
    final refresh = prefs.getString(_refreshKey);
    if (refresh == null || refresh.isEmpty) return false;
    final res = await http.post(
      Uri.parse('${AppConfig.apiBaseUrl}/auth/refresh'),
      headers: {'Content-Type': 'application/json'},
      body: jsonEncode({'refreshToken': refresh}),
    );
    if (res.statusCode == 200) {
      final decoded = jsonDecode(res.body);
      final data = decoded['data'];
      await saveTokens(data['accessToken'], data['refreshToken']);
      return true;
    }
    await clearTokens();
    return false;
  }

  Future<Map<String, String>> _headers() async {
    final token = await getAccessToken();
    return {
      'Content-Type': 'application/json',
      if (token != null) 'Authorization': 'Bearer $token',
    };
  }

  dynamic _unwrap(http.Response res) {
    final body = res.body.isNotEmpty ? jsonDecode(res.body) : {};
    if (res.statusCode >= 200 && res.statusCode < 300) {
      return body['data'];
    }
    throw ApiException(res.statusCode, body['message'] ?? 'Request failed (${res.statusCode})');
  }
}
