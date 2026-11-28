import 'dart:convert';
import 'package:flutter_test/flutter_test.dart';
import 'package:fraud_dashboard/models/case_transaction.dart';
import 'package:fraud_dashboard/services/api_client.dart';
import 'package:http/http.dart' as http;
import 'package:http/testing.dart';

void main() {
  ApiClient client(MockClientHandler handler) => ApiClient(
      username: 'analyst', password: 'pw', client: MockClient(handler));

  test('signIn sends basic auth and reads the role', () async {
    final api = client((request) async {
      expect(request.headers['Authorization'],
          'Basic ${base64Encode(utf8.encode('analyst:pw'))}');
      return http.Response('{"username":"analyst","roles":["ANALYST"]}', 200);
    });
    await api.signIn();
    expect(api.isAdmin, isFalse);
  });

  test('a 401 becomes a readable error', () {
    final api = client((_) async => http.Response('', 401));
    expect(api.signIn(),
        throwsA(predicate((e) => '$e' == 'Wrong username or password')));
  });

  test('search builds the query string', () async {
    final api = client((request) async {
      expect(request.url.queryParameters['q'], 'big store');
      expect(request.url.queryParameters['status'], 'APPROVED');
      return http.Response(
          '{"items":[],"page":0,"size":10,"totalElements":0,"totalPages":0}',
          200);
    });
    final page = await api.search(status: 'APPROVED', query: 'big store');
    expect(page.items, isEmpty);
  });

  test('features leave out the amount', () {
    final features = samplePool.first.toFeatures();
    expect(features.length, 29);
    expect(features.containsKey('Amount'), isFalse);
  });
}
