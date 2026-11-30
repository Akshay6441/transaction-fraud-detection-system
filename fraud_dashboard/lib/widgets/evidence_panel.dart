import 'dart:typed_data';
import 'package:file_selector/file_selector.dart';
import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import 'common.dart';

/// Files attached to a case. They cannot be changed or deleted.
class EvidencePanel extends StatefulWidget {
  final ApiClient api;
  final String id;
  const EvidencePanel({super.key, required this.api, required this.id});

  @override
  State<EvidencePanel> createState() => _EvidencePanelState();
}

class _EvidencePanelState extends State<EvidencePanel> {
  late Future<List<EvidenceItem>> _files = widget.api.evidence(widget.id);
  bool _busy = false;

  void _reload() => setState(() {
        _files = widget.api.evidence(widget.id);
      });

  Future<void> _upload() async {
    final file = await openFile(acceptedTypeGroups: const [
      XTypeGroup(
          label: 'Evidence',
          extensions: ['pdf', 'png', 'jpg', 'jpeg', 'txt', 'csv']),
    ]);
    if (file == null || !mounted) return;
    setState(() => _busy = true);
    try {
      if (await file.length() > 2 * 1024 * 1024) {
        throw ApiException('File can be at most 2 MB');
      }
      await widget.api
          .uploadEvidence(widget.id, file.name, await file.readAsBytes());
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (!mounted) return;
    _busy = false;
    _reload();
  }

  Future<void> _download(EvidenceItem item) async {
    try {
      final bytes = await widget.api.downloadEvidence(widget.id, item.id);
      // In a browser this starts a download.
      await XFile.fromData(Uint8List.fromList(bytes), name: item.fileName)
          .saveTo(item.fileName);
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Panel(
      title: 'Evidence',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AsyncView<List<EvidenceItem>>(
            future: _files,
            onRetry: _reload,
            builder: (files) => Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (files.isEmpty) const Text('No files yet.'),
                for (final item in files)
                  ListTile(
                    contentPadding: EdgeInsets.zero,
                    leading: const Icon(Icons.description_outlined),
                    title:
                        Text(item.fileName, overflow: TextOverflow.ellipsis),
                    subtitle: Text(
                        '${(item.sizeBytes / 1024).ceil()} KB \u00B7 ${item.uploadedBy}'),
                    trailing: IconButton(
                      tooltip: 'Download',
                      icon: const Icon(Icons.download_outlined),
                      onPressed: () => _download(item),
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 8),
          OutlinedButton.icon(
            onPressed: _busy ? null : _upload,
            icon: const Icon(Icons.upload_file),
            label: const Text('Add file (up to 2 MB)'),
          ),
        ],
      ),
    );
  }
}
