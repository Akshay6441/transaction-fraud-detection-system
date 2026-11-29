import 'package:flutter/material.dart';
import '../models/transaction.dart';
import '../services/api_client.dart';
import 'common.dart';

/// Notes on a case. They cannot be edited or deleted.
class NotesPanel extends StatefulWidget {
  final ApiClient api;
  final String id;
  const NotesPanel({super.key, required this.api, required this.id});

  @override
  State<NotesPanel> createState() => _NotesPanelState();
}

class _NotesPanelState extends State<NotesPanel> {
  final _text = TextEditingController();
  late Future<List<CaseNote>> _notes = widget.api.notes(widget.id);
  bool _busy = false;

  @override
  void dispose() {
    _text.dispose();
    super.dispose();
  }

  void _reload() => setState(() {
        _notes = widget.api.notes(widget.id);
      });

  Future<void> _add() async {
    final text = _text.text.trim();
    if (text.isEmpty || _busy) return;
    setState(() => _busy = true);
    try {
      await widget.api.addNote(widget.id, text);
      _text.clear();
    } on ApiException catch (e) {
      if (mounted) showMessage(context, e.message);
    }
    if (!mounted) return;
    _busy = false;
    _reload();
  }

  @override
  Widget build(BuildContext context) {
    return Panel(
      title: 'Case notes',
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AsyncView<List<CaseNote>>(
            future: _notes,
            onRetry: _reload,
            builder: (notes) => Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                if (notes.isEmpty) const Text('No notes yet.'),
                for (final note in notes)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 10),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(note.note),
                        Text('${note.author} \u00B7 ${when(note.createdAt)}',
                            style: Theme.of(context).textTheme.bodySmall),
                      ],
                    ),
                  ),
              ],
            ),
          ),
          const SizedBox(height: 12),
          TextField(
            controller: _text,
            maxLength: 1000,
            minLines: 1,
            maxLines: 4,
            decoration: const InputDecoration(labelText: 'Add a note'),
          ),
          OutlinedButton(
            onPressed: _busy ? null : _add,
            child: const Text('Save note'),
          ),
        ],
      ),
    );
  }
}
