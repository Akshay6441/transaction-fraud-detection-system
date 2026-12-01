import 'dart:convert';
import 'dart:math';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import 'package:url_launcher/url_launcher.dart';
import 'api_client.dart';

/// Single sign-on. The browser leaves the app, signs in at the identity provider and
/// returns with a one-time ticket in the address.
class SsoService {
  static const _key = 'sso_verifier';

  final String baseUrl;
  final Uri page;
  final http.Client _http;

  SsoService({
    this.baseUrl = ApiClient.defaultBaseUrl,
    Uri? page,
    http.Client? client,
  })  : page = page ?? Uri.base,
        _http = client ?? http.Client();

  /// True when the identity provider sent the user back without access.
  bool get rejected => page.queryParameters.containsKey('sso_error');

  Future<bool> enabled() async {
    try {
      final response = await _http
          .get(Uri.parse('$baseUrl/api/v1/auth/sso'))
          .timeout(const Duration(seconds: 5));
      return response.statusCode == 200 &&
          jsonDecode(response.body)['enabled'] == true;
    } catch (_) {
      return false;
    }
  }

  Future<void> start() async {
    final random = Random.secure();
    // Only the browser that started the sign-in can use the returned ticket.
    final verifier = base64UrlEncode(
        List<int>.generate(32, (_) => random.nextInt(256))).replaceAll('=', '');
    final storage = await SharedPreferences.getInstance();
    await storage.setString(_key, verifier);
    await launchUrl(Uri.parse('$baseUrl/sso/start?verifier=$verifier'),
        webOnlyWindowName: '_self');
  }

  /// Completes a sign-in. Returns null if this page load is not the return from one.
  Future<ApiClient?> finish() async {
    final ticket = page.queryParameters['sso'];
    if (ticket == null) return null;
    final storage = await SharedPreferences.getInstance();
    final verifier = storage.getString(_key);
    if (verifier == null) return null;
    await storage.remove(_key);
    final response = await _http
        .post(Uri.parse('$baseUrl/api/v1/auth/sso/session'),
            headers: {'Content-Type': 'application/json'},
            body: jsonEncode({'ticket': ticket, 'verifier': verifier}))
        .timeout(const Duration(seconds: 15));
    if (response.statusCode != 200) {
      throw ApiException('Sign-in expired. Try again');
    }
    final session = jsonDecode(response.body) as Map<String, dynamic>;
    return ApiClient.token(
        username: session['username'] as String,
        token: session['token'] as String,
        baseUrl: baseUrl);
  }
}
