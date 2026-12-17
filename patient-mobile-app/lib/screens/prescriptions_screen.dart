import 'dart:io';
import 'package:flutter/material.dart';
import 'package:open_filex/open_filex.dart';
import 'package:path_provider/path_provider.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';

class PrescriptionsScreen extends StatefulWidget {
  const PrescriptionsScreen({super.key});

  @override
  State<PrescriptionsScreen> createState() => _PrescriptionsScreenState();
}

class _PrescriptionsScreenState extends State<PrescriptionsScreen> {
  List<dynamic> prescriptions = [];
  bool loading = true;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => loading = true);
    try {
      final res = await context.read<AuthProvider>().api.get('/patient/prescriptions');
      if (mounted) setState(() => prescriptions = res as List<dynamic>);
    } catch (_) {}
    if (mounted) setState(() => loading = false);
  }

  Future<void> _downloadPdf(String id, String rxNumber) async {
    try {
      final bytes = await context.read<AuthProvider>().api.getBytes('/patient/prescriptions/$id/pdf');
      final dir = await getTemporaryDirectory();
      final file = File('${dir.path}/$rxNumber.pdf');
      await file.writeAsBytes(bytes);
      await OpenFilex.open(file.path);
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('My Prescriptions')),
      body: loading
          ? const Center(child: CircularProgressIndicator())
          : RefreshIndicator(
              onRefresh: _load,
              child: prescriptions.isEmpty
                  ? ListView(
                      children: const [
                        Padding(
                          padding: EdgeInsets.all(32),
                          child: Center(child: Text('No prescriptions issued yet.')),
                        )
                      ],
                    )
                  : ListView.builder(
                      padding: const EdgeInsets.all(16),
                      itemCount: prescriptions.length,
                      itemBuilder: (context, idx) {
                        final rx = prescriptions[idx];
                        final items = (rx['items'] as List<dynamic>?) ?? [];
                        return Card(
                          margin: const EdgeInsets.only(bottom: 12),
                          child: Padding(
                            padding: const EdgeInsets.all(14),
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Row(
                                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                                  children: [
                                    Text('${rx['prescriptionNumber']}',
                                        style: const TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
                                    OutlinedButton.icon(
                                      icon: const Icon(Icons.picture_as_pdf, size: 16),
                                      label: const Text('PDF'),
                                      onPressed: () => _downloadPdf(rx['id'], rx['prescriptionNumber']),
                                    ),
                                  ],
                                ),
                                Text('${rx['prescriptionDate']} • Dr. ${rx['doctorName']} • ${rx['branchName']}',
                                    style: const TextStyle(color: Colors.blueGrey, fontSize: 12)),
                                if (rx['diagnosis'] != null) ...[
                                  const SizedBox(height: 6),
                                  Text('Diagnosis: ${rx['diagnosis']}', style: const TextStyle(fontWeight: FontWeight.w600)),
                                ],
                                const Divider(),
                                ...items.map((it) => Padding(
                                      padding: const EdgeInsets.only(bottom: 6),
                                      child: Text(
                                        '• ${it['medicineName']} (${it['dosage']}) — ${it['frequency']} for ${it['duration']}'
                                        '${it['instructions'] != null ? '\n  Note: ${it['instructions']}' : ''}',
                                        style: const TextStyle(fontSize: 13),
                                      ),
                                    )),
                              ],
                            ),
                          ),
                        );
                      },
                    ),
            ),
    );
  }
}
