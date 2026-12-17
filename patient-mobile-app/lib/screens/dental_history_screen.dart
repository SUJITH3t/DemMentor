import 'dart:typed_data';
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';

class DentalHistoryScreen extends StatefulWidget {
  const DentalHistoryScreen({super.key});

  @override
  State<DentalHistoryScreen> createState() => _DentalHistoryScreenState();
}

class _DentalHistoryScreenState extends State<DentalHistoryScreen> {
  List<dynamic> history = [];
  List<dynamic> treatments = [];
  List<dynamic> xrays = [];
  List<dynamic> documents = [];
  bool loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final api = context.read<AuthProvider>().api;
    setState(() => loading = true);
    try {
      final res = await Future.wait([
        api.get('/patient/dental-history'),
        api.get('/patient/treatments'),
        api.get('/patient/xrays'),
        api.get('/patient/documents'),
      ]);
      if (mounted) {
        setState(() {
          history = res[0] as List<dynamic>;
          treatments = res[1] as List<dynamic>;
          xrays = res[2] as List<dynamic>;
          documents = res[3] as List<dynamic>;
        });
      }
    } catch (_) {}
    if (mounted) setState(() => loading = false);
  }

  Future<void> _previewImage(String path, String title) async {
    try {
      final Uint8List bytes = await context.read<AuthProvider>().api.getBytes(path);
      if (!mounted) return;
      showDialog(
        context: context,
        builder: (_) => Dialog(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Padding(
                padding: const EdgeInsets.all(12),
                child: Text(title, style: const TextStyle(fontWeight: FontWeight.bold)),
              ),
              Image.memory(bytes, fit: BoxFit.contain),
              TextButton(onPressed: () => Navigator.pop(context), child: const Text('Close')),
            ],
          ),
        ),
      );
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('My Dental History')),
      body: loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: ListView(
                padding: const EdgeInsets.all(16),
                children: [
                  const Text('Clinical Examination Notes (Read-Only)',
                      style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                  const SizedBox(height: 8),
                  if (history.isEmpty)
                    const Card(child: Padding(padding: EdgeInsets.all(16), child: Text('No dental history shared yet.')))
                  else
                    ...history.map((h) => Card(
                          margin: const EdgeInsets.only(bottom: 10),
                          child: Padding(
                            padding: const EdgeInsets.all(14),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text('${h['visitDate']} • ${h['branchName']}',
                                    style: const TextStyle(fontSize: 12, color: Color(0xFF0D9488), fontWeight: FontWeight.bold)),
                                const SizedBox(height: 4),
                                Text(h['chiefComplaint'], style: const TextStyle(fontWeight: FontWeight.bold)),
                                if (h['toothNumbers'] != null) Text('Teeth: ${h['toothNumbers']}', style: const TextStyle(fontSize: 12)),
                                if (h['examinationNotes'] != null) Text('Exam: ${h['examinationNotes']}', style: const TextStyle(fontSize: 13)),
                              ],
                            ),
                          ),
                        )),

                  const SizedBox(height: 16),
                  const Text('Dental Treatments', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                  const SizedBox(height: 8),
                  ...treatments.map((t) => Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          title: Text(t['treatmentName']),
                          subtitle: Text('${t['treatmentDate']} • ${t['status']}'),
                          trailing: Text('₹${t['treatmentCost']}'),
                        ),
                      )),

                  const SizedBox(height: 16),
                  const Text('Shared Dental X-Rays & Reports', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                  const SizedBox(height: 8),
                  ...xrays.map((x) => Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          leading: const Icon(Icons.image_outlined, color: Color(0xFF0D9488)),
                          title: Text('${x['title']} (${x['xrayType']})'),
                          subtitle: Text('Taken: ${x['takenAt']}'),
                          trailing: TextButton(
                            onPressed: () => _previewImage('/patient/xrays/${x['id']}/download', x['title']),
                            child: const Text('View'),
                          ),
                        ),
                      )),
                  ...documents.map((d) => Card(
                        margin: const EdgeInsets.only(bottom: 8),
                        child: ListTile(
                          leading: const Icon(Icons.folder_outlined, color: Color(0xFF0284C7)),
                          title: Text('${d['title']} (${d['documentCategory']})'),
                          trailing: TextButton(
                            onPressed: () => _previewImage('/patient/documents/${d['id']}/download', d['title']),
                            child: const Text('View'),
                          ),
                        ),
                      )),
                ],
              ),
            ),
    );
  }
}
