import 'package:flutter/material.dart';
import '../services/api_client.dart';
import '../services/sso_service.dart';
import '../theme/app_theme.dart';

class LoginScreen extends StatefulWidget {
  final ValueChanged<ApiClient> onSignedIn;
  final SsoService? sso;
  const LoginScreen({super.key, required this.onSignedIn, this.sso});

  @override
  State<LoginScreen> createState() => _LoginScreenState();
}

class _LoginScreenState extends State<LoginScreen> {
  final _username = TextEditingController();
  final _password = TextEditingController();
  bool _busy = false;
  bool _hidden = true;
  String? _error;
  late final SsoService _sso = widget.sso ?? SsoService();
  bool _ssoEnabled = false;

  @override
  void initState() {
    super.initState();
    _prepareSso();
  }

  /// Completes a returning single sign-on, otherwise checks whether to offer it.
  Future<void> _prepareSso() async {
    String? error =
        _sso.rejected ? 'Single sign-on did not give access' : null;
    try {
      final api = await _sso.finish();
      if (api != null) {
        await api.signIn();
        if (mounted) widget.onSignedIn(api);
        return;
      }
    } on ApiException catch (e) {
      error = e.message;
    } catch (_) {
      error = 'Single sign-on failed. Try again';
    }
    final enabled = await _sso.enabled();
    if (!mounted) return;
    setState(() {
      _ssoEnabled = enabled;
      _error ??= error;
    });
  }

  @override
  void dispose() {
    _username.dispose();
    _password.dispose();
    super.dispose();
  }

  Future<void> _signIn() async {
    if (_busy) return;
    setState(() {
      _busy = true;
      _error = null;
    });
    final api =
        ApiClient(username: _username.text.trim(), password: _password.text);
    try {
      await api.signIn();
      if (mounted) widget.onSignedIn(api);
    } on ApiException catch (e) {
      if (mounted) setState(() => _error = e.message);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final wide = MediaQuery.sizeOf(context).width >= 860;
    final form = Center(
      child: SingleChildScrollView(
        padding: const EdgeInsets.all(28),
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 380),
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              const Icon(Icons.shield_outlined,
                  size: 44, color: AppColors.brand),
              const SizedBox(height: 16),
              Text('Welcome back',
                  textAlign: TextAlign.center,
                  style: Theme.of(context)
                      .textTheme
                      .headlineSmall
                      ?.copyWith(fontWeight: FontWeight.w800)),
              const SizedBox(height: 4),
              const Text('Sign in to Fraud Desk', textAlign: TextAlign.center),
              const SizedBox(height: 28),
              TextField(
                controller: _username,
                decoration: const InputDecoration(
                    labelText: 'Username',
                    prefixIcon: Icon(Icons.person_outline)),
                textInputAction: TextInputAction.next,
              ),
              const SizedBox(height: 14),
              TextField(
                controller: _password,
                obscureText: _hidden,
                onSubmitted: (_) => _signIn(),
                decoration: InputDecoration(
                  labelText: 'Password',
                  prefixIcon: const Icon(Icons.lock_outline),
                  suffixIcon: IconButton(
                    tooltip: _hidden ? 'Show password' : 'Hide password',
                    icon: Icon(_hidden
                        ? Icons.visibility_outlined
                        : Icons.visibility_off_outlined),
                    onPressed: () => setState(() => _hidden = !_hidden),
                  ),
                ),
              ),
              if (_error != null)
                Padding(
                  padding: const EdgeInsets.only(top: 14),
                  child: Text(_error!,
                      style: const TextStyle(color: AppColors.danger)),
                ),
              const SizedBox(height: 22),
              FilledButton(
                style: FilledButton.styleFrom(
                    padding: const EdgeInsets.symmetric(vertical: 18)),
                onPressed: _busy ? null : _signIn,
                child: Text(_busy ? 'Signing in...' : 'Sign in'),
              ),
              if (_ssoEnabled) ...[
                const SizedBox(height: 12),
                OutlinedButton.icon(
                  style: OutlinedButton.styleFrom(
                      padding: const EdgeInsets.symmetric(vertical: 18)),
                  onPressed: _busy ? null : _sso.start,
                  icon: const Icon(Icons.business_outlined),
                  label: const Text('Sign in with company account'),
                ),
              ],
            ],
          ),
        ),
      ),
    );
    return Scaffold(
      body: wide
          ? Row(children: [
              const Expanded(child: _Hero()),
              Expanded(child: form),
            ])
          : SafeArea(child: form),
    );
  }
}

class _Hero extends StatelessWidget {
  const _Hero();

  @override
  Widget build(BuildContext context) {
    Widget point(IconData icon, String text) => Padding(
          padding: const EdgeInsets.only(top: 18),
          child: Row(children: [
            Icon(icon, color: Colors.white70),
            const SizedBox(width: 12),
            Expanded(
                child: Text(text,
                    style: const TextStyle(color: Colors.white70))),
          ]),
        );
    return Container(
      padding: const EdgeInsets.all(48),
      decoration: const BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: [AppColors.navy, AppColors.brand],
        ),
      ),
      child: Center(
        child: SingleChildScrollView(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Stop risky payments\nbefore they cost you.',
                  style: TextStyle(
                      color: Colors.white,
                      fontSize: 32,
                      height: 1.2,
                      fontWeight: FontWeight.w800)),
              const SizedBox(height: 16),
              point(Icons.tune, 'Rules your team can change at any time'),
              point(Icons.psychology_outlined, 'Model risk score with reasons'),
              point(Icons.fact_check_outlined, 'A clear review queue and history'),
            ],
          ),
        ),
      ),
    );
  }
}
