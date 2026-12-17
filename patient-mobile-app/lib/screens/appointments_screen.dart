import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import 'package:provider/provider.dart';
import '../providers/auth_provider.dart';

class AppointmentsScreen extends StatefulWidget {
  const AppointmentsScreen({super.key});

  @override
  State<AppointmentsScreen> createState() => _AppointmentsScreenState();
}

class _AppointmentsScreenState extends State<AppointmentsScreen> {
  List<dynamic> appointments = [];
  List<dynamic> services = [];
  bool loading = true;

  String? selectedOrgId;
  String? selectedBranchId;
  String? selectedServiceId;
  String? selectedServiceName;
  DateTime selectedDate = DateTime.now().add(const Duration(days: 1));
  TimeOfDay selectedTime = const TimeOfDay(hour: 10, minute: 30);
  final _notesCtrl = TextEditingController();

  @override
  void initState() {
    super.initState();
    _init();
  }

  Future<void> _init() async {
    final auth = context.read<AuthProvider>();
    if (auth.connectedClinics.isNotEmpty) {
      final firstClinic = auth.connectedClinics[0];
      selectedOrgId = firstClinic['organizationId'];
      final branches = (firstClinic['branches'] as List<dynamic>?) ?? [];
      if (branches.isNotEmpty) {
        selectedBranchId = branches[0]['id'];
        await _loadBranchServices();
      }
    }
    await _loadAppointments();
  }

  Future<void> _loadBranchServices() async {
    if (selectedOrgId == null || selectedBranchId == null) return;
    try {
      final res = await context
          .read<AuthProvider>()
          .api
          .get('/patient/clinics/$selectedOrgId/branches/$selectedBranchId/services');
      setState(() {
        services = res as List<dynamic>;
        if (services.isNotEmpty) {
          selectedServiceId = services[0]['dentalServiceId'];
          selectedServiceName = services[0]['serviceName'];
        }
      });
    } catch (_) {}
  }

  Future<void> _loadAppointments() async {
    setState(() => loading = true);
    try {
      final res = await context.read<AuthProvider>().api.get('/patient/appointments');
      if (mounted) setState(() => appointments = res as List<dynamic>);
    } catch (_) {}
    if (mounted) setState(() => loading = false);
  }

  Future<void> _book() async {
    if (selectedOrgId == null || selectedBranchId == null) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Please connect to a clinic first')),
      );
      return;
    }
    final timeStr =
        '${selectedTime.hour.toString().padLeft(2, '0')}:${selectedTime.minute.toString().padLeft(2, '0')}:00';
    try {
      await context.read<AuthProvider>().api.post('/patient/appointments', {
        'organizationId': selectedOrgId,
        'branchId': selectedBranchId,
        if (selectedServiceId != null) 'dentalServiceId': selectedServiceId,
        if (selectedServiceName != null) 'serviceName': selectedServiceName,
        'appointmentDate': DateFormat('yyyy-MM-dd').format(selectedDate),
        'startTime': timeStr,
        'notes': _notesCtrl.text.trim(),
      });
      _notesCtrl.clear();
      await _loadAppointments();
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('Appointment booked successfully!')),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
      }
    }
  }

  Future<void> _cancel(String id) async {
    try {
      await context.read<AuthProvider>().api.patch('/patient/appointments/$id/cancel');
      await _loadAppointments();
    } catch (e) {
      if (mounted) ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString())));
    }
  }

  @override
  Widget build(BuildContext context) {
    final clinics = context.watch<AuthProvider>().connectedClinics;
    final activeClinic = clinics.firstWhere(
      (c) => c['organizationId'] == selectedOrgId,
      orElse: () => clinics.isNotEmpty ? clinics[0] : null,
    );
    final branches = activeClinic != null ? (activeClinic['branches'] as List<dynamic>) : [];

    return Scaffold(
      appBar: AppBar(title: const Text('My Appointments')),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          if (clinics.isNotEmpty)
            Card(
              child: Padding(
                padding: const EdgeInsets.all(16),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.stretch,
                  children: [
                    const Text('Book an Appointment', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                    const SizedBox(height: 12),
                    DropdownButtonFormField<String>(
                      value: selectedBranchId,
                      decoration: const InputDecoration(labelText: 'Select Branch', border: OutlineInputBorder()),
                      items: branches
                          .map<DropdownMenuItem<String>>(
                              (b) => DropdownMenuItem<String>(value: b['id'] as String?, child: Text(b['name'] as String)))
                          .toList(),
                      onChanged: (val) {
                        setState(() => selectedBranchId = val);
                        _loadBranchServices();
                      },
                    ),
                    const SizedBox(height: 12),
                    if (services.isNotEmpty)
                      DropdownButtonFormField<String>(
                        value: selectedServiceId,
                        decoration: const InputDecoration(labelText: 'Select Dental Service', border: OutlineInputBorder()),
                        items: services
                            .map<DropdownMenuItem<String>>((s) => DropdownMenuItem<String>(
                                  value: s['dentalServiceId'] as String?,
                                  child: Text('${s['serviceName']} (₹${s['price']})'),
                                ))
                            .toList(),
                        onChanged: (val) {
                          final match = services.firstWhere((s) => s['dentalServiceId'] == val);
                          setState(() {
                            selectedServiceId = val;
                            selectedServiceName = match['serviceName'];
                          });
                        },
                      ),
                    const SizedBox(height: 12),
                    Row(
                      children: [
                        Expanded(
                          child: OutlinedButton.icon(
                            icon: const Icon(Icons.calendar_month, size: 18),
                            label: Text(DateFormat('dd MMM yyyy').format(selectedDate)),
                            onPressed: () async {
                              final picked = await showDatePicker(
                                context: context,
                                initialDate: selectedDate,
                                firstDate: DateTime.now(),
                                lastDate: DateTime.now().add(const Duration(days: 90)),
                              );
                              if (picked != null) setState(() => selectedDate = picked);
                            },
                          ),
                        ),
                        const SizedBox(width: 8),
                        Expanded(
                          child: OutlinedButton.icon(
                            icon: const Icon(Icons.access_time, size: 18),
                            label: Text(selectedTime.format(context)),
                            onPressed: () async {
                              final picked = await showTimePicker(context: context, initialTime: selectedTime);
                              if (picked != null) setState(() => selectedTime = picked);
                            },
                          ),
                        ),
                      ],
                    ),
                    const SizedBox(height: 12),
                    TextField(
                      controller: _notesCtrl,
                      decoration: const InputDecoration(labelText: 'Notes (Optional)', border: OutlineInputBorder()),
                    ),
                    const SizedBox(height: 12),
                    FilledButton(
                      onPressed: _book,
                      child: const Text('Request Appointment'),
                    ),
                  ],
                ),
              ),
            ),

          const SizedBox(height: 16),
          const Text('Appointment History', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
          const SizedBox(height: 8),
          if (loading)
            const Center(child: CircularProgressIndicator())
          else if (appointments.isEmpty)
            const Card(child: Padding(padding: EdgeInsets.all(20), child: Text('No appointments yet.')))
          else
            ...appointments.map((a) => Card(
                  margin: const EdgeInsets.only(bottom: 10),
                  child: ListTile(
                    title: Text('${a['serviceName'] ?? 'Dental Visit'} • ${a['appointmentDate']}'),
                    subtitle: Text('${a['startTime']} • ${a['branchName']} • Status: ${a['status']}'),
                    trailing: (a['status'] == 'PENDING' || a['status'] == 'CONFIRMED')
                        ? TextButton(
                            onPressed: () => _cancel(a['id']),
                            child: const Text('Cancel', style: TextStyle(color: Colors.red)),
                          )
                        : null,
                  ),
                )),
        ],
      ),
    );
  }
}
