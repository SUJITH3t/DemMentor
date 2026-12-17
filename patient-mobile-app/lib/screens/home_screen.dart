import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';
import 'notifications_screen.dart';

class HomeScreen extends StatefulWidget {
  final VoidCallback onBookTap;
  const HomeScreen({super.key, required this.onBookTap});

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  List<dynamic> appointments = [];
  List<dynamic> prescriptions = [];
  List<dynamic> followUps = [];
  bool loading = true;

  final _clinicCodeCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _loadData();
  }

  Future<void> _loadData() async {
    final auth = context.read<AuthProvider>();
    setState(() => loading = true);
    try {
      final results = await Future.wait([
        auth.api.get('/patient/appointments'),
        auth.api.get('/patient/prescriptions'),
        auth.api.get('/patient/follow-ups'),
      ]);
      if (mounted) {
        setState(() {
          appointments = results[0] as List<dynamic>;
          prescriptions = results[1] as List<dynamic>;
          followUps = results[2] as List<dynamic>;
        });
      }
    } catch (_) {}
    if (mounted) setState(() => loading = false);
  }

  Future<void> _connectClinic() async {
    if (_clinicCodeCtrl.text.trim().isEmpty) return;
    try {
      await context.read<AuthProvider>().connectClinic(_clinicCodeCtrl.text.trim());
      _clinicCodeCtrl.clear();
      await _loadData();
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Connected to dental clinic!')),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final auth = context.watch<AuthProvider>();
    final clinics = auth.connectedClinics;
    final upcomingAppt = appointments.where((a) => a['status'] == 'PENDING' || a['status'] == 'CONFIRMED').toList();
    final upcomingFu = followUps.where((f) => f['status'] == 'UPCOMING').toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('Den Mentor'),
        actions: [
          IconButton(
            icon: const Icon(Icons.notifications_outlined),
            onPressed: () {
              Navigator.push(context, MaterialPageRoute(builder: (_) => const NotificationsScreen()));
            },
          ),
        ],
      ),
      body: RefreshIndicator(
        onRefresh: () async {
          await auth.refreshClinics();
          await _loadData();
        },
        child: ListView(
          padding: const EdgeInsets.all(16),
          children: [
            Text(
              'Welcome, ${auth.user?['fullName'] ?? 'Patient'}',
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.bold),
            ),
            const SizedBox(height: 4),
            const Text('Manage your dental visits, prescriptions, and doctor messages.',
                style: TextStyle(color: Colors.blueGrey, fontSize: 13)),
            const SizedBox(height: 16),

            if (clinics.isEmpty) ...[
              Card(
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.stretch,
                    children: [
                      const Text('Connect to Your Dental Clinic',
                          style: TextStyle(fontWeight: FontWeight.bold, fontSize: 16)),
                      const SizedBox(height: 8),
                      const Text('Enter the invitation code provided by your dentist (e.g. DM-ARJ482).',
                          style: TextStyle(fontSize: 13, color: Colors.blueGrey)),
                      const SizedBox(height: 12),
                      TextField(
                        controller: _clinicCodeCtrl,
                        decoration: const InputDecoration(
                          labelText: 'Clinic Invitation Code',
                          border: OutlineInputBorder(),
                        ),
                      ),
                      const SizedBox(height: 12),
                      FilledButton(
                        onPressed: _connectClinic,
                        child: const Text('Connect Clinic'),
                      ),
                    ],
                  ),
                ),
              ),
            ] else ...[
              Card(
                color: const Color(0xFF0D9488),
                child: Padding(
                  padding: const EdgeInsets.all(16),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text('CONNECTED CLINIC • ${clinics[0]['clinicCode']}',
                          style: const TextStyle(color: Colors.white70, fontSize: 11, fontWeight: FontWeight.bold)),
                      const SizedBox(height: 4),
                      Text(clinics[0]['organizationName'],
                          style: const TextStyle(color: Colors.white, fontSize: 18, fontWeight: FontWeight.bold)),
                      const SizedBox(height: 4),
                      Text('Dr. ${clinics[0]['doctorName']} • ${clinics[0]['clinicPhone'] ?? ''}',
                          style: const TextStyle(color: Colors.white70, fontSize: 13)),
                      const SizedBox(height: 14),
                      FilledButton.tonal(
                        onPressed: widget.onBookTap,
                        child: const Text('Book New Appointment'),
                      ),
                    ],
                  ),
                ),
              ),
            ],

            const SizedBox(height: 16),
            if (loading)
              const Center(child: Padding(padding: EdgeInsets.all(24), child: CircularProgressIndicator()))
            else ...[
              const Text('Next Appointment', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
              const SizedBox(height: 8),
              Card(
                child: ListTile(
                  leading: const Icon(Icons.calendar_today, color: Color(0xFF0D9488)),
                  title: Text(upcomingAppt.isNotEmpty
                      ? '${upcomingAppt[0]['serviceName'] ?? 'Dental Visit'}'
                      : 'No upcoming appointments'),
                  subtitle: Text(upcomingAppt.isNotEmpty
                      ? '${upcomingAppt[0]['appointmentDate']} at ${upcomingAppt[0]['startTime']} • ${upcomingAppt[0]['branchName']}'
                      : 'Tap Book New Appointment to schedule a visit.'),
                  trailing: upcomingAppt.isNotEmpty
                      ? Chip(label: Text(upcomingAppt[0]['status'], style: const TextStyle(fontSize: 11)))
                      : null,
                ),
              ),

              const SizedBox(height: 16),
              const Text('Recent Prescription', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
              const SizedBox(height: 8),
              Card(
                child: ListTile(
                  leading: const Icon(Icons.description_outlined, color: Color(0xFF0284C7)),
                  title: Text(prescriptions.isNotEmpty
                      ? '${prescriptions[0]['prescriptionNumber']} • Dr. ${prescriptions[0]['doctorName']}'
                      : 'No prescriptions yet'),
                  subtitle: Text(prescriptions.isNotEmpty
                      ? '${prescriptions[0]['prescriptionDate']} • ${(prescriptions[0]['items'] as List).length} medicine(s)'
                      : 'Digital prescriptions from your dentist appear here.'),
                ),
              ),

              const SizedBox(height: 16),
              const Text('Follow-Up Reminder', style: TextStyle(fontWeight: FontWeight.bold, fontSize: 15)),
              const SizedBox(height: 8),
              Card(
                child: ListTile(
                  leading: const Icon(Icons.repeat, color: Colors.indigo),
                  title: Text(upcomingFu.isNotEmpty
                      ? 'Due: ${upcomingFu[0]['followUpDate']}'
                      : 'No pending follow-ups'),
                  subtitle: Text(upcomingFu.isNotEmpty
                      ? upcomingFu[0]['instructions']
                      : 'You are all caught up on follow-up care.'),
                ),
              ),
            ],
          ],
        ),
      ),
    );
  }
}
