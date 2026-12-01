import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import '../widgets/common.dart';

/// Shows which risk model is in use and retrains it from analyst decisions.
class ModelScreen extends StatefulWidget {
  final ApiClient api;
  const ModelScreen({super.key, required this.api});

  @override
  State<ModelScreen> createState() => _ModelScreenState();
}

class _ModelScreenState extends State<ModelScreen> {
  late Future<ModelStatus> _status = widget.api.modelStatus();
  bool _busy = false;
  String? _result;

  void _reload() => setState(() {
        _status = widget.api.modelStatus();
      });

  Future<void> _run(Future<String> Function() action) async {
    setState(() {
      _busy = true;
      _result = null;
    });
    String result;
    try {
      result = await action();
    } on ApiException catch (e) {
      result = e.message;
    }
    if (!mounted) return;
    _busy = false;
    _result = result;
    _reload();
  }

  Future<void> _retrain() async {
    if (!await confirm(context, 'Retrain the model?',
            'A new model is used only if it does better in the checks.',
            action: 'Retrain') ||
        !mounted) {
      return;
    }
    await _run(widget.api.retrainModel);
  }

  Future<void> _reset() async {
    if (!await confirm(context, 'Use the built-in model?',
            'The retrained model will be deleted.',
            action: 'Use built-in') ||
        !mounted) {
      return;
    }
    await _run(() async {
      await widget.api.resetModel();
      return 'The built-in model is in use';
    });
  }

  @override
  Widget build(BuildContext context) {
    return PageBody(
      title: 'Model',
      subtitle: 'The risk score can learn from the cases your team decides',
      children: [
        AsyncView<ModelStatus>(
          future: _status,
          onRetry: _reload,
          builder: (status) => Column(
            children: [
              Panel(
                title: 'Model in use',
                child: Text(!status.available
                    ? 'The model service is not available.'
                    : status.retrained
                        ? 'Retrained on ${status.examplesUsed} reviewed payments'
                            '${status.trainedAt == null ? '' : ', ${when(DateTime.parse(status.trainedAt!).toLocal())}'}'
                        : 'Built-in model, trained on made-up sample data'),
              ),
              Panel(
                title: 'Reviewed payments available',
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text('${status.fraudExamples} rejected (fraud) and '
                        '${status.genuineExamples} approved (genuine).'),
                    const SizedBox(height: 4),
                    const Text('Retraining needs at least 20, including 5 of '
                        'each kind.'),
                    if (widget.api.isAdmin) ...[
                      const SizedBox(height: 16),
                      Wrap(
                        spacing: 12,
                        runSpacing: 8,
                        children: [
                          FilledButton.icon(
                            onPressed:
                                _busy || !status.available ? null : _retrain,
                            icon: const Icon(Icons.model_training),
                            label: Text(
                                _busy ? 'Working...' : 'Retrain model'),
                          ),
                          if (status.retrained)
                            OutlinedButton(
                              onPressed: _busy ? null : _reset,
                              child: const Text('Use built-in model'),
                            ),
                        ],
                      ),
                    ],
                    if (_result != null)
                      Padding(
                        padding: const EdgeInsets.only(top: 12),
                        child: Text(_result!),
                      ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ],
    );
  }
}
