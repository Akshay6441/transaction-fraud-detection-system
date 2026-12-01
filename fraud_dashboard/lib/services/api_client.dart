import 'dart:convert';
import 'package:http/http.dart' as http;
import '../models/transaction.dart';

class ApiException implements Exception {
  final String message;
  ApiException(this.message);
  @override
  String toString() => message;
}

class ApiClient {
  /// Override with: --dart-define=API_URL=https://your-api.example.com
  static const String defaultBaseUrl = String.fromEnvironment(
    'API_URL',
    defaultValue: 'http://localhost:8080',
  );

  final String baseUrl;
  final String username;
  final String _authorization;
  final http.Client _http;
  /// True after single sign-on: the password is managed by the identity provider.
  final bool sso;
  List<String> roles = const [];

  ApiClient({
    required this.username,
    required String password,
    this.baseUrl = defaultBaseUrl,
    http.Client? client,
  })  : _authorization =
            'Basic ${base64Encode(utf8.encode('$username:$password'))}',
        _http = client ?? http.Client(),
        sso = false;

  /// Uses the session token received after single sign-on.
  ApiClient.token({
    required this.username,
    required String token,
    this.baseUrl = defaultBaseUrl,
    http.Client? client,
  })  : _authorization = 'Bearer $token',
        _http = client ?? http.Client(),
        sso = true;

  /// Ends a single sign-on session on the server. Password sign-in keeps nothing there.
  Future<void> signOut() async {
    if (!sso) return;
    try {
      await _send('DELETE', '/api/v1/auth/sso/session');
    } on ApiException {
      // The session also expires by itself.
    }
  }

  Future<ModelStatus> modelStatus() async =>
      ModelStatus.fromJson(await _send('GET', '/api/v1/model'));

  /// Returns the model service's explanation of what it did.
  Future<String> retrainModel() async {
    final result = await _send('POST', '/api/v1/model/retrain', null, 150);
    return result['message'] as String;
  }

  Future<void> resetModel() async {
    await _send('POST', '/api/v1/model/reset');
  }

  bool get isAdmin => roles.contains('ADMIN');

  Future<void> signIn() async {
    final json = await _send('GET', '/api/v1/auth/me');
    roles = List<String>.from(json['roles'] as List);
  }

  Future<Stats> stats() async =>
      Stats.fromJson(await _send('GET', '/api/v1/transactions/stats'));

  Future<TxnPage> search(
      {String? status,
      String query = '',
      int page = 0,
      bool mine = false}) async {
    final params = <String, String>{
      'page': '$page',
      'size': '10',
      if (status != null) 'status': status,
      if (query.isNotEmpty) 'q': query,
      if (mine) 'mine': 'true',
    };
    final path = Uri(path: '/api/v1/transactions/search', queryParameters: params);
    return TxnPage.fromJson(await _send('GET', path.toString()));
  }

  Future<Txn> get(String id) async =>
      Txn.fromJson(await _send('GET', '/api/v1/transactions/$id'));

  Future<Txn> create(Map<String, dynamic> body) async =>
      Txn.fromJson(await _send('POST', '/api/v1/decisions', body));

  Future<Txn> review(String id, String decision, String note) async =>
      Txn.fromJson(await _send('PATCH', '/api/v1/transactions/$id/review', {
        'decision': decision,
        if (note.isNotEmpty) 'note': note,
      }));

  Future<List<FraudRule>> rules() async => [
        for (final rule in await _send('GET', '/api/v1/rules') as List)
          FraudRule.fromJson(rule as Map<String, dynamic>),
      ];

  Future<void> updateRule(String code, bool enabled, double threshold) async {
    await _send('PUT', '/api/v1/rules/$code',
        {'enabled': enabled, 'threshold': threshold});
  }

  Future<List<AppUser>> users() async => [
        for (final user in await _send('GET', '/api/v1/users') as List)
          AppUser.fromJson(user as Map<String, dynamic>),
      ];

  Future<void> createUser(String name, String password, String role) async {
    await _send('POST', '/api/v1/users',
        {'username': name, 'password': password, 'role': role});
  }

  /// Sends only the given changes, for example {'enabled': false}.
  Future<void> updateUser(String name, Map<String, dynamic> changes) async {
    await _send('PATCH', '/api/v1/users/${Uri.encodeComponent(name)}', changes);
  }

  Future<void> changePassword(String current, String next) async {
    await _send('PUT', '/api/v1/auth/password',
        {'currentPassword': current, 'newPassword': next});
  }

  Future<AuditPage> audit({int page = 0}) async => AuditPage.fromJson(
      await _send('GET', '/api/v1/audit?page=$page&size=20'));

  Future<List<ListItem>> lists() async => [
        for (final item in await _send('GET', '/api/v1/lists') as List)
          ListItem.fromJson(item as Map<String, dynamic>),
      ];

  Future<void> addToList(
      String listType, String subjectType, String value, String reason) async {
    await _send('POST', '/api/v1/lists', {
      'listType': listType,
      'subjectType': subjectType,
      'value': value,
      if (reason.isNotEmpty) 'reason': reason,
    });
  }

  Future<void> removeFromList(int id) async {
    await _send('DELETE', '/api/v1/lists/$id');
  }

  Future<List<CaseNote>> notes(String id) async => [
        for (final note
            in await _send('GET', '/api/v1/transactions/$id/notes') as List)
          CaseNote.fromJson(note as Map<String, dynamic>),
      ];

  Future<void> addNote(String id, String note) async {
    await _send('POST', '/api/v1/transactions/$id/notes', {'note': note});
  }

  Future<RulePreview> previewRule(String code, double threshold) async =>
      RulePreview.fromJson(await _send(
          'GET', '/api/v1/rules/$code/preview?threshold=$threshold'));

  Future<List<CustomRule>> customRules() async => [
        for (final rule in await _send('GET', '/api/v1/custom-rules') as List)
          CustomRule.fromJson(rule as Map<String, dynamic>),
      ];

  Future<void> addCustomRule(
      String name, String action, List<RuleCondition> conditions) async {
    await _send('POST', '/api/v1/custom-rules', {
      'name': name,
      'action': action,
      'conditions': [for (final c in conditions) c.toJson()],
    });
  }

  Future<void> enableCustomRule(int id, bool enabled) async {
    await _send('PATCH', '/api/v1/custom-rules/$id?enabled=$enabled');
  }

  Future<void> deleteCustomRule(int id) async {
    await _send('DELETE', '/api/v1/custom-rules/$id');
  }

  Future<AlertList> alerts({bool all = false}) async =>
      AlertList.fromJson(await _send('GET', '/api/v1/alerts?all=$all'));

  Future<void> acknowledgeAlert(int id) async {
    await _send('POST', '/api/v1/alerts/$id/acknowledge');
  }

  Future<void> acknowledgeAllAlerts() async {
    await _send('POST', '/api/v1/alerts/acknowledge-all');
  }

  /// An empty username removes the assignment.
  Future<void> assign(String id, String username) async {
    await _send('PUT', '/api/v1/transactions/$id/assignee',
        {'username': username});
  }

  Future<List<EvidenceItem>> evidence(String id) async => [
        for (final item
            in await _send('GET', '/api/v1/transactions/$id/evidence') as List)
          EvidenceItem.fromJson(item as Map<String, dynamic>),
      ];

  Future<void> uploadEvidence(
      String id, String fileName, List<int> bytes) async {
    await _send('POST', '/api/v1/transactions/$id/evidence',
        {'fileName': fileName, 'contentBase64': base64Encode(bytes)});
  }

  Future<List<int>> downloadEvidence(String id, int evidenceId) async {
    final file = await _send(
        'GET', '/api/v1/transactions/$id/evidence/$evidenceId');
    return base64Decode(file['contentBase64'] as String);
  }

  Future<List<ScreeningName>> screeningNames() async => [
        for (final item in await _send('GET', '/api/v1/sanctions') as List)
          ScreeningName.fromJson(item as Map<String, dynamic>),
      ];

  Future<int> addScreeningNames(List<String> names, String source) async {
    final result = await _send(
        'POST', '/api/v1/sanctions', {'names': names, 'source': source});
    return result['added'] as int;
  }

  Future<void> removeScreeningName(int id) async {
    await _send('DELETE', '/api/v1/sanctions/$id');
  }

  Future<dynamic> _send(String method, String path,
      [Map<String, dynamic>? body, int seconds = 15]) async {
    final http.Response response;
    try {
      final request = http.Request(method, Uri.parse('$baseUrl$path'));
      request.headers['Authorization'] = _authorization;
      if (body != null) {
        request.headers['Content-Type'] = 'application/json';
        request.body = jsonEncode(body);
      }
      response = await http.Response.fromStream(
        await _http.send(request).timeout(Duration(seconds: seconds)),
      );
    } catch (e) {
      throw ApiException('Could not reach the server at $baseUrl');
    }
    if (response.statusCode >= 200 && response.statusCode < 300) {
      if (response.bodyBytes.isEmpty) return null;
      return jsonDecode(utf8.decode(response.bodyBytes));
    }
    throw ApiException(_errorMessage(response));
  }

  String _errorMessage(http.Response response) {
    switch (response.statusCode) {
      case 401 when !sso:
        return 'Wrong username or password';
      case 401:
        return 'Your session has ended. Sign in again';
      case 403:
        return 'Your role does not allow this action';
      case 429:
        return 'Too many requests. Wait a minute and try again';
    }
    try {
      final json = jsonDecode(response.body) as Map<String, dynamic>;
      final errors = json['errors'] as Map<String, dynamic>?;
      if (errors != null) return errors.values.join('\n');
      return json['message'] as String;
    } catch (_) {
      return 'Request failed (${response.statusCode})';
    }
  }
}
